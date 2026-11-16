import { apiClient } from '../../../services/apiClient';
import type {
  DataRequestAsistencia,
  DataRequestRefrigerio,
  DataResponseCollaborator,
  DataResponseAforo,
  DataResponseAsistenciaRegistrada,
  ParticipantLookup,
  AdminAttendance,
  AttendanceSearchParams,
  DeletedAttendanceResult,
} from '../types/attendanceTypes';
import type { PageResponse } from '../../schools/types/schoolTypes';

export const attendanceApi = {
  /**
   * Registrar asistencia de un participante en un bloque/ubicación
   */
  async registrarAsistencia(data: DataRequestAsistencia): Promise<DataResponseCollaborator> {
    const response = await apiClient.post<DataResponseCollaborator>(
      '/api/colaborador/registrar-asistencia',
      data
    );
    return response.data;
  },

  /**
   * Registrar entrega de refrigerio a un participante
   */
  async registrarRefrigerio(data: DataRequestRefrigerio): Promise<DataResponseCollaborator> {
    const response = await apiClient.post<DataResponseCollaborator>(
      '/api/colaborador/registrar-refrigerio',
      data
    );
    return response.data;
  },

  /**
   * Obtener asistencias registradas por bloque horario
   */
  async getAsistenciasPorBloque(
    bloqueId: number,
    ubicacionCod?: string
  ): Promise<DataResponseAsistenciaRegistrada[]> {
    const response = await apiClient.get<DataResponseAsistenciaRegistrada[]>(
      `/api/colaborador/asistencias-bloque/${bloqueId}`,
      {
        params: { ubicacionCod },
      }
    );
    return response.data;
  },

  /**
   * Obtener aforo y asistencias registradas por bloque horario y ubicación
   */
  async getAforoPorBloque(
    bloqueId: number,
    ubicacionCod?: string
  ): Promise<DataResponseAforo> {
    const response = await apiClient.get<DataResponseAforo>(
      `/api/colaborador/aforo/${bloqueId}`,
      {
        params: { ubicacionCod },
      }
    );
    return response.data;
  },

  /**
   * Buscar información de un participante o persona por su número de documento / DNI
   */
  async lookupParticipantByDocument(documentNumber: string): Promise<ParticipantLookup | null> {
    try {
      const response = await apiClient.get<ParticipantLookup>(
        `/api/v2/participants/by-document/${documentNumber}`
      );
      return response.data;
    } catch (e) {
      try {
        const personRes = await apiClient.get<any>(`/api/v2/persons/by-document/${documentNumber}`);
        if (personRes.data) {
          return {
            code: personRes.data.code,
            names: personRes.data.names,
            paternalSurname: personRes.data.paternalSurname,
            maternalSurname: personRes.data.maternalSurname,
            fullName: personRes.data.fullName || `${personRes.data.names} ${personRes.data.paternalSurname}`,
            documentNumber: personRes.data.documentNumber,
            email: personRes.data.email,
          };
        }
      } catch (err) {
        return null;
      }
      return null;
    }
  },

  /**
   * Gestión de asistencias: búsqueda por DNI/nombre y por día.
   */
  async searchAttendances(
    congressCode: string,
    params: AttendanceSearchParams = {}
  ): Promise<PageResponse<AdminAttendance>> {
    const response = await apiClient.get<PageResponse<AdminAttendance>>(
      `/api/v2/congresses/${congressCode}/attendances`,
      {
        params: {
          q: params.q || undefined,
          date: params.date || undefined,
          status: params.status || undefined,
          page: params.page ?? 0,
          size: params.size ?? 20,
        },
      }
    );
    return response.data;
  },

  /**
   * Elimina DEFINITIVAMENTE una asistencia (y su voto). Solo SUPER_ADMIN y ADMIN; queda en la auditoría con
   * el usuario, la IP pública y el motivo.
   */
  async deleteAttendance(
    congressCode: string,
    attendanceCode: string,
    reason: string
  ): Promise<DeletedAttendanceResult> {
    const response = await apiClient.delete<DeletedAttendanceResult>(
      `/api/v2/congresses/${congressCode}/attendances/${attendanceCode}`,
      { data: { reason } }
    );
    return response.data;
  },
};

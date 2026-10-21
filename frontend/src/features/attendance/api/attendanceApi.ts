import { apiClient } from '../../../services/apiClient';
import type {
  DataRequestAsistencia,
  DataRequestRefrigerio,
  DataResponseCollaborator,
  DataResponseAforo,
  DataResponseAsistenciaRegistrada,
  ParticipantLookup,
} from '../types/attendanceTypes';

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
};

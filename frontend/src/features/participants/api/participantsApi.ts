import { apiClient } from '../../../services/apiClient';
import { PageResponse } from '../../schools/types/schoolTypes';
import {
  ParticipantCongressResponse,
  ParticipantCongressStatus,
  ParticipantTypeResponse,
  PersonResponse,
  ParticipantResponse,
  CreatePersonDTO,
  CreateParticipantDTO,
  UpdateParticipantDTO,
  ImportJobResponse,
} from '../types/participantTypes';

export const participantsApi = {
  // Buscar participantes inscritos en un congreso
  async getCongressParticipants(
    congressCode: string,
    params?: {
      search?: string;
      status?: ParticipantCongressStatus;
      page?: number;
      size?: number;
    }
  ): Promise<PageResponse<ParticipantCongressResponse>> {
    const response = await apiClient.get<PageResponse<ParticipantCongressResponse>>(
      `/api/v2/congresses/${congressCode}/participants`,
      { params }
    );
    return response.data;
  },

  // Cambiar el estado de inscripción de un participante en el congreso
  async updateParticipantStatus(
    congressCode: string,
    registrationCode: string,
    status: ParticipantCongressStatus
  ): Promise<ParticipantCongressResponse> {
    const response = await apiClient.patch<ParticipantCongressResponse>(
      `/api/v2/congresses/${congressCode}/participants/${registrationCode}/status`,
      { status }
    );
    return response.data;
  },

  // Obtener catálogo de tipos de participantes (si no se especifica active, devuelve todos)
  async getParticipantTypes(active?: boolean): Promise<ParticipantTypeResponse[]> {
    const params: Record<string, any> = { size: 100 };
    if (active !== undefined) {
      params.active = active;
    }
    const response = await apiClient.get<PageResponse<ParticipantTypeResponse>>(
      '/api/v2/participant-types',
      { params }
    );
    return response.data.content;
  },

  // Buscar persona por número de documento (DNI/CE)
  async getPersonByDocument(documentNumber: string): Promise<PersonResponse | null> {
    try {
      const response = await apiClient.get<PersonResponse>(
        `/api/v2/persons/by-document/${documentNumber}`
      );
      return response.data;
    } catch (err: any) {
      if (err.response?.status === 404) return null;
      throw err;
    }
  },

  // Registrar persona
  async createPerson(dto: CreatePersonDTO): Promise<PersonResponse> {
    const response = await apiClient.post<PersonResponse>('/api/v2/persons', dto);
    return response.data;
  },

  // Buscar participante global por número de documento
  async getParticipantByDocument(documentNumber: string): Promise<ParticipantResponse | null> {
    try {
      const response = await apiClient.get<ParticipantResponse>(
        `/api/v2/participants/by-document/${documentNumber}`
      );
      return response.data;
    } catch (err: any) {
      if (err.response?.status === 404) return null;
      throw err;
    }
  },

  // Crear participante global
  async createParticipant(dto: CreateParticipantDTO): Promise<ParticipantResponse> {
    const response = await apiClient.post<ParticipantResponse>('/api/v2/participants', dto);
    return response.data;
  },

  // Obtener participante global por código
  async getParticipantByCode(code: string): Promise<ParticipantResponse> {
    const response = await apiClient.get<ParticipantResponse>(`/api/v2/participants/${code}`);
    return response.data;
  },

  // Actualizar participante
  async updateParticipant(code: string, dto: UpdateParticipantDTO): Promise<ParticipantResponse> {
    const response = await apiClient.patch<ParticipantResponse>(`/api/v2/participants/${code}`, dto);
    return response.data;
  },

  // Inscribir participante a un congreso
  async registerParticipantToCongress(
    congressCode: string,
    participantCode: string
  ): Promise<ParticipantCongressResponse> {
    const response = await apiClient.post<ParticipantCongressResponse>(
      `/api/v2/congresses/${congressCode}/participants`,
      { participantCode }
    );
    return response.data;
  },

  // Importación masiva Excel
  async initiateBulkImport(congressCode: string, file: File): Promise<ImportJobResponse> {
    const formData = new FormData();
    formData.append('file', file);
    const response = await apiClient.post<ImportJobResponse>(
      `/api/v2/congresses/${congressCode}/participants/import`,
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    );
    return response.data;
  },

  // Estado del trabajo de importación
  async getImportJobStatus(congressCode: string, jobId: string): Promise<ImportJobResponse> {
    const response = await apiClient.get<ImportJobResponse>(
      `/api/v2/congresses/${congressCode}/participants/import-jobs/${jobId}`
    );
    return response.data;
  },

  // ZIP con el código QR de cada participante, con su nombre (opcionalmente solo los de un estado)
  async downloadQrZip(congressCode: string, status?: ParticipantCongressStatus): Promise<Blob> {
    const response = await apiClient.get<Blob>(
      `/api/v2/congresses/${congressCode}/participants/qr-zip`,
      { params: { status }, responseType: 'blob' }
    );
    return response.data;
  },
};

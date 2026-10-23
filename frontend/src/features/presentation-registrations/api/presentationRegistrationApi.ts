import { apiClient } from '../../../services/apiClient';
import type { PageResponse } from '../../schools/types/schoolTypes';
import type {
  SessionParticipantRegistration,
  SessionRegistrationSearchParams,
} from '../types/presentationRegistrationTypes';

export const presentationRegistrationApi = {
  /**
   * Obtiene los participantes inscritos en una sala/sesión específica de un congreso
   */
  async getSessionRegistrations(
    congressCode: string,
    sessionCode: string,
    params?: SessionRegistrationSearchParams
  ): Promise<PageResponse<SessionParticipantRegistration>> {
    const response = await apiClient.get<PageResponse<SessionParticipantRegistration>>(
      `/api/v2/congresses/${congressCode}/sessions/${sessionCode}/registrations`,
      {
        params: {
          status: params?.status,
          search: params?.search,
          page: params?.page ?? 0,
          size: params?.size ?? 50,
        },
      }
    );
    return response.data;
  },

  /**
   * Cancela la inscripción de un participante en una sala/sesión específica
   * Libera el aforo de la sala y notifica por WebSockets
   */
  async cancelRegistration(
    congressCode: string,
    sessionCode: string,
    registrationCode: string,
    reason?: string
  ): Promise<SessionParticipantRegistration> {
    const response = await apiClient.post<SessionParticipantRegistration>(
      `/api/v2/congresses/${congressCode}/sessions/${sessionCode}/registrations/${registrationCode}/cancel`,
      {
        reason: reason || 'Cancelado por el Administrador por inasistencia',
      }
    );
    return response.data;
  },
};

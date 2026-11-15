import { apiClient } from './apiClient';
import { normalizeIdentifier } from '../lib/loginIdentifier';
import type {
  MeProfileResponse,
  MeCongressResponse,
  MyAttendanceResponse,
  MyRefreshmentResponse,
  MyRegistrationResponse,
  AuthUser,
} from '../types/portalTypes';

export const portalApi = {
  /**
   * Obtiene el token CSRF activo
   * GET /api/v2/auth/csrf
   */
  async getCsrfToken(): Promise<string | null> {
    try {
      const res = await apiClient.get<{ token: string }>('/api/v2/auth/csrf');
      return res?.token || null;
    } catch (_) {
      // Intentar leer de cookie XSRF-TOKEN si ya existe en el navegador
      if (typeof document !== 'undefined') {
        const match = document.cookie.match(/XSRF-TOKEN=([^;]+)/);
        if (match && match[1]) return decodeURIComponent(match[1]);
      }
      return null;
    }
  },

  /**
   * Autenticación con Spring Security (Form Login)
   */
  async login(username: string, password: string): Promise<AuthUser> {
    // 1. Obtener CSRF token previo para evitar 403 Forbidden
    const csrfToken = await this.getCsrfToken();

    // Correo en minúsculas y sin espacios. loginType es solo una pista: el servidor vuelve a validar el formato
    // y, si un servidor antiguo no lo conoce, lo ignora y el ingreso sigue funcionando igual.
    const identifier = normalizeIdentifier(username);
    const formData = new URLSearchParams();
    formData.append('username', identifier.value);
    formData.append('loginType', identifier.type);
    formData.append('password', password);

    const extraHeaders: Record<string, string> = {};
    if (csrfToken) {
      formData.append('_csrf', csrfToken);
      extraHeaders['X-XSRF-TOKEN'] = csrfToken;
    }

    // 2. Envío del login estándar por x-www-form-urlencoded
    await apiClient.postForm('/login', formData, extraHeaders);

    // 3. Inmediatamente verificamos el usuario autenticado
    return await this.getCurrentUser();
  },

  /**
   * Cambio de contraseña sin haber iniciado sesión: se prueba la identidad con la contraseña actual.
   * POST /api/v2/auth/change-password (204 si sale bien; 400 con el motivo; 429 si la cuenta está bloqueada 1 minuto)
   */
  async changePassword(data: {
    username: string;
    currentPassword: string;
    newPassword: string;
    confirmPassword: string;
  }): Promise<void> {
    await apiClient.post('/api/v2/auth/change-password', {
      ...data,
      username: normalizeIdentifier(data.username).value,
    });
  },

  /**
   * Cierra la sesión activa
   */
  async logout(): Promise<void> {
    try {
      await apiClient.post('/api/v2/auth/logout');
    } catch (_) {
      try {
        await apiClient.get('/logout');
      } catch (__) {}
    }
  },

  /**
   * Obtiene la cuenta actualmente autenticada
   */
  async getCurrentUser(): Promise<AuthUser> {
    const data = await apiClient.get<any>('/api/v2/auth/me');
    return {
      id: data.userCode,
      code: data.userCode,
      username: data.username || data.documentNumber,
      fullName: data.fullName,
      documentNumber: data.documentNumber,
      email: data.email || null,
      roles: (data.roles || []).map((r: string) => r.replace('ROLE_', '')),
      permissions: data.permissions || [],
    };
  },

  /**
   * Perfil del participante autenticado
   * GET /api/v2/me
   */
  async getProfile(): Promise<MeProfileResponse> {
    return await apiClient.get<MeProfileResponse>('/api/v2/me');
  },

  /**
   * Congresos en los que el participante está registrado
   * GET /api/v2/me/congresses
   */
  async getMyCongresses(): Promise<MeCongressResponse[]> {
    return await apiClient.get<MeCongressResponse[]>('/api/v2/me/congresses');
  },

  /**
   * Historial de asistencias confirmadas para un congreso
   * GET /api/v2/me/congresses/{congressCode}/attendances
   */
  async getMyAttendances(congressCode: string): Promise<MyAttendanceResponse[]> {
    return await apiClient.get<MyAttendanceResponse[]>(
      `/api/v2/me/congresses/${encodeURIComponent(congressCode)}/attendances`
    );
  },

  /**
   * Historial de refrigerios entregados
   * GET /api/v2/me/congresses/{congressCode}/refreshments
   */
  async getMyRefreshments(congressCode: string): Promise<MyRefreshmentResponse[]> {
    return await apiClient.get<MyRefreshmentResponse[]>(
      `/api/v2/me/congresses/${encodeURIComponent(congressCode)}/refreshments`
    );
  },

  /**
   * Historial de inscripciones a ponencias
   * GET /api/v2/me/congresses/{congressCode}/registrations
   */
  async getMyRegistrations(congressCode: string): Promise<MyRegistrationResponse[]> {
    return await apiClient.get<MyRegistrationResponse[]>(
      `/api/v2/me/congresses/${encodeURIComponent(congressCode)}/registrations`
    );
  },

  /**
   * Credencial QR en PNG bytes
   * GET /api/v2/me/congresses/{congressCode}/qr
   */
  async getCongressQrBlob(congressCode: string): Promise<Blob> {
    return await apiClient.getBlob(
      `/api/v2/me/congresses/${encodeURIComponent(congressCode)}/qr`
    );
  },

  /**
   * Cronograma de ponencias del congreso
   * GET /api/v2/me/congresses/{congressCode}/schedule
   */
  async getSchedule(congressCode: string): Promise<import('../types/portalTypes').MeScheduleResponse> {
    return await apiClient.get<import('../types/portalTypes').MeScheduleResponse>(
      `/api/v2/me/congresses/${encodeURIComponent(congressCode)}/schedule`
    );
  },

  /**
   * Inscribirse a una sesión de ponencia
   * POST /api/v2/me/congresses/{congressCode}/registrations
   */
  async registerToSession(
    congressCode: string,
    sessionCode: string
  ): Promise<import('../types/portalTypes').PresentationRegistrationResponse> {
    return await apiClient.post<import('../types/portalTypes').PresentationRegistrationResponse>(
      `/api/v2/me/congresses/${encodeURIComponent(congressCode)}/registrations`,
      { presentationSessionCode: sessionCode }
    );
  },

  /**
   * Cancelar inscripción previa a una sesión
   * POST /api/v2/me/congresses/{congressCode}/registrations/{registrationCode}/cancel
   */
  async cancelRegistration(
    congressCode: string,
    registrationCode: string,
    reason: string = 'Cancelado por el participante'
  ): Promise<import('../types/portalTypes').PresentationRegistrationResponse> {
    return await apiClient.post<import('../types/portalTypes').PresentationRegistrationResponse>(
      `/api/v2/me/congresses/${encodeURIComponent(congressCode)}/registrations/${encodeURIComponent(registrationCode)}/cancel`,
      { reason }
    );
  },

  /**
   * Obtener votos emitidos por el participante en el congreso
   * GET /api/v2/me/congresses/{congressCode}/votes
   */
  async getMyVotes(congressCode: string): Promise<import('../types/portalTypes').MyVoteResponse[]> {
    return await apiClient.get<import('../types/portalTypes').MyVoteResponse[]>(
      `/api/v2/me/congresses/${encodeURIComponent(congressCode)}/votes`
    );
  },

  /**
   * Emitir voto/calificación con estrellas (requiere asistencia confirmada)
   * POST /api/v2/me/congresses/{congressCode}/votes
   */
  async createVote(
    congressCode: string,
    attendanceCode: string,
    score: number
  ): Promise<import('../types/portalTypes').VoteResponse> {
    return await apiClient.post<import('../types/portalTypes').VoteResponse>(
      `/api/v2/me/congresses/${encodeURIComponent(congressCode)}/votes`,
      { attendanceCode, score }
    );
  },

  /**
   * Obtener comentarios del congreso
   * GET /api/v2/me/congresses/{congressCode}/comments
   */
  async getComments(congressCode: string): Promise<import('../types/portalTypes').MeComment[]> {
    const res = await apiClient.get<any>(
      `/api/v2/me/congresses/${encodeURIComponent(congressCode)}/comments`
    );
    if (Array.isArray(res)) {
      return res;
    }
    if (res && Array.isArray(res.content)) {
      return res.content;
    }
    return [];
  },

  /**
   * Publicar un nuevo comentario o respuesta
   * POST /api/v2/me/congresses/{congressCode}/comments
   */
  async postComment(
    congressCode: string,
    content: string,
    parentCommentCode?: string | null
  ): Promise<import('../types/portalTypes').MeComment> {
    return await apiClient.post<import('../types/portalTypes').MeComment>(
      `/api/v2/me/congresses/${encodeURIComponent(congressCode)}/comments`,
      { content, parentCommentCode }
    );
  },

  /**
   * Eliminar comentario propio
   * DELETE /api/v2/me/congresses/{congressCode}/comments/{commentCode}
   */
  async deleteComment(
    congressCode: string,
    commentCode: string
  ): Promise<void> {
    await apiClient.post<void>(
      `/api/v2/me/congresses/${encodeURIComponent(congressCode)}/comments/${encodeURIComponent(commentCode)}`,
      undefined
    ).catch(async () => {
      // Intentar con DELETE nativo
      await fetch(`/api/v2/me/congresses/${encodeURIComponent(congressCode)}/comments/${encodeURIComponent(commentCode)}`, {
        method: 'DELETE',
        credentials: 'include',
      });
    });
  },
};

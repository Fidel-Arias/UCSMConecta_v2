import { apiClient } from '../../../services/apiClient';
import type { User, UserRole } from '../../../types';

export interface CurrentUserBackendResponse {
  userCode: string;
  personCode: string;
  email: string | null;
  documentNumber: string;
  fullName: string;
  roles: string[];
}

export const authApi = {
  redirectToLogin() {
    const origin = window.location.origin;
    window.location.href = `${origin}/login`;
  },

  redirectToBackendLogin() {
    this.redirectToLogin();
  },

  async getCurrentUser(): Promise<User> {
    const response = await apiClient.get<CurrentUserBackendResponse>('/api/v2/auth/me');
    const data = response.data;
    
    const cleanRoles = (data.roles || []).map((r) => r.replace('ROLE_', ''));
    const hasSuperAdmin = cleanRoles.includes('SUPER_ADMIN');
    const hasAdmin = cleanRoles.includes('ADMIN');

    if (!hasSuperAdmin && !hasAdmin) {
      throw new Error('Acceso restringido. Solo los usuarios con rol Administrador o Super Administrador pueden acceder a la plataforma web.');
    }

    const primaryRole: UserRole = hasSuperAdmin
      ? 'SUPER_ADMIN'
      : 'ADMIN';

    return {
      id: data.userCode,
      code: data.userCode,
      names: data.fullName,
      paternalSurname: '',
      fullName: data.fullName,
      email: data.email || '',
      documentNumber: data.documentNumber,
      role: primaryRole,
      roles: cleanRoles,
    };
  },

  async logout(): Promise<void> {
    try {
      await apiClient.post('/api/v2/auth/logout');
    } catch (e) {
      // Ignorar si la sesión expiró
    } finally {
      this.redirectToLogin();
    }
  },
};

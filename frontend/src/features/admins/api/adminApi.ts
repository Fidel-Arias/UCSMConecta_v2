import { apiClient } from '../../../services/apiClient';
import type {
  AdminUser,
  CreateAdminRequest,
  UpdateAdminRequest,
  AdminFilters,
  RoleResponse,
  PageResponse,
} from '../types/adminTypes';

export const adminApi = {
  /**
   * Obtener lista de roles del sistema
   */
  async getRoles(): Promise<RoleResponse[]> {
    const response = await apiClient.get<RoleResponse[]>('/api/v2/roles');
    return response.data;
  },

  /**
   * Obtener lista paginada de Administradores (Requiere SUPER_ADMIN)
   */
  async getAdmins(filters?: AdminFilters): Promise<PageResponse<AdminUser>> {
    const response = await apiClient.get<PageResponse<AdminUser>>('/api/v2/admins', {
      params: {
        search: filters?.search,
        active: filters?.active,
        page: filters?.page ?? 0,
        size: filters?.size ?? 20,
      },
    });
    return response.data;
  },

  /**
   * Obtener un administrador por código
   */
  async getAdminByCode(userCode: string): Promise<AdminUser> {
    const response = await apiClient.get<AdminUser>(`/api/v2/admins/${userCode}`);
    return response.data;
  },

  /**
   * Crear un nuevo administrador y asignarle congresos y roles (Requiere SUPER_ADMIN)
   */
  async createAdmin(data: CreateAdminRequest): Promise<AdminUser> {
    const response = await apiClient.post<AdminUser>('/api/v2/admins', data);
    return response.data;
  },

  /**
   * Actualizar un administrador existente y sus congresos asignados (Requiere SUPER_ADMIN)
   */
  async updateAdmin(userCode: string, data: UpdateAdminRequest): Promise<AdminUser> {
    const response = await apiClient.patch<AdminUser>(`/api/v2/admins/${userCode}`, data);
    return response.data;
  },
};

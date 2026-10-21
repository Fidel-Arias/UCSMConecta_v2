import { apiClient } from '../../../services/apiClient';
import {
  Congress,
  CreateCongressDTO,
  UpdateCongressDTO,
} from '../types/congressTypes';

export const congressesApi = {
  // Obtener todos los congresos
  async getAllCongresses(): Promise<Congress[]> {
    const response = await apiClient.get<Congress[]>('/api/v2/congresses');
    return response.data;
  },

  // Obtener congreso por código (UUID)
  async getCongressByCode(code: string): Promise<Congress> {
    const response = await apiClient.get<Congress>(`/api/v2/congresses/${code}`);
    return response.data;
  },

  // Crear un nuevo congreso (Requiere SUPER_ADMIN)
  async createCongress(data: CreateCongressDTO): Promise<Congress> {
    const response = await apiClient.post<Congress>('/api/v2/congresses', data);
    return response.data;
  },

  // Actualizar datos de un congreso (Requiere SUPER_ADMIN o gestor asignado)
  async updateCongress(code: string, data: UpdateCongressDTO): Promise<Congress> {
    const response = await apiClient.patch<Congress>(`/api/v2/congresses/${code}`, data);
    return response.data;
  },
};

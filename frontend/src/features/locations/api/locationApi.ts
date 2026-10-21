import { apiClient } from '../../../services/apiClient';
import type {
  LocationResponse,
  CreateLocationRequest,
  UpdateLocationRequest,
  LocationFilters,
  PageResponse,
} from '../types/locationTypes';

export const locationApi = {
  // Obtener lista paginada de ubicaciones/aulas con filtros opcionales
  async getLocations(filters?: LocationFilters): Promise<PageResponse<LocationResponse>> {
    const params: Record<string, any> = {};
    if (filters?.search) params.search = filters.search;
    if (filters?.active !== undefined) params.active = filters.active;
    if (filters?.page !== undefined) params.page = filters.page;
    if (filters?.size !== undefined) params.size = filters.size;

    const response = await apiClient.get<PageResponse<LocationResponse>>(
      '/api/v2/locations',
      { params }
    );
    return response.data;
  },

  // Obtener una ubicación por su código (UUID)
  async getLocationByCode(code: string): Promise<LocationResponse> {
    const response = await apiClient.get<LocationResponse>(
      `/api/v2/locations/${code}`
    );
    return response.data;
  },

  // Crear una nueva ubicación (Requiere rol SUPER_ADMIN)
  async createLocation(data: CreateLocationRequest): Promise<LocationResponse> {
    const response = await apiClient.post<LocationResponse>(
      '/api/v2/locations',
      data
    );
    return response.data;
  },

  // Actualizar una ubicación (Requiere rol SUPER_ADMIN)
  async updateLocation(
    code: string,
    data: UpdateLocationRequest
  ): Promise<LocationResponse> {
    const response = await apiClient.patch<LocationResponse>(
      `/api/v2/locations/${code}`,
      data
    );
    return response.data;
  },
};

import { apiClient } from '../../../services/apiClient';
import type {
  ProfessionalSchool,
  CreateProfessionalSchoolDTO,
  UpdateProfessionalSchoolDTO,
  SchoolFilters,
  PageResponse,
} from '../types/schoolTypes';

export const schoolsApi = {
  // Obtener lista paginada de escuelas profesionales con filtros opcionales
  async getSchools(filters?: SchoolFilters): Promise<PageResponse<ProfessionalSchool>> {
    const params: Record<string, any> = {};
    if (filters?.search) params.search = filters.search;
    if (filters?.active !== undefined) params.active = filters.active;
    if (filters?.page !== undefined) params.page = filters.page;
    if (filters?.size !== undefined) params.size = filters.size;

    const response = await apiClient.get<PageResponse<ProfessionalSchool>>(
      '/api/v2/professional-schools',
      { params }
    );
    return response.data;
  },

  // Obtener una escuela profesional por su código (UUID)
  async getSchoolByCode(code: string): Promise<ProfessionalSchool> {
    const response = await apiClient.get<ProfessionalSchool>(
      `/api/v2/professional-schools/${code}`
    );
    return response.data;
  },

  // Crear una nueva escuela profesional (Requiere rol SUPER_ADMIN)
  async createSchool(data: CreateProfessionalSchoolDTO): Promise<ProfessionalSchool> {
    const response = await apiClient.post<ProfessionalSchool>(
      '/api/v2/professional-schools',
      data
    );
    return response.data;
  },

  // Actualizar una escuela profesional (Requiere rol SUPER_ADMIN)
  async updateSchool(
    code: string,
    data: UpdateProfessionalSchoolDTO
  ): Promise<ProfessionalSchool> {
    const response = await apiClient.patch<ProfessionalSchool>(
      `/api/v2/professional-schools/${code}`,
      data
    );
    return response.data;
  },
};

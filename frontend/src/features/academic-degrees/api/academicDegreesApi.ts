import { apiClient } from '../../../services/apiClient';
import type {
  AcademicDegree,
  CreateAcademicDegreeDTO,
  UpdateAcademicDegreeDTO,
  AcademicDegreeFilters,
  PageResponse,
} from '../types/academicDegreeTypes';

export const academicDegreesApi = {
  // Obtener lista paginada de grados académicos con filtros opcionales
  async getAcademicDegrees(filters?: AcademicDegreeFilters): Promise<PageResponse<AcademicDegree>> {
    const params: Record<string, any> = {};
    if (filters?.search) params.search = filters.search;
    if (filters?.active !== undefined) params.active = filters.active;
    if (filters?.page !== undefined) params.page = filters.page;
    if (filters?.size !== undefined) params.size = filters.size;

    const response = await apiClient.get<PageResponse<AcademicDegree>>(
      '/api/v2/academic-degrees',
      { params }
    );
    return response.data;
  },

  // Obtener un grado académico por su código (UUID)
  async getAcademicDegreeByCode(code: string): Promise<AcademicDegree> {
    const response = await apiClient.get<AcademicDegree>(
      `/api/v2/academic-degrees/${code}`
    );
    return response.data;
  },

  // Crear un nuevo grado académico (Requiere rol SUPER_ADMIN)
  async createAcademicDegree(data: CreateAcademicDegreeDTO): Promise<AcademicDegree> {
    const response = await apiClient.post<AcademicDegree>(
      '/api/v2/academic-degrees',
      data
    );
    return response.data;
  },

  // Actualizar un grado académico (Requiere rol SUPER_ADMIN)
  async updateAcademicDegree(
    code: string,
    data: UpdateAcademicDegreeDTO
  ): Promise<AcademicDegree> {
    const response = await apiClient.patch<AcademicDegree>(
      `/api/v2/academic-degrees/${code}`,
      data
    );
    return response.data;
  },
};

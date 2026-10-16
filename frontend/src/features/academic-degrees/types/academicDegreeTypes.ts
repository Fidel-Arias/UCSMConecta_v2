export interface AcademicDegree {
  code: string;
  degreeKey: string;
  description: string;
  isActive: boolean;
  createdAt: string;
  updatedAt: string | null;
}

export interface CreateAcademicDegreeDTO {
  degreeKey: string;
  description: string;
}

export interface UpdateAcademicDegreeDTO {
  degreeKey?: string;
  description?: string;
  isActive?: boolean;
}

export interface AcademicDegreeFilters {
  search?: string;
  active?: boolean;
  page?: number;
  size?: number;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface ProfessionalSchool {
  code: string;
  schoolKey: string;
  name: string;
  isActive: boolean;
  createdAt: string;
  updatedAt: string | null;
}

export interface CreateProfessionalSchoolDTO {
  schoolKey: string;
  name: string;
}

export interface UpdateProfessionalSchoolDTO {
  schoolKey?: string;
  name?: string;
  isActive?: boolean;
}

export interface SchoolFilters {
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

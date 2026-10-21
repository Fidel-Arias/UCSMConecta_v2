export interface LocationResponse {
  id?: number;
  code: string;
  name: string;
  description?: string | null;
  capacity?: number | null;
  isActive: boolean;
  createdAt: string;
  updatedAt?: string | null;
}

export interface CreateLocationRequest {
  name: string;
  description?: string;
  capacity?: number;
}

export interface UpdateLocationRequest {
  name?: string;
  description?: string;
  capacity?: number;
  isActive?: boolean;
}

export interface LocationFilters {
  search?: string;
  active?: boolean;
  page?: number;
  size?: number;
}

export interface PageResponse<T> {
  content: T[];
  pageNumber: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
  first: boolean;
}

export interface RoleResponse {
  code: string;
  roleKey: string;
  name: string;
  scope: string;
  description?: string | null;
}

export interface CongressRoleAssignmentInput {
  congressCode: string;
  roleKey: string;
}

export interface AdminCongressSummary {
  code: string;
  acronym: string;
  name: string;
  roleKey: string;
  roleName: string;
}

export interface AdminUser {
  userCode: string;
  personCode: string;
  names: string;
  paternalSurname: string;
  maternalSurname?: string | null;
  fullName: string;
  documentNumber: string;
  email?: string | null;
  isActive: boolean;
  roles: string[];
  assignedCongresses: AdminCongressSummary[];
}

export interface CreateAdminRequest {
  names: string;
  paternalSurname: string;
  maternalSurname?: string;
  documentNumber: string;
  email: string;
  password?: string;
  congressRoles?: CongressRoleAssignmentInput[];
  congressCodes?: string[];
}

export interface UpdateAdminRequest {
  names?: string;
  paternalSurname?: string;
  maternalSurname?: string;
  email?: string;
  password?: string;
  isActive?: boolean;
  congressRoles?: CongressRoleAssignmentInput[];
  congressCodes?: string[];
}

export interface AdminFilters {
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

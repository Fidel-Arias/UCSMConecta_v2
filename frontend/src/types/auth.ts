export type UserRole = 'SUPER_ADMIN' | 'ADMIN' | 'ORGANIZER' | 'COLLABORATOR' | 'PARTICIPANT';

export interface User {
  id: string;
  code: string;
  names: string;
  paternalSurname: string;
  maternalSurname?: string;
  fullName: string;
  email: string;
  documentNumber: string;
  role: UserRole;
  roles?: string[];
}

export interface AuthTokenResponse {
  access_token: string;
  token_type: string;
  expires_in: number;
  refresh_token?: string;
  scope?: string;
}

export interface LoginCredentials {
  username: string;
  password: string;
  remember?: boolean;
}

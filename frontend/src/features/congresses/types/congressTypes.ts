export interface ProfessionalSchoolSummary {
  code: string;
  schoolKey: string;
  name: string;
}

export interface Congress {
  code: string;
  acronym: string;
  name: string;
  startDate: string;
  endDate: string;
  minAttendanceRequired: number;
  maxRefreshmentsAllowed: number;
  dailyRefreshmentLimit: number;
  isActive: boolean;
  professionalSchool: ProfessionalSchoolSummary;
  createdAt: string;
  updatedAt: string | null;
}

export interface CreateCongressDTO {
  acronym: string;
  name: string;
  startDate: string;
  endDate: string;
  minAttendanceRequired: number;
  maxRefreshmentsAllowed: number;
  dailyRefreshmentLimit: number;
  professionalSchoolCode: string;
}

export interface UpdateCongressDTO {
  acronym?: string;
  name?: string;
  startDate?: string;
  endDate?: string;
  minAttendanceRequired?: number;
  maxRefreshmentsAllowed?: number;
  dailyRefreshmentLimit?: number;
  professionalSchoolCode?: string;
  isActive?: boolean;
}

export interface CongressFilters {
  search?: string;
  active?: boolean;
  schoolCode?: string;
}

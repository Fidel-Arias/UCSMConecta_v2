export type ParticipantCongressStatus = 
  | 'REGISTERED' 
  | 'OBSERVED' 
  | 'SUSPENDED' 
  | 'CANCELLED' 
  | 'COMPLETED';

export interface ParticipantSummary {
  code: string;
  personCode: string;
  fullName: string;
  documentNumber: string;
  email: string | null;
  participantType: string;
  professionalSchoolCode: string;
  professionalSchoolKey: string;
}

export interface CongressSummary {
  code: string;
  acronym: string;
  name: string;
  professionalSchoolCode: string;
  professionalSchoolKey: string;
}

export interface ParticipantCongressResponse {
  code: string;
  status: ParticipantCongressStatus;
  registeredAt: string;
  updatedAt: string | null;
  qrConfigured: boolean;
  participant: ParticipantSummary;
  congress: CongressSummary;
}

export interface ParticipantTypeResponse {
  code: string;
  typeKey: string;
  description: string;
  isActive: boolean;
}

export interface PersonResponse {
  code: string;
  names: string;
  paternalSurname: string;
  maternalSurname: string | null;
  fullName: string;
  documentNumber: string;
  email: string | null;
  isActive: boolean;
}

export interface ParticipantResponse {
  code: string;
  person: {
    code: string;
    names: string;
    paternalSurname: string;
    maternalSurname: string | null;
    fullName: string;
    documentNumber: string;
    email: string | null;
    isActive: boolean;
  };
  participantType: {
    code: string;
    typeKey: string;
    description: string;
  };
  professionalSchool: {
    code: string;
    schoolKey: string;
    name: string;
  };
  isActive: boolean;
  createdAt: string;
  updatedAt: string | null;
}

export interface CreatePersonDTO {
  names: string;
  paternalSurname: string;
  maternalSurname?: string;
  documentNumber: string;
  email?: string;
  password?: string;
}

export interface CreateParticipantDTO {
  personCode: string;
  participantTypeCode: string;
  professionalSchoolCode: string;
}

export interface UpdateParticipantDTO {
  names?: string;
  paternalSurname?: string;
  maternalSurname?: string;
  documentNumber?: string;
  email?: string;
  password?: string;
  participantTypeCode?: string;
  professionalSchoolCode?: string;
  isActive?: boolean;
}

export interface RegisterParticipantRequest {
  participantCode: string;
}

export interface UpdateParticipantCongressStatusRequest {
  status: ParticipantCongressStatus;
}

export interface RowImportError {
  rowNumber: number;
  documentNumber: string | null;
  errorCode: string;
  message: string;
}

export interface ImportedParticipantSummary {
  rowNumber: number;
  participantCongressCode: string;
  documentNumber: string;
  fullName: string;
  email: string | null;
}

export interface ImportJobResponse {
  jobId: string;
  congressCode: string;
  status: 'PROCESSING' | 'COMPLETED' | 'FAILED';
  totalRows: number;
  processedRows: number;
  successCount: number;
  failureCount: number;
  message?: string;
  importedParticipants?: ImportedParticipantSummary[];
  errors: RowImportError[];
}

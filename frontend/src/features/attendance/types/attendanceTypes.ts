export interface DataRequestAsistencia {
  documentoParticipante: string;
  bloqueId: number;
  ubicacionId?: number;
  ubicacionCod?: string;
  congresoCod?: string;
}

export interface DataRequestRefrigerio {
  documentoParticipante: string;
  congresoCod?: string;
}

export interface DataResponseCollaborator {
  success?: string | null;
  error?: string | null;
}

export interface DataResponseAsistenciaRegistrada {
  id: number;
  documentoNumber: string;
  nombreCompleto: string;
  horaAsistencia: string;
  estado: string;
}

export interface DataResponseAforo {
  bloqueId: number;
  ubicacionesNombre: string;
  aforoActual: number;
  capacidadMaxima: number;
  aforoLleno: boolean;
  porcentajeOcupacion: number;
  asistencias: DataResponseAsistenciaRegistrada[];
}

export interface AttendanceRecord {
  code: string;
  participantCode: string;
  participantName: string;
  documentNumber: string;
  timeBlockCode: string;
  timeBlockText: string;
  locationName: string;
  status: 'PRESENT' | 'CANCELLED';
  registeredAt: string;
}

export interface RefreshmentRecord {
  code: string;
  participantCode: string;
  participantName: string;
  documentNumber: string;
  deliveredAt: string;
  status: 'DELIVERED' | 'CANCELLED';
}

export interface ParticipantLookup {
  code: string;
  names: string;
  paternalSurname: string;
  maternalSurname?: string | null;
  fullName: string;
  documentNumber: string;
  email?: string | null;
  participantType?: {
    code: string;
    name: string;
  };
  professionalSchool?: {
    code: string;
    name: string;
    acronym?: string;
  };
}

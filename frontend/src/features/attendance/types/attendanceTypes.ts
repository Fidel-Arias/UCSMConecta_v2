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

/** Asistencia tal como la devuelve el listado de gestión (GET /api/v2/congresses/{c}/attendances). */
export interface AdminAttendance {
  code: string;
  status: 'PRESENT' | 'CANCELLED';
  attendedAt: string;
  cancelledAt: string | null;
  cancellationReason: string | null;
  hasVote: boolean;
  registration: {
    code: string;
    participant: { fullName: string; documentNumber: string };
    session: {
      code: string;
      presentation: { title: string };
      timeBlock: { date: string; startTime: string; endTime: string };
      location: { name: string };
    };
  };
}

export interface AttendanceSearchParams {
  q?: string;
  date?: string;
  status?: 'PRESENT' | 'CANCELLED' | '';
  page?: number;
  size?: number;
}

export interface DeletedAttendanceResult {
  code: string;
  deletedVote: boolean;
  auditId: number | null;
}

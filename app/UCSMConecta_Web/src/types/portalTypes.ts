export interface PersonSummary {
  code: string;
  names: string;
  paternalSurname: string;
  maternalSurname?: string | null;
  fullName: string;
  documentNumber: string;
  email?: string | null;
}

export interface ParticipantTypeSummary {
  code: string;
  name: string;
}

export interface ProfessionalSchoolSummary {
  code: string;
  name: string;
  acronym?: string | null;
}

export interface MeProfileResponse {
  participantCode: string;
  person: PersonSummary;
  participantType: ParticipantTypeSummary;
  professionalSchool: ProfessionalSchoolSummary;
}

export interface CongressSummary {
  code: string;
  acronym: string;
  name: string;
  startDate: string;
  endDate: string;
  isActive: boolean;
}

export interface MeCongressResponse {
  participantCongressCode: string;
  status: string;
  registeredAt: string;
  congress: CongressSummary;
}

export interface PresentationSummary {
  code: string;
  title: string;
  description?: string | null;
}

export interface TimeBlockSummary {
  code: string;
  date: string;
  startTime: string;
  endTime: string;
}

export interface LocationSummary {
  code: string;
  name: string;
}

export interface SessionSummary {
  code: string;
  presentation: PresentationSummary;
  timeBlock: TimeBlockSummary;
  location: LocationSummary;
}

export interface RegistrationSummary {
  code: string;
  session: SessionSummary;
}

export interface PresentationSessionSummaryDto {
  code: string;
  presentationTitle?: string | null;
  locationName?: string | null;
  date?: string | null;
  startTime?: string | null;
  endTime?: string | null;
}

export interface MyAttendanceResponse {
  code: string;
  status: string; // 'PRESENT', 'ATTENDED', 'CANCELLED'
  attendedAt: string;
  cancelledAt?: string | null;
  registration?: RegistrationSummary | null;
  presentationSession?: PresentationSessionSummaryDto | null;
}

export interface MyRefreshmentResponse {
  code: string;
  status: string; // 'DELIVERED', 'CANCELLED'
  deliveredAt: string;
  cancelledAt?: string | null;
}

export interface MyRegistrationResponse {
  code: string;
  status: string; // 'REGISTERED', 'CONFIRMED', 'CANCELLED'
  registeredAt: string;
  cancelledAt?: string | null;
  cancellationReason?: string | null;
  cancellationSource?: string | null;
  session: SessionSummary;
}

export interface AuthUser {
  id: string;
  code: string;
  username: string;
  fullName: string;
  documentNumber: string;
  email?: string | null;
  roles: string[];
  permissions?: string[];
}

// ─────────────────────────────────────────────────────────────────────────────
// Cronograma de Ponencias (Schedule), Inscripciones y Votación
// ─────────────────────────────────────────────────────────────────────────────

export interface SpeakerSummary {
  code: string;
  fullName: string;
  academicDegree?: string | null;
}

export interface LocationDetail {
  code: string;
  name: string;
  description?: string | null;
  capacity: number;
}

export interface MyRegistrationSummary {
  code: string;
  status: string; // 'ACTIVE', 'CANCELLED', etc.
}

export interface SessionSchedule {
  code: string;
  presentation: PresentationSummary;
  location: LocationDetail;
  speakers: SpeakerSummary[];
  myRegistration?: MyRegistrationSummary | null;
  registeredCount: number;
}

export interface TimeBlockSchedule {
  code: string;
  startTime: string;
  endTime: string;
  sessions: SessionSchedule[];
}

export interface DaySchedule {
  code: string;
  date: string;
  blocks: TimeBlockSchedule[];
}

export interface MeScheduleResponse {
  congress: {
    code: string;
    acronym: string;
    name: string;
  };
  days: DaySchedule[];
}

export interface PresentationRegistrationResponse {
  code: string;
  status: string;
  registeredAt: string;
  cancelledAt?: string | null;
  cancellationReason?: string | null;
}

export interface VoteResponse {
  code: string;
  score: number;
  createdAt: string;
  updatedAt?: string | null;
  attendanceCode: string;
}

export interface MyVoteResponse {
  code: string;
  score: number;
  createdAt: string;
  updatedAt?: string | null;
  attendance: {
    code: string;
    presentationCode?: string | null;
    presentationTitle?: string | null;
    sessionCode?: string | null;
  };
}

// ─────────────────────────────────────────────────────────────────────────────
// Comentarios en Vivo del Congreso
// ─────────────────────────────────────────────────────────────────────────────

export interface CommentAuthor {
  participantCongressCode: string;
  participantCode: string;
  personCode: string;
  fullName: string;
}

export interface MeComment {
  code: string;
  content?: string | null;
  isActive: boolean;
  createdAt: string;
  editedAt?: string | null;
  deletedAt?: string | null;
  author: CommentAuthor;
  parentCommentCode?: string | null;
  replies?: MeComment[];
}

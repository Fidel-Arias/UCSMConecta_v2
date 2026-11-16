export interface DayAttendanceItem {
  attendanceCode: string;
  attendedAt: string;
  status: 'PRESENT' | 'OBSERVED' | 'CANCELLED';
  participantDocumentNumber: string;
  participantFullName: string;
  participantEmail: string | null;
  participantType: string;
  professionalSchool: string;
  presentationTitle: string;
  locationName: string;
  conferenceDayDate: string;
  timeBlockFormatted: string;
}

export interface DaySummary {
  dayCode: string;
  date: string;
  totalAttendances: number;
  uniqueParticipants: number;
}

export interface ConferenceDayReportResponse {
  congressCode: string;
  congressName: string;
  daysSummary: DaySummary[];
  totalAttendances: number;
  totalUniqueParticipants: number;
  attendances: DayAttendanceItem[];
}

export interface SessionSummary {
  sessionCode: string;
  presentationTitle: string;
  locationName: string;
  locationCapacity: number | null;
  conferenceDayDate: string;
  timeBlockFormatted: string;
  registeredCount: number;
  attendedCount: number;
  attendanceRatePercent: number;
}

export interface SessionAttendanceItem {
  attendanceCode: string;
  attendedAt: string;
  status: string;
  participantDocumentNumber: string;
  participantFullName: string;
  participantEmail: string | null;
  participantType: string;
  professionalSchool: string;
  sessionCode: string;
  presentationTitle: string;
}

export interface PresentationSessionReportResponse {
  congressCode: string;
  congressName: string;
  sessionsSummary: SessionSummary[];
  totalSessions: number;
  totalRegistered: number;
  totalAttended: number;
  attendances: SessionAttendanceItem[];
}

export interface RefreshmentItem {
  refreshmentCode: string;
  deliveredAt: string;
  status: 'DELIVERED' | 'CANCELLED';
  participantDocumentNumber: string;
  participantFullName: string;
  participantEmail: string | null;
  participantType: string;
  professionalSchool: string;
}

export interface RefreshmentReportResponse {
  congressCode: string;
  congressName: string;
  totalDelivered: number;
  totalCancelled: number;
  uniqueBeneficiaries: number;
  refreshments: RefreshmentItem[];
}

// 4. Reporte de Votaciones por Ponencia
export interface VoteDistribution {
  score1: number;
  score2: number;
  score3: number;
  score4: number;
  score5: number;
}

export interface SessionVotes {
  sessionCode: string;
  presentationTitle: string;
  locationName: string;
  conferenceDayDate: string;
  timeBlockFormatted: string;
  attendedCount: number;
  votesCount: number;
  /** null si nadie votó */
  averageScore?: number | null;
  participationRatePercent: number;
  distribution: VoteDistribution;
}

export interface VotesTotal {
  totalSessions: number;
  sessionsWithVotes: number;
  attendedCount: number;
  votesCount: number;
  averageScore?: number | null;
  participationRatePercent: number;
  distribution: VoteDistribution;
}

export interface VotesReportResponse {
  congressCode: string;
  congressName: string;
  total: VotesTotal;
  sessions: SessionVotes[];
}

export type ParticipantStatus = 'REGISTERED' | 'OBSERVED' | 'SUSPENDED' | 'CANCELLED' | 'COMPLETED';

export interface ParticipantAttendance {
  documentNumber: string;
  fullName: string;
  email?: string | null;
  participantType: string;
  professionalSchool: string;
  status: ParticipantStatus;
  registrations: number;
  attended: number;
  cancelledAttendances: number;
  firstAttendanceAt?: string | null;
  lastAttendanceAt?: string | null;
  /** Asistencias por día, en el orden de `days`. */
  attendedByDay: number[];
}

export interface ParticipantAttendanceReportResponse {
  congressCode: string;
  congressName: string;
  days: string[];
  total: {
    participants: number;
    withAttendance: number;
    withoutAttendance: number;
    totalAttendances: number;
    participantsByStatus: Partial<Record<ParticipantStatus, number>>;
  };
  participants: ParticipantAttendance[];
}

export type PresentationRegistrationStatus = 'ACTIVE' | 'CANCELLED';
export type CancellationSource = 'PARTICIPANT' | 'USER' | 'SYSTEM';

export interface SessionParticipantDetail {
  participantCongressCode: string;
  documentNumber: string;
  documentType: string;
  fullName: string;
  email: string;
  participantType: string;
  professionalSchool?: string | null;
}

export interface SessionParticipantRegistration {
  code: string;
  status: PresentationRegistrationStatus;
  registeredAt: string;
  cancelledAt?: string | null;
  cancellationReason?: string | null;
  cancellationSource?: CancellationSource | null;
  hasAttended: boolean;
  attendanceTime?: string | null;
  canCancel: boolean;
  participant: SessionParticipantDetail;
}

export interface CancelRegistrationDTO {
  reason?: string;
}

export interface SessionRegistrationSearchParams {
  status?: PresentationRegistrationStatus;
  search?: string;
  page?: number;
  size?: number;
}

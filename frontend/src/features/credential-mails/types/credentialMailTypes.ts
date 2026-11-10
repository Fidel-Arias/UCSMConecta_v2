export type CredentialMailStatus = 'PENDING' | 'SENDING' | 'SENT' | 'FAILED';

/** Cuota diaria de un proveedor de correo (plan gratuito). */
export interface MailProviderQuota {
  key: string;
  name: string;
  dailyLimit: number;
  sentToday: number;
  enabled: boolean;
}

export interface CredentialMailSummary {
  total: number;
  pending: number;
  sending: number;
  sent: number;
  failed: number;
  providers: MailProviderQuota[];
}

export interface CredentialMailItem {
  registrationCode: string;
  fullName: string;
  documentNumber: string;
  email: string | null;
  status: CredentialMailStatus;
  provider: string | null;
  attempts: number;
  lastError: string | null;
  sentAt: string | null;
}

export interface SendCredentialMailsRequest {
  /** Sin códigos: envía a todos los pendientes del congreso hasta agotar la cuota de hoy. */
  registrationCodes?: string[];
  /** Reintenta solo los envíos fallidos. */
  onlyFailed?: boolean;
}

export interface SendCredentialMailsResponse {
  queued: number;
  remainingToday: number;
}

export interface MailProviderCheck {
  ok: boolean;
  message: string;
}

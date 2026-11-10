import axios from 'axios';
import { apiClient } from '../../../services/apiClient';
import type { PageResponse } from '../../schools/types/schoolTypes';
import type {
  CredentialMailItem,
  CredentialMailStatus,
  CredentialMailSummary,
  MailProviderCheck,
  SendCredentialMailsRequest,
  SendCredentialMailsResponse,
} from '../types/credentialMailTypes';

/** El backend de envío aún no existe: un 404/405 activa los datos de ejemplo (sin poder enviar). */
export const isEndpointMissing = (err: unknown): boolean =>
  axios.isAxiosError(err) && (err.response?.status === 404 || err.response?.status === 405);

const base = (congressCode: string) => `/api/v2/congresses/${congressCode}/credential-mails`;

export const credentialMailsApi = {
  async getSummary(congressCode: string): Promise<CredentialMailSummary> {
    const { data } = await apiClient.get<CredentialMailSummary>(`${base(congressCode)}/summary`);
    return data;
  },

  async list(
    congressCode: string,
    params: { status?: CredentialMailStatus; search?: string; page: number; size: number }
  ): Promise<PageResponse<CredentialMailItem>> {
    const { data } = await apiClient.get<PageResponse<CredentialMailItem>>(base(congressCode), { params });
    return data;
  },

  async send(congressCode: string, body: SendCredentialMailsRequest): Promise<SendCredentialMailsResponse> {
    const { data } = await apiClient.post<SendCredentialMailsResponse>(`${base(congressCode)}/send`, body);
    return data;
  },

  /** Conecta y autentica con el proveedor sin enviar ningún correo. */
  async checkProvider(congressCode: string, providerKey: string): Promise<MailProviderCheck> {
    const { data } = await apiClient.post<MailProviderCheck>(`${base(congressCode)}/providers/${providerKey}/check`);
    return data;
  },

  async resend(congressCode: string, registrationCode: string): Promise<SendCredentialMailsResponse> {
    const { data } = await apiClient.post<SendCredentialMailsResponse>(
      `${base(congressCode)}/${registrationCode}/resend`
    );
    return data;
  },
};

// ---------- Datos de ejemplo (solo para ver el diseño; todo ficticio) ----------

export const demoSummary: CredentialMailSummary = {
  total: 700,
  pending: 612,
  sending: 0,
  sent: 71,
  failed: 17,
  providers: [
    { key: 'brevo', name: 'Brevo', dailyLimit: 300, sentToday: 62, enabled: true },
    { key: 'mailjet', name: 'Mailjet', dailyLimit: 200, sentToday: 9, enabled: true },
    { key: 'smtp2go', name: 'SMTP2GO', dailyLimit: 200, sentToday: 0, enabled: true },
  ],
};

const demoNames = [
  'Lucía Ramos Quispe',
  'Mateo Flores Huamán',
  'Valeria Condori Mamani',
  'Diego Paredes Salas',
  'Camila Rojas Vargas',
  'Sebastián Cruz Apaza',
  'Fernanda Díaz Ccori',
  'Adrián Soto Chávez',
  'Daniela Núñez Gutiérrez',
  'Joaquín Mendoza Llanos',
  'Renata Ayala Choque',
  'Bruno Valdivia Torres',
];

export const demoItems: CredentialMailItem[] = demoNames.map((fullName, i) => {
  const status: CredentialMailStatus = i < 4 ? 'SENT' : i === 4 ? 'FAILED' : 'PENDING';
  return {
    registrationCode: `DEMO-${String(i + 1).padStart(4, '0')}`,
    fullName,
    documentNumber: String(70000000 + i * 1371),
    email: `participante${i + 1}@ejemplo.com`,
    status,
    provider: status === 'SENT' ? (i % 2 === 0 ? 'Brevo' : 'Mailjet') : null,
    attempts: status === 'PENDING' ? 0 : 1,
    lastError: status === 'FAILED' ? 'El buzón del destinatario no existe' : null,
    sentAt: status === 'SENT' ? new Date(2026, 10, 10, 8, 15 + i).toISOString() : null,
  };
});

import axios from 'axios';
import { apiClient } from '../../../services/apiClient';

export interface QrIdentifyResult {
  fullName: string;
}

export const qrIdentifyApi = {
  /** Devuelve el nombre del dueño del QR, o `null` si el código no pertenece a nadie. */
  async identify(code: string): Promise<QrIdentifyResult | null> {
    try {
      const { data } = await apiClient.post<QrIdentifyResult>('/api/v2/qr/identify', { code });
      return data;
    } catch (err) {
      if (axios.isAxiosError(err) && err.response?.status === 404) return null;
      throw err;
    }
  },
};

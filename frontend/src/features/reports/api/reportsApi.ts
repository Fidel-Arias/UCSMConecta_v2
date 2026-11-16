import { apiClient } from '../../../services/apiClient';
import {
  ConferenceDayReportResponse,
  PresentationSessionReportResponse,
  RefreshmentReportResponse,
  VotesReportResponse,
  ParticipantAttendanceReportResponse,
} from '../types/reportTypes';

function triggerBlobDownload(data: BlobPart, defaultFilename: string) {
  const blob = new Blob([data], {
    type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  });
  const url = window.URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = defaultFilename;
  document.body.appendChild(link);
  link.click();
  window.URL.revokeObjectURL(url);
  document.body.removeChild(link);
}

export const reportsApi = {
  // 1. Reporte de Asistencia por Día
  async getConferenceDayReport(
    congressCode: string,
    dayCode?: string
  ): Promise<ConferenceDayReportResponse> {
    const params: Record<string, string> = {};
    if (dayCode) params.dayCode = dayCode;

    const response = await apiClient.get<ConferenceDayReportResponse>(
      `/api/v2/congresses/${congressCode}/reports/attendance-by-day`,
      { params }
    );
    return response.data;
  },

  async downloadConferenceDayExcel(congressCode: string, dayCode?: string): Promise<void> {
    const params: Record<string, string> = {};
    if (dayCode) params.dayCode = dayCode;

    const response = await apiClient.get(
      `/api/v2/congresses/${congressCode}/reports/attendance-by-day/export`,
      {
        params,
        responseType: 'blob',
      }
    );

    triggerBlobDownload(response.data, `reporte_asistencia_por_dia_${new Date().toISOString().slice(0, 10)}.xlsx`);
  },

  // 2. Reporte de Asistencia por Sesión de Ponencia
  async getPresentationSessionReport(
    congressCode: string,
    sessionCode?: string
  ): Promise<PresentationSessionReportResponse> {
    const params: Record<string, string> = {};
    if (sessionCode) params.sessionCode = sessionCode;

    const response = await apiClient.get<PresentationSessionReportResponse>(
      `/api/v2/congresses/${congressCode}/reports/attendance-by-session`,
      { params }
    );
    return response.data;
  },

  async downloadPresentationSessionExcel(congressCode: string, sessionCode?: string): Promise<void> {
    const params: Record<string, string> = {};
    if (sessionCode) params.sessionCode = sessionCode;

    const response = await apiClient.get(
      `/api/v2/congresses/${congressCode}/reports/attendance-by-session/export`,
      {
        params,
        responseType: 'blob',
      }
    );

    triggerBlobDownload(response.data, `reporte_asistencia_por_sesion_${new Date().toISOString().slice(0, 10)}.xlsx`);
  },

  // 3. Reporte de Refrigerios
  async getRefreshmentReport(
    congressCode: string,
    status?: string
  ): Promise<RefreshmentReportResponse> {
    const params: Record<string, string> = {};
    if (status) params.status = status;

    const response = await apiClient.get<RefreshmentReportResponse>(
      `/api/v2/congresses/${congressCode}/reports/refreshments`,
      { params }
    );
    return response.data;
  },

  async downloadRefreshmentExcel(congressCode: string, status?: string): Promise<void> {
    const params: Record<string, string> = {};
    if (status) params.status = status;

    const response = await apiClient.get(
      `/api/v2/congresses/${congressCode}/reports/refreshments/export`,
      {
        params,
        responseType: 'blob',
      }
    );

    triggerBlobDownload(response.data, `reporte_refrigerios_${new Date().toISOString().slice(0, 10)}.xlsx`);
  },

  // 4. Reporte de Votaciones por Ponencia
  async getVotesReport(congressCode: string): Promise<VotesReportResponse> {
    const response = await apiClient.get<VotesReportResponse>(
      `/api/v2/congresses/${congressCode}/reports/votes`
    );
    return response.data;
  },

  async downloadVotesExcel(congressCode: string): Promise<void> {
    const response = await apiClient.get(
      `/api/v2/congresses/${congressCode}/reports/votes/export`,
      { responseType: 'blob' }
    );

    triggerBlobDownload(response.data, `reporte_votaciones_${new Date().toISOString().slice(0, 10)}.xlsx`);
  },

  // 5. Asistencias por participante (estado + total de asistencias)
  async getParticipantAttendanceReport(
    congressCode: string,
    status?: string
  ): Promise<ParticipantAttendanceReportResponse> {
    const response = await apiClient.get<ParticipantAttendanceReportResponse>(
      `/api/v2/congresses/${congressCode}/reports/attendance-by-participant`,
      { params: status ? { status } : {} }
    );
    return response.data;
  },

  async downloadParticipantAttendanceExcel(congressCode: string, status?: string): Promise<void> {
    const response = await apiClient.get(
      `/api/v2/congresses/${congressCode}/reports/attendance-by-participant/export`,
      { params: status ? { status } : {}, responseType: 'blob' }
    );

    triggerBlobDownload(response.data, `reporte_asistencia_por_participante_${new Date().toISOString().slice(0, 10)}.xlsx`);
  },
};

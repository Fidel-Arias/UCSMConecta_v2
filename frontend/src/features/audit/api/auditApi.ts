import { apiClient } from '../../../services/apiClient';
import { PageResponse } from '../../schools/types/schoolTypes';
import { AuditLogResponse, AuditLogFilters } from '../types/auditTypes';

export const auditApi = {
  async getAuditLogs(params?: AuditLogFilters): Promise<PageResponse<AuditLogResponse>> {
    const response = await apiClient.get<PageResponse<AuditLogResponse>>('/api/v2/audit-logs', {
      params: {
        search: params?.search || undefined,
        action: params?.action || undefined,
        entityType: params?.entityType || undefined,
        page: params?.page ?? 0,
        size: params?.size ?? 15,
      },
    });
    return response.data;
  },
};

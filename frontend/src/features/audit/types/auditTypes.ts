export interface AuditLogResponse {
  id: number;
  userId: number | null;
  userFullName: string | null;
  userEmail: string | null;
  action: string;
  entityType: string;
  entityId: number | null;
  oldValues: string | null;
  newValues: string | null;
  ipAddress: string | null;
  userAgent: string | null;
  createdAt: string;
}

export interface AuditLogFilters {
  search?: string;
  action?: string;
  entityType?: string;
  page?: number;
  size?: number;
}

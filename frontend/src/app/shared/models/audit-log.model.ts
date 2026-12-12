export type AuditAction =
  | 'LOGIN_SUCCESS'
  | 'LOGIN_FAILED'
  | 'LOGOUT'
  | 'REGISTER'
  | 'ACCOUNT_CREATE'
  | 'ACCOUNT_UPDATE'
  | 'ACCOUNT_ACTIVATE'
  | 'ACCOUNT_DEACTIVATE'
  | 'ROLE_CHANGE'
  | 'PASSWORD_CHANGE'
  | 'PASSWORD_RESET';

export interface AuditLogResponse {
  id: number;
  username: string | null;
  targetUsername: string | null;
  action: AuditAction;
  description: string | null;
  entityType: string | null;
  entityId: number | null;
  success: boolean;
  createdAt: string;
}

export interface AuditLogFilters {
  search: string;
  action: AuditAction | '';
  success: boolean | null;
  page: number;
  size: number;
}

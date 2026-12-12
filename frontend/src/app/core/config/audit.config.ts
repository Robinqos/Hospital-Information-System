import { AuditAction } from '../../shared/models/audit-log.model';

export const AUDIT_ACTION_LABELS: Record<AuditAction, string> = {
  LOGIN_SUCCESS: 'Úspešné prihlásenie',
  LOGIN_FAILED: 'Neúspešné prihlásenie',
  LOGOUT: 'Odhlásenie',
  REGISTER: 'Registrácia',
  ACCOUNT_CREATE: 'Vytvorenie účtu',
  ACCOUNT_UPDATE: 'Úprava účtu',
  ACCOUNT_ACTIVATE: 'Aktivácia účtu',
  ACCOUNT_DEACTIVATE: 'Deaktivácia účtu',
  ROLE_CHANGE: 'Zmena roly',
  PASSWORD_CHANGE: 'Zmena hesla',
  PASSWORD_RESET: 'Reset hesla',
  PATIENT_CREATE: 'Vytvorenie karty pacienta',
  PATIENT_UPDATE: 'Úprava karty pacienta',
  PATIENT_RECORD_VIEW: 'Zobrazenie karty pacienta',
  EXAMINATION_VIEW: 'Zobrazenie vyšetrení',
  EXAMINATION_CREATE: 'Vytvorenie záznamu vyšetrenia',
  EXAMINATION_UPDATE: 'Úprava záznamu vyšetrenia'
};

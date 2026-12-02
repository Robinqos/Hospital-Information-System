import { Role } from '../../shared/models/auth.model';

export const ROLE_LABELS: Record<Role, string> = {
  ADMIN: 'Administrátor',
  DOCTOR: 'Lekár',
  NURSE: 'Sestra',
  RECEPTIONIST: 'Recepčná',
  PATIENT: 'Pacient',
  PHARMACIST: 'Lekárnik'
};

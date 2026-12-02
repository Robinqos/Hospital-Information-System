import { NavigationItem } from '../../shared/models/navigation.model';

export const NAVIGATION_ITEMS: NavigationItem[] = [
  {
    label: 'Prehľad',
    path: '/dashboard',
    roles: [
      'ADMIN',
      'DOCTOR',
      'NURSE',
      'RECEPTIONIST',
      'PATIENT',
      'PHARMACIST'
    ]
  },
  {
    label: 'Používatelia',
    path: '/admin/users',
    roles: ['ADMIN']
  },
  {
    label: 'Ambulancie',
    path: '/admin/clinics',
    roles: ['ADMIN']
  },
  {
    label: 'Zamestnanci',
    path: '/admin/employees',
    roles: ['ADMIN']
  },
  {
    label: 'Pacienti',
    path: '/patients',
    roles: ['DOCTOR', 'NURSE', 'RECEPTIONIST']
  },
  {
    label: 'Vyšetrenia',
    path: '/examinations',
    roles: ['DOCTOR', 'NURSE']
  },
  {
    label: 'Termíny',
    path: '/appointments',
    roles: ['DOCTOR', 'NURSE', 'RECEPTIONIST']
  },
  {
    label: 'Recepty',
    path: '/prescriptions',
    roles: ['DOCTOR']
  },
  {
    label: 'Žiadanky',
    path: '/referrals',
    roles: ['DOCTOR']
  },
  {
    label: 'Moje termíny',
    path: '/portal/appointments',
    roles: ['PATIENT']
  },
  {
    label: 'Moje recepty',
    path: '/portal/prescriptions',
    roles: ['PATIENT']
  },
  {
    label: 'Moje žiadanky',
    path: '/portal/referrals',
    roles: ['PATIENT']
  },
  {
    label: 'Výdaj liekov',
    path: '/pharmacy/dispensing',
    roles: ['PHARMACIST']
  },
  {
    label: 'Zoznam liekov',
    path: '/pharmacy/medications',
    roles: ['PHARMACIST']
  },
  {
    label: 'Audit',
    path: '/admin/audit',
    roles: ['ADMIN']
  }
];

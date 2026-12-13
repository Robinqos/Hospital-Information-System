import { Routes } from '@angular/router';

import { Login } from './features/auth/login/login';
import { Register } from './features/auth/register/register';
import { MainLayout } from './layouts/main-layout/main-layout';
import { Dashboard } from './features/dashboard/dashboard';
import { UserForm } from './features/admin/users/user-form/user-form';
import { UserList } from './features/admin/users/user-list/user-list';
import { AuditList } from './features/admin/audit/audit-list/audit-list';
import { PatientList } from './features/patients/patient-list/patient-list';
import { PatientForm } from './features/patients/patient-form/patient-form';
import { PatientDetail } from './features/patients/patient-detail/patient-detail';
import { Examinations } from './features/examinations/examinations';
import { ExaminationForm } from './features/examinations/examination-form/examination-form';
import { Appointments } from './features/appointments/appointments';
import { Referrals } from './features/referrals/referrals';
import { authGuard } from './core/guards/auth.guard';
import { roleGuard } from './core/guards/role.guard';

export const routes: Routes = [
  {
    path: 'login',
    component: Login
  },
  {
    path: 'register',
    component: Register
  },
  {
    path: '',
    component: MainLayout,
    canActivate: [authGuard],
    canActivateChild: [authGuard],
    children: [
      {
        path: 'dashboard',
        component: Dashboard
      },
      {
        path: 'prescriptions',
        loadComponent: () => import('./features/prescriptions/prescriptions-page/prescriptions-page')
          .then(m => m.PrescriptionsPage),
        canActivate: [roleGuard],
        data: { roles: ['DOCTOR', 'NURSE', 'PHARMACIST', 'ADMIN'] }
      },
      {
        path: 'examinations/:examinationId/prescriptions',
        loadComponent: () => import('./features/prescriptions/prescription-form/prescription-form')
          .then(m => m.PrescriptionForm),
        canActivate: [roleGuard],
        data: { roles: ['DOCTOR', 'NURSE', 'PHARMACIST'] }
      },
      {
        path: 'appointments',
        component: Appointments,
        canActivate: [roleGuard],
        data: { roles: ['DOCTOR', 'NURSE', 'RECEPTIONIST'] }
      },
      {
        path: 'portal/appointments',
        component: Appointments,
        canActivate: [roleGuard],
        data: { roles: ['PATIENT'] }
      },
      {
        path: 'admin/users',
        component: UserList,
        canActivate: [roleGuard],
        data: {
          roles: ['ADMIN']
        }
      },
      {
        path: 'admin/users/new',
        component: UserForm,
        canActivate: [roleGuard],
        data: {
          roles: ['ADMIN']
        }
      },
      {
        path: 'admin/users/:id/edit',
        component: UserForm,
        canActivate: [roleGuard],
        data: {
          roles: ['ADMIN']
        }
      },
      {
        path: 'admin/audit',
        component: AuditList,
        canActivate: [roleGuard],
        data: {
          roles: ['ADMIN']
        }
      },
      {
        path: 'patients',
        component: PatientList,
        canActivate: [roleGuard],
        data: {
          roles: ['DOCTOR', 'NURSE', 'RECEPTIONIST']
        }
      },
      {
        path: 'patients/new',
        component: PatientForm,
        canActivate: [roleGuard],
        data: {
          roles: ['DOCTOR', 'NURSE', 'RECEPTIONIST']
        }
      },
      {
        path: 'patients/:id',
        component: PatientDetail,
        canActivate: [roleGuard],
        data: {
          roles: ['DOCTOR', 'NURSE', 'RECEPTIONIST']
        }
      },
      {
        path: 'patients/:id/edit',
        component: PatientForm,
        canActivate: [roleGuard],
        data: {
          roles: ['DOCTOR', 'NURSE', 'RECEPTIONIST']
        }
      },
      {
        path: 'patients/:patientId/examinations/new',
        component: ExaminationForm,
        canActivate: [roleGuard],
        data: {
          roles: ['DOCTOR']
        }
      },
      {
        path: 'examinations',
        component: Examinations,
        canActivate: [roleGuard],
        data: {
          roles: ['DOCTOR', 'NURSE']
        }
      },
      {
        path: 'examinations/:id/edit',
        component: ExaminationForm,
        canActivate: [roleGuard],
        data: {
          roles: ['DOCTOR']
        }
      },
      {
        path: 'examinations/:examinationId/referrals/new',
        component: Referrals,
        canActivate: [roleGuard],
        data: {
          roles: ['DOCTOR']
        }
      },
      {
        path: 'patients/:patientId/referrals/new',
        component: Referrals,
        canActivate: [roleGuard],
        data: {
          roles: ['DOCTOR']
        }
      },
      {
        path: 'referrals',
        component: Referrals,
        canActivate: [roleGuard],
        data: {
          roles: ['DOCTOR']
        }
      },
      {
        path: 'portal/referrals',
        component: Referrals,
        canActivate: [roleGuard],
        data: {
          roles: ['PATIENT']
        }
      },
      {
        path: '',
        redirectTo: 'dashboard',
        pathMatch: 'full'
      },
      {
        path: 'pharmacy/dispensing',
        loadComponent: () => import('./features/pharmacy/dispensing/dispensing').then(m => m.Dispensing),
        canActivate: [roleGuard],
        data: { roles: ['PHARMACIST'] }
      },
      {
        path: 'pharmacy/stock',
        loadComponent: () => import('./features/pharmacy/stock/medication-stock').then(m => m.MedicationStock),
        canActivate: [roleGuard],
        data: { roles: ['PHARMACIST', 'ADMIN'] }
      },
      {
        path: 'portal/prescriptions',
        loadComponent: () => import('./features/prescriptions/my-prescriptions/my-prescriptions')
          .then(m => m.MyPrescriptions),
        canActivate: [roleGuard],
        data: { roles: ['PATIENT'] }
      }
    ]
  },
  {
    path: '**',
    redirectTo: 'dashboard'
  }
];

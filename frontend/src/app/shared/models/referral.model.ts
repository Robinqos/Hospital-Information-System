import { DiagnosisItem } from './diagnosis.model';

export type ReferralExaminationCategory = 'SPECIALIST' | 'LABORATORY';
export type ReferralUrgency = 'PLANNED' | 'FAST' | 'URGENT';
export type ReferralStatus = 'CREATED' | 'COMPLETED' | 'CANCELLED';

export interface ExaminationType {
  id: number;
  code: string;
  name: string;
  category: ReferralExaminationCategory;
  defaultClinicId: number | null;
  defaultClinicName: string | null;
}

export interface ReferralClinic {
  id: number;
  name: string;
  specialty: string | null;
  address: string | null;
}

export interface ReferralItem {
  id: number;
  examinationId: number;
  patientId: number;
  patientFirstName: string;
  patientLastName: string;
  recordNumber: string;
  requestingDoctorId: number;
  requestingDoctorName: string;
  examinationType: ExaminationType;
  targetClinicId: number;
  targetClinicName: string;
  reason: string;
  clinicalInformation: string | null;
  urgency: ReferralUrgency;
  preferredDate: string | null;
  status: ReferralStatus;
  createdAt: string;
  diagnoses: DiagnosisItem[];
}

export interface ReferralPatientItem {
  id: number;
  examinationType: ExaminationType;
  targetClinicId: number;
  targetClinicName: string;
  urgency: ReferralUrgency;
  preferredDate: string | null;
  status: ReferralStatus;
  createdAt: string;
}

export interface CreateReferralRequest {
  examinationId: number;
  examinationTypeId: number;
  targetClinicId: number;
  reason: string;
  clinicalInformation: string | null;
  urgency: ReferralUrgency;
  preferredDate: string | null;
  diagnosisIds: number[];
}

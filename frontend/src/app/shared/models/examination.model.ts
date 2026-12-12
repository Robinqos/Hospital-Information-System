import { DiagnosisItem } from './diagnosis.model';

export type ExaminationStatus = 'OPEN' | 'CLOSED';

export const EXAMINATION_STATUS_LABELS: Record<ExaminationStatus, string> = {
  OPEN: 'Otvorené',
  CLOSED: 'Uzavreté'
};

export interface ExaminationItem {
  id: number;
  patientId: number;
  patientRecordId: number;
  recordNumber: string;
  patientFirstName: string;
  patientLastName: string;
  patientPersonalNumber: string | null;
  doctorId: number;
  doctorName: string;
  clinicName: string | null;
  examinedAt: string;
  description: string | null;
  finding: string | null;
  status: ExaminationStatus;
  diagnoses: DiagnosisItem[];
}

export interface CreateExaminationRequest {
  description: string | null;
  finding: string | null;
  status: ExaminationStatus;
  diagnosisIds: number[];
}

export interface UpdateExaminationRequest {
  description: string | null;
  finding: string | null;
  status: ExaminationStatus;
  diagnosisIds: number[];
}

export interface ExaminationFilters {
  search: string;
  status: ExaminationStatus | '';
  page: number;
  size: number;
}

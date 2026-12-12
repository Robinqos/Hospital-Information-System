export interface PatientSummary {
  id: number;
  recordId: number;
  recordNumber: string;
  firstName: string;
  lastName: string;
  personalNumber: string | null;
  birthDate: string | null;
  phone: string | null;
  email: string | null;
  insuranceCompany: string | null;
  allergies: string | null;
  primaryDoctorName: string | null;
}

export interface PatientDetail {
  id: number;
  personId: number;
  recordId: number;
  recordNumber: string;
  recordCreatedAt: string;
  firstName: string;
  lastName: string;
  personalNumber: string | null;
  birthDate: string | null;
  email: string | null;
  phone: string | null;
  address: string | null;
  insuranceCompany: string | null;
  allergies: string | null;
  recordNote: string | null;
  primaryDoctorId: number | null;
  primaryDoctorName: string | null;
}

export interface DoctorOption {
  id: number;
  fullName: string;
  position: string;
  clinicName: string | null;
}

export interface PatientUpsertRequest {
  firstName: string;
  lastName: string;
  personalNumber: string | null;
  birthDate: string | null;
  email: string | null;
  phone: string | null;
  address: string | null;
  insuranceCompany: string | null;
  allergies: string | null;
  recordNote: string | null;
  primaryDoctorId: number | null;
}

export interface PatientFilters {
  search: string;
  page: number;
  size: number;
}

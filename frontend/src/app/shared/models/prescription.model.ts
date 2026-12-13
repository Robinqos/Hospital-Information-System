export interface Medication {
  id: number;
  suklCode: string;
  name: string;
  supplement: string | null;
  atcCode: string | null;
  atcNameSk: string | null;
  indicationGroup: string | null;
  dispensingMode: string | null;
  strength: string | null;
  packageQuantity: number | null;
  formCode: string | null;
  stockQuantity: number;
}

export interface PrescriptionItemRequest {
  medicationId: number;
  dosage: string;
  packageCount: number;
  instructions?: string;
}

export interface CreatePrescriptionRequest {
  validUntil?: string;
  note?: string;
  items: PrescriptionItemRequest[];
}

export interface PrescriptionItem {
  medication: Medication;
  dosage: string;
  packageCount: number;
  instructions: string | null;
}

export interface Prescription {
  id: number;
  examinationId: number;
  issuedAt: string;
  validUntil: string;
  status: 'ACTIVE' | 'DISPENSED' | 'CANCELLED';
  dispensedAt: string | null;
  note: string | null;
  items: PrescriptionItem[];
}

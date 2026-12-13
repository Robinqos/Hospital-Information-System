import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_URL } from '../config/api.config';
import { PageResponse } from '../../shared/models/page.model';
import { CreatePrescriptionRequest, Medication, Prescription } from '../../shared/models/prescription.model';

@Injectable({ providedIn: 'root' })
export class PrescriptionService {
  private readonly http = inject(HttpClient);

  searchMedications(query: string, page = 0, size = 25, inStockOnly = false): Observable<PageResponse<Medication>> {
    const params = new HttpParams()
      .set('q', query)
      .set('inStockOnly', inStockOnly)
      .set('page', page)
      .set('size', size);
    return this.http.get<PageResponse<Medication>>(`${API_URL}/medications`, { params });
  }

  getRecentPrescriptions(): Observable<Prescription[]> {
    return this.http.get<Prescription[]>(`${API_URL}/prescriptions`);
  }

  getByExamination(examinationId: number): Observable<Prescription[]> {
    return this.http.get<Prescription[]>(`${API_URL}/examinations/${examinationId}/prescriptions`);
  }

  getByPatientRecord(patientRecordId: number): Observable<Prescription[]> {
    return this.http.get<Prescription[]>(`${API_URL}/patient-records/${patientRecordId}/prescriptions`);
  }

  createPrescription(examinationId: number, payload: CreatePrescriptionRequest): Observable<Prescription> {
    return this.http.post<Prescription>(`${API_URL}/examinations/${examinationId}/prescriptions`, payload);
  }

  adjustStock(medicationId: number, delta: number): Observable<Medication> {
    return this.http.patch<Medication>(`${API_URL}/medications/${medicationId}/stock`, { delta });
  }

  dispensePrescription(prescriptionId: number): Observable<Prescription> {
    return this.http.post<Prescription>(`${API_URL}/prescriptions/${prescriptionId}/dispense`, {});
  }

  getMyPrescriptions(): Observable<Prescription[]> {
    return this.http.get<Prescription[]>(`${API_URL}/prescriptions/my`);
  }
}


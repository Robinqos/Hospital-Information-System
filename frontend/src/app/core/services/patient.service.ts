import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { API_URL } from '../config/api.config';
import {
  CreateExaminationRequest,
  ExaminationItem
} from '../../shared/models/examination.model';
import { PageResponse } from '../../shared/models/page.model';
import {
  DoctorOption,
  PatientDetail,
  PatientFilters,
  PatientSummary,
  PatientUpsertRequest
} from '../../shared/models/patient.model';

@Injectable({
  providedIn: 'root'
})
export class PatientService {

  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${API_URL}/patients`;

  getPatients(
    filters: PatientFilters
  ): Observable<PageResponse<PatientSummary>> {
    let params = new HttpParams()
      .set('page', filters.page)
      .set('size', filters.size);

    if (filters.search.trim()) {
      params = params.set('search', filters.search.trim());
    }

    return this.http.get<PageResponse<PatientSummary>>(this.baseUrl, {
      params
    });
  }

  getDoctorOptions(): Observable<DoctorOption[]> {
    return this.http.get<DoctorOption[]>(`${this.baseUrl}/doctors`);
  }

  getPatient(id: number): Observable<PatientDetail> {
    return this.http.get<PatientDetail>(`${this.baseUrl}/${id}`);
  }

  createPatient(request: PatientUpsertRequest): Observable<PatientDetail> {
    return this.http.post<PatientDetail>(this.baseUrl, request);
  }

  updatePatient(
    id: number,
    request: PatientUpsertRequest
  ): Observable<PatientDetail> {
    return this.http.put<PatientDetail>(`${this.baseUrl}/${id}`, request);
  }

  getPatientExaminations(patientId: number): Observable<ExaminationItem[]> {
    return this.http.get<ExaminationItem[]>(
      `${this.baseUrl}/${patientId}/examinations`
    );
  }

  createExamination(
    patientId: number,
    request: CreateExaminationRequest
  ): Observable<ExaminationItem> {
    return this.http.post<ExaminationItem>(
      `${this.baseUrl}/${patientId}/examinations`,
      request
    );
  }
}

import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { API_URL } from '../config/api.config';
import {
  ExaminationFilters,
  ExaminationItem,
  UpdateExaminationRequest
} from '../../shared/models/examination.model';
import { PageResponse } from '../../shared/models/page.model';

@Injectable({
  providedIn: 'root'
})
export class ExaminationService {

  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${API_URL}/examinations`;

  getExaminations(
    filters: ExaminationFilters
  ): Observable<PageResponse<ExaminationItem>> {
    let params = new HttpParams()
      .set('page', filters.page)
      .set('size', filters.size);

    if (filters.search.trim()) {
      params = params.set('search', filters.search.trim());
    }

    if (filters.status) {
      params = params.set('status', filters.status);
    }

    return this.http.get<PageResponse<ExaminationItem>>(this.baseUrl, {
      params
    });
  }

  getExamination(id: number): Observable<ExaminationItem> {
    return this.http.get<ExaminationItem>(`${this.baseUrl}/${id}`);
  }

  updateExamination(
    id: number,
    request: UpdateExaminationRequest
  ): Observable<ExaminationItem> {
    return this.http.put<ExaminationItem>(`${this.baseUrl}/${id}`, request);
  }
}

import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { API_URL } from '../config/api.config';
import {
  DiagnosisDetail,
  DiagnosisItem,
  DiagnosisSearchParams
} from '../../shared/models/diagnosis.model';
import { PageResponse } from '../../shared/models/page.model';

@Injectable({
  providedIn: 'root'
})
export class DiagnosisService {

  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${API_URL}/diagnoses`;

  getChapters(): Observable<DiagnosisItem[]> {
    return this.http.get<DiagnosisItem[]>(`${this.baseUrl}/chapters`);
  }

  getChildren(parentCode: string): Observable<DiagnosisItem[]> {
    const params = new HttpParams().set('parentCode', parentCode);
    return this.http.get<DiagnosisItem[]>(`${this.baseUrl}/children`, {
      params
    });
  }

  searchDiagnoses(
    searchParams: DiagnosisSearchParams
  ): Observable<PageResponse<DiagnosisItem>> {
    let params = new HttpParams()
      .set('page', String(searchParams.page ?? 0))
      .set('size', String(searchParams.size ?? 20))
      .set('selectableOnly', String(searchParams.selectableOnly ?? false));

    if (searchParams.query && searchParams.query.trim().length > 0) {
      params = params.set('query', searchParams.query.trim());
    }

    if (searchParams.chapterCode && searchParams.chapterCode.trim().length > 0) {
      params = params.set('chapterCode', searchParams.chapterCode.trim());
    }

    return this.http.get<PageResponse<DiagnosisItem>>(this.baseUrl, { params });
  }

  getDiagnosisDetail(id: number): Observable<DiagnosisDetail> {
    return this.http.get<DiagnosisDetail>(`${this.baseUrl}/${id}`);
  }
}

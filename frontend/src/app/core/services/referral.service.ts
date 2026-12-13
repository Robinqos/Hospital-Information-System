import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { API_URL } from '../config/api.config';
import { PageResponse } from '../../shared/models/page.model';
import {
  CreateReferralRequest,
  ExaminationType,
  ReferralClinic,
  ReferralItem,
  ReferralPatientItem,
  ReferralStatus
} from '../../shared/models/referral.model';

@Injectable({
  providedIn: 'root'
})
export class ReferralService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${API_URL}/referrals`;

  getTypes(): Observable<ExaminationType[]> {
    return this.http.get<ExaminationType[]>(API_URL + '/referral-types');
  }

  getClinics(): Observable<ReferralClinic[]> {
    return this.http.get<ReferralClinic[]>(API_URL + '/referral-clinics');
  }

  getReferrals(
    search: string,
    status: ReferralStatus | '',
    page: number,
    size: number
  ): Observable<PageResponse<ReferralItem>> {
    let params = new HttpParams()
      .set('page', page)
      .set('size', size);
    if (search.trim()) {
      params = params.set('search', search.trim());
    }
    if (status) {
      params = params.set('status', status);
    }
    return this.http.get<PageResponse<ReferralItem>>(this.baseUrl, { params });
  }

  getOwnReferrals(
    page: number,
    size: number
  ): Observable<PageResponse<ReferralPatientItem>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<PageResponse<ReferralPatientItem>>(
      API_URL + '/me/referrals',
      { params }
    );
  }

  getReferral(id: number): Observable<ReferralItem> {
    return this.http.get<ReferralItem>(`${this.baseUrl}/${id}`);
  }

  create(request: CreateReferralRequest): Observable<ReferralItem> {
    return this.http.post<ReferralItem>(this.baseUrl, request);
  }

  updateStatus(id: number, status: ReferralStatus): Observable<ReferralItem> {
    return this.http.put<ReferralItem>(`${this.baseUrl}/${id}/status`, { status });
  }
}

import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { API_URL } from '../config/api.config';
import { PageResponse } from '../../shared/models/page.model';

import {
  AuditAction,
  AuditLogResponse,
  AuditLogFilters
} from '../../shared/models/audit-log.model';

@Injectable({
  providedIn: 'root'
})
export class AdminAuditService {

  private readonly http = inject(HttpClient);

  private readonly auditUrl = `${API_URL}/admin/audit`;

  getLogs(
    filters: AuditLogFilters
  ): Observable<PageResponse<AuditLogResponse>> {

    let params = new HttpParams()
      .set('page', filters.page)
      .set('size', filters.size);

    if (filters.search.trim()) {
      params = params.set('search', filters.search.trim());
    }

    if (filters.action) {
      params = params.set('action', filters.action);
    }

    if (filters.success !== null) {
      params = params.set('success', filters.success);
    }

    return this.http.get<PageResponse<AuditLogResponse>>(
      this.auditUrl,
      { params }
    );
  }

  getActions(): Observable<AuditAction[]> {
    return this.http.get<AuditAction[]>(
      `${this.auditUrl}/actions`
    );
  }
}

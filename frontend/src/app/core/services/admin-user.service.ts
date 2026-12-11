import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { API_URL } from '../config/api.config';
import { Role } from '../../shared/models/auth.model';
import { PageResponse } from '../../shared/models/page.model';

import {
  AdminUserResponse,
  AdminUserFilters,
  CreateUserRequest,
  UpdateUserRequest,
  UpdateUserStatusRequest,
  ResetPasswordRequest
} from '../../shared/models/admin-user.model';

@Injectable({
  providedIn: 'root'
})
export class AdminUserService {

  private readonly http = inject(HttpClient);

  private readonly usersUrl = `${API_URL}/admin/users`;
  private readonly rolesUrl = `${API_URL}/admin/roles`;

  getUsers(
    filters: AdminUserFilters
  ): Observable<PageResponse<AdminUserResponse>> {

    let params = new HttpParams()
      .set('page', filters.page)
      .set('size', filters.size);

    if (filters.search.trim()) {
      params = params.set('search', filters.search.trim());
    }

    if (filters.role) {
      params = params.set('role', filters.role);
    }

    if (filters.enabled !== null) {
      params = params.set('enabled', filters.enabled);
    }

    return this.http.get<PageResponse<AdminUserResponse>>(
      this.usersUrl,
      { params }
    );
  }

  getUser(id: number): Observable<AdminUserResponse> {
    return this.http.get<AdminUserResponse>(
      `${this.usersUrl}/${id}`
    );
  }

  createUser(
    request: CreateUserRequest
  ): Observable<AdminUserResponse> {

    return this.http.post<AdminUserResponse>(
      this.usersUrl,
      request
    );
  }

  updateUser(
    id: number,
    request: UpdateUserRequest
  ): Observable<AdminUserResponse> {

    return this.http.put<AdminUserResponse>(
      `${this.usersUrl}/${id}`,
      request
    );
  }

  updateUserStatus(
    id: number,
    request: UpdateUserStatusRequest
  ): Observable<AdminUserResponse> {

    return this.http.patch<AdminUserResponse>(
      `${this.usersUrl}/${id}/status`,
      request
    );
  }

  resetPassword(
    id: number,
    request: ResetPasswordRequest
  ): Observable<void> {

    return this.http.patch<void>(
      `${this.usersUrl}/${id}/password`,
      request
    );
  }

  getRoles(): Observable<Role[]> {
    return this.http.get<Role[]>(this.rolesUrl);
  }
}

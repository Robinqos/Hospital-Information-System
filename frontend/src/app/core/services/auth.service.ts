import { Injectable, inject, signal, computed } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';

import { API_URL } from '../config/api.config';
import {
  LoginRequest,
  LoginResponse,
  UserResponse,
  RegisterRequest,
  RegisterResponse
} from '../../shared/models/auth.model';

@Injectable({
  providedIn: 'root'
})
export class AuthService {

  private readonly http = inject(HttpClient);

  private readonly storageKey = 'nis_auth';

  private readonly authState = signal<LoginResponse | null>(
    this.loadAuthState()
  );

  readonly token = computed(() => this.authState()?.token ?? null);
  readonly username = computed(() => this.authState()?.username ?? null);
  readonly role = computed(() => this.authState()?.role ?? null);

  readonly isAuthenticated = computed(() => this.token() !== null);

  login(request: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(
      `${API_URL}/auth/login`,
      request
    ).pipe(
      tap(response => {
        sessionStorage.setItem(
          this.storageKey,
          JSON.stringify(response)
        );

        this.authState.set(response);
      })
    );
  }

  getCurrentUser(): Observable<UserResponse> {
    return this.http.get<UserResponse>(`${API_URL}/auth/me`);
  }

  logout(): void {
    sessionStorage.removeItem(this.storageKey);
    this.authState.set(null);
  }

  private loadAuthState(): LoginResponse | null {
    const stored = sessionStorage.getItem(this.storageKey);

    if (!stored) {
      return null;
    }

    try {
      return JSON.parse(stored) as LoginResponse;
    } catch {
      sessionStorage.removeItem(this.storageKey);
      return null;
    }
  }

  logoutRequest(): Observable<void> {
    return this.http.post<void>(
      `${API_URL}/auth/logout`,
      null
    );
  }

  register(request: RegisterRequest): Observable<RegisterResponse> {
    return this.http.post<RegisterResponse>(
      `${API_URL}/auth/register`,
      request
    );
  }
}

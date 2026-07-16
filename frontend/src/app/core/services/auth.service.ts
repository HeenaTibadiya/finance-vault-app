import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import {
  AuthResponse,
  LoginRequest,
  LoginResponse,
  RegisterRequest,
  TwoFactorSetupResponse,
  TwoFactorStatusResponse,
  UserProfile,
} from '../models/auth.model';

const TOKEN_KEY = 'fv_token';
const REFRESH_TOKEN_KEY = 'fv_refresh_token';
const REMEMBER_KEY = 'fv_remember';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly apiUrl = '/api/auth';

  // signal so components can react to auth state without manual subscriptions
  currentUser = signal<UserProfile | null>(null);
  isAuthenticated = signal<boolean>(false);

  constructor(private http: HttpClient) {}

  login(request: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${this.apiUrl}/login`, request).pipe(
      tap((response) => {
        if (!response.requiresTwoFactor) {
          this.handleAuthSuccess(response as Required<LoginResponse>, request.rememberMe);
        }
      })
    );
  }

  completeTwoFactorChallenge(preAuthToken: string, code: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.apiUrl}/2fa/challenge`, { preAuthToken, code }).pipe(
      tap((response) => this.handleAuthSuccess(response, this.wasRememberMe()))
    );
  }

  register(request: RegisterRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.apiUrl}/register`, request).pipe(
      tap((response) => this.handleAuthSuccess(response, true))
    );
  }

  refreshAccessToken(): Observable<AuthResponse> {
    const refreshToken = this.getRefreshToken();
    return this.http.post<AuthResponse>(`${this.apiUrl}/refresh`, { refreshToken }).pipe(
      tap((response) => this.handleAuthSuccess(response, this.wasRememberMe()))
    );
  }

  logout(): void {
    const refreshToken = this.getRefreshToken();
    if (refreshToken) {
      // Best-effort server-side revocation; don't block local logout on it.
      this.http.post(`${this.apiUrl}/logout`, { refreshToken }).subscribe({ error: () => {} });
    }

    localStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(REFRESH_TOKEN_KEY);
    sessionStorage.removeItem(REFRESH_TOKEN_KEY);
    localStorage.removeItem(REMEMBER_KEY);
    this.currentUser.set(null);
    this.isAuthenticated.set(false);
  }

  getToken(): string | null {
    return localStorage.getItem(TOKEN_KEY) ?? sessionStorage.getItem(TOKEN_KEY);
  }

  getRefreshToken(): string | null {
    return localStorage.getItem(REFRESH_TOKEN_KEY) ?? sessionStorage.getItem(REFRESH_TOKEN_KEY);
  }

  // Re-hydrates currentUser/isAuthenticated after a page refresh, when only the
  // token (not the in-memory signals) survived.
  loadCurrentUser(): Observable<UserProfile> {
    return this.http.get<UserProfile>(`${this.apiUrl}/me`).pipe(
      tap((user) => {
        this.currentUser.set(user);
        this.isAuthenticated.set(true);
      })
    );
  }

  getTwoFactorStatus(): Observable<TwoFactorStatusResponse> {
    return this.http.get<TwoFactorStatusResponse>(`${this.apiUrl}/2fa/status`);
  }

  setupTwoFactor(): Observable<TwoFactorSetupResponse> {
    return this.http.post<TwoFactorSetupResponse>(`${this.apiUrl}/2fa/setup`, {});
  }

  verifyTwoFactorSetup(code: string): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/2fa/verify`, { code });
  }

  disableTwoFactor(code: string): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/2fa/disable`, { code });
  }

  forgotPassword(email: string): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/forgot-password`, { email });
  }

  resetPassword(token: string, newPassword: string): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/reset-password`, { token, newPassword });
  }

  private wasRememberMe(): boolean {
    return localStorage.getItem(REMEMBER_KEY) === 'true';
  }

  private handleAuthSuccess(response: AuthResponse, persist: boolean): void {
    const storage = persist ? localStorage : sessionStorage;
    storage.setItem(TOKEN_KEY, response.token);
    storage.setItem(REFRESH_TOKEN_KEY, response.refreshToken);
    localStorage.setItem(REMEMBER_KEY, String(persist));
    this.currentUser.set(response.user ?? this.currentUser());
    this.isAuthenticated.set(true);
  }
}

export interface LoginRequest {
  email: string;
  password: string;
  rememberMe: boolean;
}

export interface RegisterRequest {
  email: string;
  password: string;
  displayName: string;
}

export interface AuthResponse {
  token: string;
  expiresIn: number;
  refreshToken: string;
  user: UserProfile;
}

/** Login can either complete immediately or require a second 2FA step. */
export interface LoginResponse {
  requiresTwoFactor: boolean;
  preAuthToken?: string;
  token?: string;
  expiresIn?: number;
  refreshToken?: string;
  user?: UserProfile;
}

export interface TwoFactorChallengeRequest {
  preAuthToken: string;
  code: string;
}

export interface TwoFactorSetupResponse {
  secret: string;
  otpAuthUri: string;
}

export interface TwoFactorStatusResponse {
  enabled: boolean;
}

export interface UserProfile {
  id: string;
  email: string;
  displayName: string;
}

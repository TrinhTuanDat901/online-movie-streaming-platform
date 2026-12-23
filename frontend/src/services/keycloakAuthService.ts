import { apiClient } from './apiClient';
import { ApiResponse, AuthTokenResponse, UserProfile } from '../types';

export const AUTH_MODE = (import.meta.env.VITE_AUTH_MODE || 'local') as 'local' | 'keycloak';
const KC_URL = import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8180';
const KC_REALM = import.meta.env.VITE_KEYCLOAK_REALM || 'movie-platform';
const KC_CLIENT_ID = import.meta.env.VITE_KEYCLOAK_CLIENT_ID || 'movie-platform-web';

const PKCE_VERIFIER_KEY = 'phimbui_pkce_verifier';
const RETURN_URL_KEY = 'phimbui_return_url';

function base64UrlEncode(buf: ArrayBuffer): string {
  const bytes = new Uint8Array(buf);
  let binary = '';
  bytes.forEach((b) => (binary += String.fromCharCode(b)));
  return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

async function generatePkcePair() {
  const randomBytes = new Uint8Array(32);
  crypto.getRandomValues(randomBytes);
  const verifier = base64UrlEncode(randomBytes.buffer);
  const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier));
  const challenge = base64UrlEncode(digest);
  return { verifier, challenge };
}

export const keycloakAuthService = {
  async startKeycloakLogin(returnUrl = '/phimhay', idpHint?: 'google') {
    const { verifier, challenge } = await generatePkcePair();
    sessionStorage.setItem(PKCE_VERIFIER_KEY, verifier);
    sessionStorage.setItem(RETURN_URL_KEY, returnUrl);
    const redirectUri = `${window.location.origin}/auth/callback`;
    const params = new URLSearchParams({
      client_id: KC_CLIENT_ID,
      redirect_uri: redirectUri,
      response_type: 'code',
      scope: 'openid profile email',
      code_challenge: challenge,
      code_challenge_method: 'S256',
    });
    if (idpHint) params.set('kc_idp_hint', idpHint);
    window.location.href = `${KC_URL}/realms/${KC_REALM}/protocol/openid-connect/auth?${params.toString()}`;
  },

  async completeKeycloakCallback(code: string): Promise<{ accessToken: string; refreshToken?: string; returnUrl: string }> {
    const verifier = sessionStorage.getItem(PKCE_VERIFIER_KEY) || '';
    const returnUrl = sessionStorage.getItem(RETURN_URL_KEY) || '/phimhay';
    const redirectUri = `${window.location.origin}/auth/callback`;

    const body = new URLSearchParams({
      grant_type: 'authorization_code',
      client_id: KC_CLIENT_ID,
      code,
      redirect_uri: redirectUri,
      code_verifier: verifier,
    });

    const res = await fetch(`${KC_URL}/realms/${KC_REALM}/protocol/openid-connect/token`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: body.toString(),
    });
    if (!res.ok) throw new Error('Không thể trao đổi mã xác thực OIDC PKCE với Keycloak');
    const data = await res.json();
    sessionStorage.removeItem(PKCE_VERIFIER_KEY);
    return { accessToken: data.access_token, refreshToken: data.refresh_token, returnUrl };
  },

  getKeycloakLogoutUrl(): string {
    const params = new URLSearchParams({
      client_id: KC_CLIENT_ID,
      post_logout_redirect_uri: `${window.location.origin}/phimhay`,
    });
    return `${KC_URL}/realms/${KC_REALM}/protocol/openid-connect/logout?${params.toString()}`;
  },

  async loginLocal(email: string, password: string): Promise<AuthTokenResponse> {
    const { data } = await apiClient.post<ApiResponse<AuthTokenResponse>>('/api/v1/auth/login', { email, password });
    return data.result;
  },

  async loginWithGoogleLocal(email?: string): Promise<AuthTokenResponse> {
    const { data } = await apiClient.post<ApiResponse<AuthTokenResponse>>('/api/v1/auth/google-demo', { email });
    return data.result;
  },

  async register(payload: { firstName: string; lastName: string; email: string; password: string }): Promise<UserProfile> {
    const { data } = await apiClient.post<ApiResponse<UserProfile>>('/api/v1/auth/register', payload);
    return data.result;
  },

  async forgotPassword(email: string): Promise<string> {
    const { data } = await apiClient.post<ApiResponse<void>>('/api/v1/auth/forgot-password', { email });
    return data.message;
  },

  async fetchMe(): Promise<UserProfile> {
    const { data } = await apiClient.get<ApiResponse<UserProfile>>('/api/v1/me');
    return data.result;
  },
};

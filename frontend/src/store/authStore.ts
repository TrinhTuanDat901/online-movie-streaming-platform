import { create } from 'zustand';
import { UserProfile } from '../types';

const TOKEN_KEY = 'phimbui_access_token';
const REFRESH_KEY = 'phimbui_refresh_token';
const USER_KEY = 'phimbui_user_profile';

function loadStoredUser(): UserProfile | null {
  try {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? (JSON.parse(raw) as UserProfile) : null;
  } catch {
    return null;
  }
}

interface AuthState {
  accessToken: string | null;
  refreshToken: string | null;
  user: UserProfile | null;
  memberGateOpen: boolean;
  memberGateAction: string | null;
  returnUrl: string | null;

  setSession: (accessToken: string, refreshToken: string | null, user: UserProfile) => void;
  setUser: (user: UserProfile) => void;
  clearSession: () => void;
  openMemberGate: (actionLabel: string, returnUrl?: string) => void;
  closeMemberGate: () => void;
}

export const useAuthStore = create<AuthState>((set) => ({
  accessToken: localStorage.getItem(TOKEN_KEY),
  refreshToken: localStorage.getItem(REFRESH_KEY),
  user: loadStoredUser(),
  memberGateOpen: false,
  memberGateAction: null,
  returnUrl: null,

  setSession: (accessToken, refreshToken, user) => {
    localStorage.setItem(TOKEN_KEY, accessToken);
    if (refreshToken) localStorage.setItem(REFRESH_KEY, refreshToken);
    localStorage.setItem(USER_KEY, JSON.stringify(user));
    set({ accessToken, refreshToken, user, memberGateOpen: false });
  },

  setUser: (user) => {
    localStorage.setItem(USER_KEY, JSON.stringify(user));
    set({ user });
  },

  clearSession: () => {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(REFRESH_KEY);
    localStorage.removeItem(USER_KEY);
    set({ accessToken: null, refreshToken: null, user: null });
  },

  openMemberGate: (actionLabel, returnUrl) =>
    set({
      memberGateOpen: true,
      memberGateAction: actionLabel,
      returnUrl: returnUrl || window.location.pathname + window.location.search,
    }),

  closeMemberGate: () => set({ memberGateOpen: false, memberGateAction: null }),
}));

import { create } from 'zustand';
import { jwtDecode } from 'jwt-decode';
import { login as loginRequest, register as registerRequest } from '../services/authService';

const TOKEN_KEY = 'graphgen_token';
const USER_KEY = 'graphgen_user';

// Dashboard each role is redirected to after a successful login.
export const ROLE_REDIRECT = {
  admin: '/admin/dashboard',
  contributor: '/user/algorithms',
  user: '/user/graphs',
};

function readStorage(key, storage) {
  try {
    return storage.getItem(key);
  } catch {
    return null;
  }
}

function loadToken() {
  return readStorage(TOKEN_KEY, localStorage) || readStorage(TOKEN_KEY, sessionStorage);
}

function loadUser() {
  const raw = readStorage(USER_KEY, localStorage) || readStorage(USER_KEY, sessionStorage);
  try {
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

function persist(token, user, remember) {
  const primary = remember ? localStorage : sessionStorage;
  const secondary = remember ? sessionStorage : localStorage;
  primary.setItem(TOKEN_KEY, token);
  primary.setItem(USER_KEY, JSON.stringify(user));
  secondary.removeItem(TOKEN_KEY);
  secondary.removeItem(USER_KEY);
}

// The backend returns user info inside the JWT. Prefer that; fall back to the
// explicit payload when the token cannot be decoded.
function userFromToken(token, fallback) {
  try {
    const claims = jwtDecode(token);
    return {
      id: claims.userId ?? fallback?.id,
      email: claims.email ?? fallback?.email,
      name: claims.displayName ?? fallback?.name ?? claims.sub,
      role: (claims.role ?? fallback?.role)?.toLowerCase(),
    };
  } catch {
    return fallback;
  }
}

// ponytail: page-load check only; mid-session expiry caught by 401 interceptor
function initAuth() {
  const token = loadToken();
  const user = loadUser();
  if (!token) return { token: null, user: null };
  try {
    const { exp } = jwtDecode(token);
    if (!exp || exp * 1000 < Date.now()) throw new Error('expired');
    return { token, user };
  } catch {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(USER_KEY);
    return { token: null, user: null };
  }
}

export const useAuthStore = create((set) => ({
  ...initAuth(),
  loading: false,
  error: null,

  login: async (email, password, remember = false) => {
    set({ loading: true, error: null });
    try {
      const { token, ...rest } = await loginRequest(email, password);
      const user = userFromToken(token, rest.user);
      persist(token, user, remember);
      set({ token, user, loading: false });
      return { ok: true, redirectTo: ROLE_REDIRECT[user.role] || ROLE_REDIRECT.user };
    } catch (err) {
      const message = err?.response?.data?.message || err?.message || 'Login failed';
      set({ loading: false, error: message });
      return { ok: false, error: message };
    }
  },

  register: async ({ displayName, email, password }) => {
    set({ loading: true, error: null });
    try {
      const { token, ...rest } = await registerRequest({ displayName, email, password });
      const user = userFromToken(token, rest.user);
      persist(token, user, false);
      set({ token, user, loading: false });
      return { ok: true, redirectTo: ROLE_REDIRECT[user.role] || ROLE_REDIRECT.user };
    } catch (err) {
      const message = err?.response?.data?.message || err?.message || 'Registration failed';
      set({ loading: false, error: message });
      return { ok: false, error: message };
    }
  },

  logout: () => {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(USER_KEY);
    set({ token: null, user: null, error: null });
  },
}));

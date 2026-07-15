import { create } from 'zustand';
import { login as loginRequest } from '../services/authService';

const TOKEN_KEY = 'graphgen_token';
const USER_KEY = 'graphgen_user';

// Dashboard each role is redirected to after a successful login.
export const ROLE_REDIRECT = {
  admin: '/admin/dashboard',
  contributor: '/contributor/dashboard',
  user: '/user/dashboard',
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

export const useAuthStore = create((set) => ({
  token: loadToken(),
  user: loadUser(),
  loading: false,
  error: null,

  login: async (email, password, remember = false) => {
    set({ loading: true, error: null });
    try {
      const { token, user } = await loginRequest(email, password);
      persist(token, user, remember);
      set({ token, user, loading: false });
      return { ok: true, redirectTo: ROLE_REDIRECT[user.role] || ROLE_REDIRECT.user };
    } catch (err) {
      const message = err?.response?.data?.message || err?.message || 'Login failed';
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

import { describe, it, expect, vi } from 'vitest';
import axios from 'axios';
import { login, register, getMe, changePassword } from './authService';

vi.mock('axios');

// Mirror how authService resolves its base URL (VITE_API_URL || '/api').
const BASE = import.meta.env.VITE_API_URL || '/api';

describe('authService', () => {
  it('login posts credentials to the auth login endpoint', async () => {
    axios.post.mockResolvedValue({ data: { token: 't' } });
    const res = await login('a@b.c', 'pw');
    expect(axios.post).toHaveBeenCalledWith(`${BASE}/auth/login`, {
      email: 'a@b.c',
      password: 'pw',
    });
    expect(res).toEqual({ token: 't' });
  });

  it('register posts all fields to the auth register endpoint', async () => {
    axios.post.mockResolvedValue({ data: { id: 1 } });
    await register({ displayName: 'D', username: 'u', email: 'e', password: 'p' });
    expect(axios.post).toHaveBeenCalledWith(`${BASE}/auth/register`, {
      displayName: 'D',
      username: 'u',
      email: 'e',
      password: 'p',
    });
  });

  it('getMe gets the auth me endpoint', async () => {
    axios.get.mockResolvedValue({ data: { id: 2 } });
    const res = await getMe();
    expect(axios.get).toHaveBeenCalledWith(`${BASE}/auth/me`);
    expect(res).toEqual({ id: 2 });
  });

  it('changePassword posts to the change-password endpoint', async () => {
    axios.post.mockResolvedValue({ data: { ok: true } });
    await changePassword('old', 'new');
    expect(axios.post).toHaveBeenCalledWith(`${BASE}/auth/change-password`, {
      currentPassword: 'old',
      newPassword: 'new',
    });
  });
});

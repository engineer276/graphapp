import axios from 'axios';
import api from './api';

const API_BASE_URL = import.meta.env.VITE_API_URL || '/api';

export async function login(email, password) {
  const response = await axios.post(`${API_BASE_URL}/auth/login`, { email, password });
  return response.data;
}

export async function register({ displayName, username, email, password }) {
  const response = await axios.post(`${API_BASE_URL}/auth/register`, {
    displayName,
    username,
    email,
    password,
  });
  return response.data;
}

export async function getMe() {
  const response = await api.get('/auth/me');
  return response.data;
}

export async function changePassword(currentPassword, newPassword) {
  const response = await api.post('/auth/change-password', {
    oldPassword: currentPassword,
    newPassword,
  });
  return response.data;
}

export default { login, register, getMe, changePassword };

import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api';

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
  const response = await axios.get(`${API_BASE_URL}/auth/me`);
  return response.data;
}

export async function changePassword(currentPassword, newPassword) {
  const response = await axios.post(`${API_BASE_URL}/auth/change-password`, {
    currentPassword,
    newPassword,
  });
  return response.data;
}

export default { login, register, getMe, changePassword };

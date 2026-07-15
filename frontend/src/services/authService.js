import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api';

// TODO: Replace the mock with the real backend endpoint POST /auth/login once it is available.
// Expected response shape: { token: string, user: { email, name, role: 'admin' | 'contributor' | 'user' } }
const USE_MOCK = true;

// Demo accounts for testing the UI (any non-empty password works, except the special cases below):
//   admin@graphgen.studio       -> role: admin
//   contributor@graphgen.studio -> role: contributor
//   any other email             -> role: user
// Special cases to exercise error states:
//   password "wrong"            -> rejected as invalid credentials
//   email starting with "locked" -> rejected as a locked account
const DEMO_ACCOUNTS = {
  'admin@graphgen.studio': { role: 'admin', name: 'Admin User' },
  'contributor@graphgen.studio': { role: 'contributor', name: 'Contributor User' },
};

function mockLogin(email, password) {
  return new Promise((resolve, reject) => {
    setTimeout(() => {
      if (password === 'wrong') {
        reject(new Error('Invalid email or password'));
        return;
      }
      if (email.toLowerCase().startsWith('locked')) {
        reject(new Error('This account has been locked. Contact an administrator.'));
        return;
      }
      const demo = DEMO_ACCOUNTS[email.toLowerCase()];
      const role = demo?.role || 'user';
      const name = demo?.name || email.split('@')[0];
      resolve({
        token: 'mock-jwt.' + btoa(email) + '.signature',
        user: { email, name, role },
      });
    }, 800);
  });
}

export async function login(email, password) {
  if (USE_MOCK) {
    return mockLogin(email, password);
  }
  const response = await axios.post(`${API_BASE_URL}/auth/login`, { email, password });
  return response.data;
}

export default { login };

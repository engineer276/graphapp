import { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { Network, Eye, EyeOff, AlertTriangle, CheckCircle2 } from 'lucide-react';
import { useAuthStore } from '../store/authStore';
import Input from '../components/ui/Input';
import Button from '../components/ui/Button';

import ThemeToggle from '../components/ThemeToggle';
const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export default function Register() {
  const navigate = useNavigate();
  const register = useAuthStore((s) => s.register);

  const [form, setForm] = useState({ displayName: '', email: '', password: '', confirm: '' });
  const [showPassword, setShowPassword] = useState(false);
  const [errors, setErrors] = useState({});
  const [serverError, setServerError] = useState('');
  const [loading, setLoading] = useState(false);

  function update(field, value) {
    setForm((f) => ({ ...f, [field]: value }));
  }

  function validate() {
    const next = {};
    if (!form.displayName.trim()) next.displayName = 'Display name is required';
    if (!form.email) next.email = 'Email is required';
    else if (!EMAIL_RE.test(form.email)) next.email = 'Enter a valid email address';
    if (!form.password) next.password = 'Password is required';
    else if (form.password.length < 6) next.password = 'Password must be at least 6 characters';
    if (form.confirm !== form.password) next.confirm = 'Passwords do not match';
    setErrors(next);
    return Object.keys(next).length === 0;
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setServerError('');
    if (!validate()) return;
    setLoading(true);
    const username = form.email.split('@')[0].replace(/[^a-zA-Z0-9_.]/g, '').toLowerCase();
    const result = await register({
      displayName: form.displayName.trim(),
      username,
      email: form.email,
      password: form.password,
    });
    setLoading(false);
    if (result.ok) {
      navigate(result.redirectTo, { replace: true });
    } else {
      setServerError(result.error);
    }
  }

  return (
    <div className="relative min-h-screen w-full overflow-hidden bg-night text-ink flex items-center justify-center px-4">
      <div className="pointer-events-none absolute inset-0 dot-grid-dark opacity-60" />
      <div className="pointer-events-none absolute -top-32 -left-32 h-96 w-96 rounded-full bg-accent/20 blur-3xl" />
      <div className="pointer-events-none absolute -bottom-32 -right-32 h-96 w-96 rounded-full bg-accent-teal/20 blur-3xl" />

      <div className="absolute right-4 top-4 z-20">
        <ThemeToggle />
      </div>
      <div className="relative w-full max-w-[440px]">
        <div className="rounded-card border border-edge bg-night-surface p-8 shadow-2xl">
          <div className="mb-6 flex flex-col items-center text-center">
            <div className="mb-3 flex items-center gap-2">
              <Network className="h-8 w-8 text-accent" />
              <span className="text-xl font-bold text-ink">GraphGen Studio</span>
            </div>
            <h1 className="text-2xl font-semibold text-ink">Create your account</h1>
            <p className="mt-1 text-sm text-ink-soft">Sign up to start building graphs</p>
          </div>

          {serverError && (
            <div
              role="alert"
              className="mb-5 flex items-start gap-2 rounded-input border border-danger/40 bg-danger/10 px-3 py-2.5 text-sm text-danger"
            >
              <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0" />
              <span>{serverError}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} noValidate>
            <div className="space-y-4">
              <Input
                label="Display Name"
                name="displayName"
                autoComplete="name"
                placeholder="Jane Doe"
                value={form.displayName}
                onChange={(e) => update('displayName', e.target.value)}
                error={errors.displayName}
              />

              <Input
                label="Email"
                type="email"
                name="email"
                autoComplete="email"
                placeholder="you@example.com"
                value={form.email}
                onChange={(e) => update('email', e.target.value)}
                error={errors.email}
              />

              <div>
                <label htmlFor="password" className="mb-2 block text-sm font-medium text-ink-soft">
                  Password
                </label>
                <Input
                  id="password"
                  type={showPassword ? 'text' : 'password'}
                  name="password"
                  autoComplete="new-password"
                  placeholder="••••••••"
                  value={form.password}
                  onChange={(e) => update('password', e.target.value)}
                  error={errors.password}
                  rightAdornment={
                    <button
                      type="button"
                      onClick={() => setShowPassword((v) => !v)}
                      className="text-ink-muted transition-colors hover:text-ink"
                      aria-label={showPassword ? 'Hide password' : 'Show password'}
                    >
                      {showPassword ? <EyeOff className="h-5 w-5" /> : <Eye className="h-5 w-5" />}
                    </button>
                  }
                />
              </div>

              <Input
                label="Confirm Password"
                type={showPassword ? 'text' : 'password'}
                name="confirm"
                autoComplete="new-password"
                placeholder="••••••••"
                value={form.confirm}
                onChange={(e) => update('confirm', e.target.value)}
                error={errors.confirm}
              />

              <Button type="submit" fullWidth loading={loading} disabled={loading}>
                {loading ? 'Creating account…' : 'Create account'}
              </Button>
            </div>
          </form>

          <p className="mt-6 flex items-center justify-center gap-1.5 text-center text-sm text-ink-soft">
            <CheckCircle2 className="h-4 w-4 text-success" />
            Already have an account?{' '}
            <Link to="/login" className="font-medium text-accent hover:underline">
              Sign in
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}

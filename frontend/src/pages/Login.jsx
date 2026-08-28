import { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { Network, Eye, EyeOff, AlertTriangle } from 'lucide-react';
import { useAuthStore } from '../store/authStore';
import Input from '../components/ui/Input';
import Checkbox from '../components/ui/Checkbox';
import Button from '../components/ui/Button';
import ThemeToggle from '../components/ThemeToggle';

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export default function Login() {
  const navigate = useNavigate();
  const login = useAuthStore((s) => s.login);

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [remember, setRemember] = useState(false);
  const [errors, setErrors] = useState({});
  const [serverError, setServerError] = useState('');
  const [loading, setLoading] = useState(false);

  function validate() {
    const next = {};
    if (!email) next.email = 'Email is required';
    else if (!EMAIL_RE.test(email)) next.email = 'Enter a valid email address';
    if (!password) next.password = 'Password is required';
    else if (password.length < 6) next.password = 'Password must be at least 6 characters';
    setErrors(next);
    return Object.keys(next).length === 0;
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setServerError('');
    if (!validate()) return;
    setLoading(true);
    const result = await login(email, password, remember);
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
      <div className="relative w-full max-w-[420px]">
        <div className="rounded-card border border-edge bg-night-surface p-8 shadow-2xl">
          <div className="mb-6 flex flex-col items-center text-center">
            <div className="mb-3 flex items-center gap-2">
              <Network className="h-8 w-8 text-accent" />
              <span className="text-xl font-bold text-ink">GraphGen Studio</span>
            </div>
            <h1 className="text-2xl font-semibold text-ink">Sign In</h1>
            <p className="mt-1 text-sm text-ink-soft">Welcome back &mdash; sign in to continue</p>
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
                label="Email"
                type="email"
                name="email"
                autoComplete="email"
                placeholder="you@example.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                error={errors.email}
              />

              <div>
                <div className="mb-2 flex items-center justify-between">
                  <label htmlFor="password" className="block text-sm font-medium text-ink-soft">
                    Password
                  </label>
                  <Link to="/forgot-password" className="text-sm text-accent hover:underline">
                    Forgot password?
                  </Link>
                </div>
                <Input
                  id="password"
                  type={showPassword ? 'text' : 'password'}
                  name="password"
                  autoComplete="current-password"
                  placeholder="••••••••"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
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

              <div className="flex items-center justify-between">
                <Checkbox
                  id="remember"
                  label="Remember me"
                  checked={remember}
                  onChange={(e) => setRemember(e.target.checked)}
                />
              </div>

              <Button type="submit" fullWidth loading={loading} disabled={loading}>
                {loading ? 'Signing in…' : 'Sign In'}
              </Button>
            </div>
          </form>

          <p className="mt-6 text-center text-sm text-ink-soft">
            Don&rsquo;t have an account?{' '}
            <Link to="/register" className="font-medium text-accent hover:underline">
              Sign up
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}

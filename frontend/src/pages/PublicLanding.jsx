import { Navigate, useNavigate } from 'react-router-dom';
import { useAuthStore, ROLE_REDIRECT } from '../store/authStore';
import { Network, Zap, BarChart3, FileText, LogIn, UserPlus } from 'lucide-react';
import ThemeToggle from '../components/ThemeToggle';

const FEATURES = [
  { icon: Network, title: 'Graph Generation', description: 'Create graphs with customizable parameters' },
  { icon: Zap, title: 'Multiple Algorithms', description: 'Run Dijkstra, Bellman-Ford, A*, MST, PageRank and more' },
  { icon: BarChart3, title: 'Performance Comparison', description: 'Compare algorithm execution times and results' },
  { icon: FileText, title: 'Import/Export', description: 'Import from JSON/CSV and export results' },
];

export default function PublicLanding() {
  const token = useAuthStore((s) => s.token);
  const user = useAuthStore((s) => s.user);
  const navigate = useNavigate();

  if (token && user) {
    return <Navigate to={ROLE_REDIRECT[user.role] || ROLE_REDIRECT.user} replace />;
  }

  return (
    <div className="min-h-screen bg-night">
      <header className="h-16 flex items-center justify-between px-8">
        <div className="flex items-center gap-2">
          <Network className="w-7 h-7 text-accent" />
          <span className="text-lg font-bold text-ink">GraphGen</span>
        </div>
        <div className="flex items-center gap-2">
          <ThemeToggle />
          <button onClick={() => navigate('/login')} className="btn-secondary flex items-center gap-2">
            <LogIn className="w-4 h-4" /> Login
          </button>
          <button onClick={() => navigate('/register')} className="btn-primary flex items-center gap-2">
            <UserPlus className="w-4 h-4" /> Register
          </button>
        </div>
      </header>

      <main className="space-y-12 px-8 py-16 max-w-5xl mx-auto">
        <div className="text-center space-y-4">
          <h1 className="text-4xl md:text-5xl font-bold text-ink">
            Graph Algorithm Visualization
          </h1>
          <p className="text-xl text-ink-soft max-w-2xl mx-auto">
            Generate, visualize, and analyze graphs with powerful algorithms.
            Perfect for learning, teaching, and research.
          </p>
          <div className="flex justify-center gap-4 pt-4">
            <button onClick={() => navigate('/register')} className="btn-primary flex items-center gap-2">
              <UserPlus className="w-5 h-5" /> Get Started
            </button>
            <button onClick={() => navigate('/login')} className="btn-secondary flex items-center gap-2">
              <LogIn className="w-5 h-5" /> Sign In
            </button>
          </div>
        </div>

        <div className="grid md:grid-cols-2 lg:grid-cols-4 gap-6">
          {FEATURES.map((f) => (
            <div key={f.title} className="card hover:shadow-lg transition-shadow">
              <f.icon className="w-12 h-12 text-accent mb-4" />
              <h3 className="text-lg font-semibold mb-2">{f.title}</h3>
              <p className="text-ink-soft text-sm">{f.description}</p>
            </div>
          ))}
        </div>
      </main>
    </div>
  );
}

import { useNavigate } from 'react-router-dom';
import { Construction } from 'lucide-react';
import Header from '../components/Header';

export default function Placeholder({ title, description }) {
  const navigate = useNavigate();
  return (
    <div className="min-h-screen bg-night text-ink">
      <Header />
      <main className="mx-auto flex max-w-2xl flex-col items-center px-4 py-24 text-center">
        <div className="mb-6 flex h-16 w-16 items-center justify-center rounded-card border border-edge bg-night-surface">
          <Construction className="h-8 w-8 text-accent" />
        </div>
        <h1 className="text-2xl font-semibold text-ink">{title}</h1>
        <p className="mt-2 text-ink-soft">
          {description || 'This section is part of an upcoming phase and is not available yet.'}
        </p>
        <button
          type="button"
          onClick={() => navigate('/')}
          className="mt-6 rounded-btn bg-accent px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-accent/90"
        >
          Back to home
        </button>
      </main>
    </div>
  );
}

import { Link } from 'react-router-dom';

export default function ForgotPassword() {
  return (
    <div className="mx-auto mt-16 max-w-md text-center">
      <h1 className="text-2xl font-bold text-ink">Reset your password</h1>
      <p className="mt-2 text-ink-soft">Password recovery is not available in this preview yet.</p>
      {/* TODO: build the forgot-password form */}
        <Link to="/login" className="mt-4 inline-block text-accent hover:underline">
        Back to sign in
      </Link>
    </div>
  );
}

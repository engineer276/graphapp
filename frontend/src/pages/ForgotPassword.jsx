import { Link } from 'react-router-dom';

export default function ForgotPassword() {
  return (
    <div className="mx-auto mt-16 max-w-md text-center">
      <h1 className="text-2xl font-bold text-gray-900">Reset your password</h1>
      <p className="mt-2 text-gray-600">Password recovery is not available in this preview yet.</p>
      {/* TODO: build the forgot-password form */}
      <Link to="/login" className="mt-4 inline-block text-primary-600 hover:underline">
        Back to sign in
      </Link>
    </div>
  );
}

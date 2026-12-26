import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, CheckCircle2 } from 'lucide-react';
import { FloatingLabelInput } from '../components/FloatingLabelInput';

export const ForgotPasswordPage: React.FC = () => {
  const [email, setEmail] = useState('');
  const [sent, setSent] = useState(false);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (email) setSent(true);
  };

  return (
    <div className="min-h-screen flex flex-col items-center justify-center bg-white dark:bg-[#0F172A] px-6 py-10">
      <div className="w-full max-w-[380px]">
        <Link
          to="/login"
          className="inline-flex items-center gap-2 text-[14px] text-[#64748B] hover:text-[#0F172A] dark:hover:text-white mb-8"
        >
          <ArrowLeft className="w-4 h-4" />
          Back to Sign In
        </Link>

        <h1 className="text-2xl font-bold mb-2">Reset Password</h1>
        <p className="text-[14px] text-[#94A3B8] mb-6">
          Enter your email address and we'll send you a link to reset your password.
        </p>

        {sent ? (
          <div className="p-5 rounded-2xl bg-[#58C322]/10 border border-[#58C322]/20 text-center">
            <CheckCircle2 className="w-10 h-10 text-[#58C322] mx-auto mb-2" />
            <p className="text-[14px] font-medium text-[#0F172A] dark:text-white">
              Reset link sent to {email}
            </p>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="space-y-4">
            <FloatingLabelInput label="Email" type="email" value={email} onChange={setEmail} required />
            <button
              type="submit"
              className="w-full py-3.5 rounded-xl bg-[#0095F6] hover:bg-[#0081D6] text-white font-semibold text-[15px] transition-colors cursor-pointer"
            >
              Send Reset Link
            </button>
          </form>
        )}
      </div>
    </div>
  );
};

import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { FloatingLabelInput } from '../components/FloatingLabelInput';

export const LoginPage: React.FC = () => {
  const { login, continueAsGuest } = useAuth();
  const { isDark } = useTheme();
  const navigate = useNavigate();

  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await login(identifier, password);
      navigate('/feed');
    } catch (err: any) {
      setError(err.message || 'Login failed');
    } finally {
      setLoading(false);
    }
  };

  const fillDemo = () => {
    setIdentifier('alex@parallaxa.app');
    setPassword('password123');
  };

  return (
    <div className="min-h-screen flex flex-col items-center justify-center bg-white dark:bg-[#0F172A] px-6 py-10">
      <div className="w-full max-w-[380px]">
        <div className="flex flex-col items-center mb-10">
          <img
            src="/assets/images/parallaxa-logo.svg"
            alt="Parallaxa Logo"
            className="w-16 h-16 mb-4"
          />
          <img
            src={isDark ? '/assets/images/text-logo-dark.svg' : '/assets/images/text-logo.svg'}
            alt="Parallaxa"
            className="h-7 object-contain"
          />
          <p className="text-[14px] text-[#94A3B8] mt-2">Welcome back! Sign in to continue</p>
        </div>

        {error && (
          <div className="mb-4 p-3 rounded-xl bg-[#FF3B30]/10 border border-[#FF3B30]/20 text-[#FF3B30] text-[13px] text-center">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <FloatingLabelInput
            label="Email or Username"
            value={identifier}
            onChange={setIdentifier}
            required
          />
          <FloatingLabelInput
            label="Password"
            type="password"
            value={password}
            onChange={setPassword}
            required
          />

          <div className="flex justify-end">
            <Link to="/forgot-password" className="text-[13px] font-medium text-[#0095F6] hover:underline">
              Forgot password?
            </Link>
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full py-3.5 rounded-xl bg-[#0095F6] hover:bg-[#0081D6] text-white font-semibold text-[15px] transition-colors disabled:opacity-60 cursor-pointer"
          >
            {loading ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <div className="mt-4 flex flex-col gap-2.5">
          <button
            type="button"
            onClick={fillDemo}
            className="w-full py-3 rounded-xl border border-[#E2E8F0] dark:border-[#334155] text-[14px] font-medium text-[#0F172A] dark:text-white hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B] transition-colors cursor-pointer"
          >
            Use Demo Account (alex@parallaxa.app)
          </button>

          <button
            type="button"
            onClick={() => {
              continueAsGuest();
              navigate('/feed');
            }}
            className="w-full py-2.5 text-[14px] font-medium text-[#64748B] dark:text-[#94A3B8] hover:text-[#0F172A] dark:hover:text-white transition-colors cursor-pointer"
          >
            Continue as Guest
          </button>
        </div>

        <p className="text-center text-[14px] text-[#64748B] dark:text-[#94A3B8] mt-8">
          Don't have an account?{' '}
          <Link to="/register" className="text-[#0095F6] font-semibold hover:underline">
            Sign Up
          </Link>
        </p>
      </div>
    </div>
  );
};

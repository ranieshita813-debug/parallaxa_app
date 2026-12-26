import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { FloatingLabelInput } from '../components/FloatingLabelInput';

export const RegisterPage: React.FC = () => {
  const { register } = useAuth();
  const { isDark } = useTheme();
  const navigate = useNavigate();

  const [displayName, setDisplayName] = useState('');
  const [username, setUsername] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await register({ displayName, username, email, password });
      navigate('/feed');
    } catch (err: any) {
      setError(err.message || 'Registration failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen flex flex-col items-center justify-center bg-white dark:bg-[#0F172A] px-6 py-10">
      <div className="w-full max-w-[380px]">
        <div className="flex flex-col items-center mb-8">
          <img src="/assets/images/parallaxa-logo.svg" alt="Parallaxa" className="w-14 h-14 mb-3" />
          <img
            src={isDark ? '/assets/images/text-logo-dark.svg' : '/assets/images/text-logo.svg'}
            alt="Parallaxa"
            className="h-6 object-contain"
          />
          <p className="text-[14px] text-[#94A3B8] mt-2">Create your account</p>
        </div>

        {error && (
          <div className="mb-4 p-3 rounded-xl bg-[#FF3B30]/10 border border-[#FF3B30]/20 text-[#FF3B30] text-[13px] text-center">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <FloatingLabelInput label="Full Name" value={displayName} onChange={setDisplayName} required />
          <FloatingLabelInput label="Username" value={username} onChange={setUsername} required />
          <FloatingLabelInput label="Email" type="email" value={email} onChange={setEmail} required />
          <FloatingLabelInput label="Password" type="password" value={password} onChange={setPassword} required />

          <button
            type="submit"
            disabled={loading}
            className="w-full py-3.5 rounded-xl bg-[#0095F6] hover:bg-[#0081D6] text-white font-semibold text-[15px] transition-colors disabled:opacity-60 cursor-pointer"
          >
            {loading ? 'Creating account...' : 'Create Account'}
          </button>
        </form>

        <p className="text-center text-[14px] text-[#64748B] dark:text-[#94A3B8] mt-8">
          Already have an account?{' '}
          <Link to="/login" className="text-[#0095F6] font-semibold hover:underline">
            Sign In
          </Link>
        </p>
      </div>
    </div>
  );
};

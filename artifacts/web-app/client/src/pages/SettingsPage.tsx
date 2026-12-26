import React from 'react';
import { useNavigate } from 'react-router-dom';
import { ArrowLeft, Moon, Sun, Shield, LogOut, BadgeCheck } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';

export const SettingsPage: React.FC = () => {
  const navigate = useNavigate();
  const { user, logout } = useAuth();
  const { isDark, toggleTheme } = useTheme();

  return (
    <div>
      <header className="sticky top-0 z-30 bg-white/95 dark:bg-[#0F172A]/95 backdrop-blur-md border-b border-[#E2E8F0] dark:border-[#334155] px-4 h-14 flex items-center gap-3">
        <button onClick={() => navigate(-1)} className="p-1.5 rounded-full hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B]">
          <ArrowLeft className="w-5 h-5" />
        </button>
        <h1 className="font-bold text-[17px]">Settings</h1>
      </header>

      <div className="p-4 space-y-2">
        <button
          onClick={toggleTheme}
          className="w-full flex items-center justify-between p-4 rounded-xl bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] cursor-pointer"
        >
          <div className="flex items-center gap-3">
            {isDark ? <Sun className="w-5 h-5 text-[#0095F6]" /> : <Moon className="w-5 h-5 text-[#0095F6]" />}
            <span className="font-medium text-[15px]">Dark Mode</span>
          </div>
          <span className="text-[13px] text-[#94A3B8]">{isDark ? 'On' : 'Off'}</span>
        </button>

        {user?.isAdmin && (
          <button
            onClick={() => navigate('/admin')}
            className="w-full flex items-center justify-between p-4 rounded-xl bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] cursor-pointer"
          >
            <div className="flex items-center gap-3">
              <Shield className="w-5 h-5 text-[#0095F6]" />
              <span className="font-medium text-[15px]">Admin Dashboard</span>
            </div>
          </button>
        )}

        <div className="p-4 rounded-xl bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] flex items-center gap-3">
          <BadgeCheck className="w-5 h-5 text-[#1D9BF0]" />
          <div>
            <div className="font-medium text-[15px]">Account Verification</div>
            <div className="text-[12px] text-[#94A3B8]">
              {user?.isVerified ? 'Your account is verified' : 'Standard account'}
            </div>
          </div>
        </div>

        <button
          onClick={() => {
            logout();
            navigate('/login');
          }}
          className="w-full flex items-center gap-3 p-4 rounded-xl bg-[#FF3B30]/10 text-[#FF3B30] font-semibold text-[15px] mt-4 cursor-pointer"
        >
          <LogOut className="w-5 h-5" />
          Sign Out
        </button>
      </div>
    </div>
  );
};

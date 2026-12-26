import React, { useState } from 'react';
import { Eye, EyeOff } from 'lucide-react';

interface FloatingLabelInputProps {
  label: string;
  type?: string;
  value: string;
  onChange: (val: string) => void;
  placeholder?: string;
  required?: boolean;
}

export const FloatingLabelInput: React.FC<FloatingLabelInputProps> = ({
  label,
  type = 'text',
  value,
  onChange,
  required,
}) => {
  const [focused, setFocused] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const isPassword = type === 'password';
  const active = focused || value.length > 0;

  return (
    <div className="relative w-full">
      <input
        type={isPassword && showPassword ? 'text' : type}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        onFocus={() => setFocused(true)}
        onBlur={() => setFocused(false)}
        required={required}
        className={`w-full px-4 pt-5 pb-2.5 text-[15px] rounded-xl border bg-[#F8FAFC] dark:bg-[#1E293B] text-[#0F172A] dark:text-white outline-none transition-all ${
          focused
            ? 'border-[#0095F6] ring-2 ring-[#0095F6]/15 bg-white dark:bg-[#0F172A]'
            : 'border-[#E2E8F0] dark:border-[#334155]'
        }`}
      />
      <label
        className={`absolute left-4 pointer-events-none transition-all duration-150 ${
          active
            ? 'top-1.5 text-[11px] font-medium text-[#0095F6]'
            : 'top-3.5 text-[14px] text-[#94A3B8] dark:text-[#64748B]'
        }`}
      >
        {label}
      </label>
      {isPassword && (
        <button
          type="button"
          onClick={() => setShowPassword(!showPassword)}
          className="absolute right-3.5 top-3.5 text-[#94A3B8] hover:text-[#0F172A] dark:hover:text-white"
        >
          {showPassword ? <EyeOff className="w-5 h-5" /> : <Eye className="w-5 h-5" />}
        </button>
      )}
    </div>
  );
};

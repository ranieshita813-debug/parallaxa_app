import React from 'react';
import { BadgeCheck } from 'lucide-react';

interface UserAvatarProps {
  src?: string;
  name?: string;
  size?: 'xs' | 'sm' | 'md' | 'lg' | 'xl';
  isOnline?: boolean;
  hasStory?: boolean;
  onClick?: () => void;
}

const sizeMap = {
  xs: 'w-7 h-7',
  sm: 'w-9 h-9',
  md: 'w-11 h-11',
  lg: 'w-16 h-16',
  xl: 'w-22 h-22',
};

export const UserAvatar: React.FC<UserAvatarProps> = ({
  src,
  name = 'User',
  size = 'md',
  isOnline = false,
  hasStory = false,
  onClick,
}) => {
  const img = (
    <div className={`relative inline-block shrink-0 ${onClick ? 'cursor-pointer' : ''}`} onClick={onClick}>
      <img
        src={src || `https://api.dicebear.com/9.x/avataaars/svg?seed=${encodeURIComponent(name)}`}
        alt={name}
        className={`${sizeMap[size]} rounded-full object-cover bg-slate-200 dark:bg-slate-700`}
      />
      {isOnline && (
        <span className="absolute bottom-0 right-0 w-3 h-3 rounded-full bg-[#58C322] ring-2 ring-white dark:ring-[#0F172A]" />
      )}
    </div>
  );

  if (hasStory) {
    return (
      <div
        onClick={onClick}
        className={`p-[2.5px] rounded-full bg-gradient-to-tr from-[#C13584] via-[#E91E8C] to-[#F77737] inline-block shrink-0 ${
          onClick ? 'cursor-pointer' : ''
        }`}
      >
        <div className="p-[2px] rounded-full bg-white dark:bg-[#0F172A]">{img}</div>
      </div>
    );
  }

  return img;
};

export const VerifiedBadge: React.FC<{ className?: string }> = ({ className = 'w-4 h-4' }) => (
  <BadgeCheck className={`${className} text-[#1D9BF0] fill-[#1D9BF0] stroke-white dark:stroke-[#0F172A] inline-block shrink-0`} />
);

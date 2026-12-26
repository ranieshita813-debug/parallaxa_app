import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Heart, MessageCircle, UserPlus, CheckCheck } from 'lucide-react';
import { Notification } from '../types';
import { apiFetch } from '../lib/api';
import { UserAvatar } from '../components/UserAvatar';

export const NotificationsPage: React.FC = () => {
  const navigate = useNavigate();
  const [notifications, setNotifications] = useState<Notification[]>([]);

  useEffect(() => {
    apiFetch<Notification[]>('/notifications').then(setNotifications);
  }, []);

  const markAllRead = async () => {
    await apiFetch('/notifications/read-all', { method: 'POST' });
    setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
  };

  const iconFor = (type: Notification['type']) => {
    if (type === 'like') return <Heart className="w-4 h-4 text-[#F91880] fill-[#F91880]" />;
    if (type === 'comment') return <MessageCircle className="w-4 h-4 text-[#0095F6]" />;
    return <UserPlus className="w-4 h-4 text-[#58C322]" />;
  };

  return (
    <div>
      <header className="sticky top-0 z-30 bg-white/95 dark:bg-[#0F172A]/95 backdrop-blur-md border-b border-[#E2E8F0] dark:border-[#334155] px-4 h-14 flex items-center justify-between">
        <h1 className="font-bold text-[18px]">Activity</h1>
        <button
          onClick={markAllRead}
          className="inline-flex items-center gap-1 text-[13px] font-medium text-[#0095F6] cursor-pointer"
        >
          <CheckCheck className="w-4 h-4" />
          Mark all read
        </button>
      </header>

      <div className="divide-y divide-[#E2E8F0] dark:divide-[#334155]">
        {notifications.map((n) => (
          <div
            key={n.id}
            onClick={() => navigate(n.postId ? `/post/${n.postId}` : `/user/${n.actor.id}`)}
            className={`px-4 py-3.5 flex items-center gap-3 cursor-pointer ${
              !n.read ? 'bg-[#F0F9FF] dark:bg-[#1E293B]/60' : ''
            }`}
          >
            <UserAvatar src={n.actor.avatarUrl} name={n.actor.displayName} size="md" />
            <div className="flex-1 text-[14px]">
              <span className="font-semibold">{n.actor.displayName}</span>{' '}
              <span className="text-[#64748B] dark:text-[#94A3B8]">{n.message}</span>
            </div>
            {iconFor(n.type)}
          </div>
        ))}
      </div>
    </div>
  );
};

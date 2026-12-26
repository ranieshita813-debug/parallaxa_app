import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ArrowLeft, Users, FileText, BadgeCheck } from 'lucide-react';
import { User } from '../types';
import { apiFetch } from '../lib/api';
import { UserAvatar, VerifiedBadge } from '../components/UserAvatar';

export const AdminPage: React.FC = () => {
  const navigate = useNavigate();
  const [stats, setStats] = useState<any>(null);
  const [users, setUsers] = useState<User[]>([]);

  useEffect(() => {
    apiFetch('/admin/stats').then(setStats);
    apiFetch<User[]>('/admin/users').then(setUsers);
  }, []);

  const toggleVerify = async (userId: string) => {
    const updated = await apiFetch<User>(`/admin/users/${userId}/verify`, { method: 'POST' });
    setUsers((prev) => prev.map((u) => (u.id === userId ? updated : u)));
  };

  return (
    <div>
      <header className="sticky top-0 z-30 bg-white/95 dark:bg-[#0F172A]/95 backdrop-blur-md border-b border-[#E2E8F0] dark:border-[#334155] px-4 h-14 flex items-center gap-3">
        <button onClick={() => navigate(-1)} className="p-1.5 rounded-full hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B]">
          <ArrowLeft className="w-5 h-5" />
        </button>
        <h1 className="font-bold text-[17px]">Admin Dashboard</h1>
      </header>

      {stats && (
        <div className="grid grid-cols-3 gap-3 p-4">
          <div className="p-3.5 rounded-2xl bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155]">
            <Users className="w-5 h-5 text-[#0095F6] mb-1.5" />
            <div className="text-[20px] font-bold">{stats.totalUsers}</div>
            <div className="text-[12px] text-[#94A3B8]">Users</div>
          </div>
          <div className="p-3.5 rounded-2xl bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155]">
            <FileText className="w-5 h-5 text-[#E91E8C] mb-1.5" />
            <div className="text-[20px] font-bold">{stats.totalPosts}</div>
            <div className="text-[12px] text-[#94A3B8]">Posts</div>
          </div>
          <div className="p-3.5 rounded-2xl bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155]">
            <BadgeCheck className="w-5 h-5 text-[#1D9BF0] mb-1.5" />
            <div className="text-[20px] font-bold">{stats.verifiedUsers}</div>
            <div className="text-[12px] text-[#94A3B8]">Verified</div>
          </div>
        </div>
      )}

      <div className="px-4 py-2 text-[12px] font-semibold uppercase tracking-wider text-[#94A3B8]">
        Manage Users
      </div>
      <div className="divide-y divide-[#E2E8F0] dark:divide-[#334155]">
        {users.map((u) => (
          <div key={u.id} className="px-4 py-3 flex items-center justify-between">
            <div className="flex items-center gap-3">
              <UserAvatar src={u.avatarUrl} name={u.displayName} size="md" />
              <div>
                <div className="flex items-center gap-1 font-semibold text-[14px]">
                  {u.displayName}
                  {u.isVerified && <VerifiedBadge className="w-4 h-4" />}
                </div>
                <div className="text-[12px] text-[#94A3B8]">@{u.username}</div>
              </div>
            </div>
            <button
              onClick={() => toggleVerify(u.id)}
              className={`px-3 py-1.5 rounded-lg text-[12px] font-semibold cursor-pointer ${
                u.isVerified
                  ? 'bg-[#1D9BF0]/10 text-[#1D9BF0]'
                  : 'bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155]'
              }`}
            >
              {u.isVerified ? 'Verified' : 'Verify'}
            </button>
          </div>
        ))}
      </div>
    </div>
  );
};

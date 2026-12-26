import React, { useEffect, useState, useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  ArrowLeft,
  Users,
  FileText,
  BadgeCheck,
  ShieldAlert,
  Activity,
  Sliders,
  History,
  Flag,
  Search,
  Trash2,
  CheckCircle2,
  XCircle,
  Ban,
  Shield,
  Server,
  Megaphone,
  RefreshCw,
  MessageSquare,
  Sparkles,
} from 'lucide-react';
import { User, Post } from '../types';
import { apiFetch } from '../lib/api';
import { UserAvatar, VerifiedBadge } from '../components/UserAvatar';

type TabKey = 'overview' | 'users' | 'moderation' | 'flags' | 'settings' | 'audit';

interface AdminUser extends User {
  status?: 'active' | 'suspended' | 'banned';
  role?: 'user' | 'moderator' | 'admin';
}

interface AdminStats {
  totalUsers: number;
  totalPosts: number;
  totalComments: number;
  totalMessages: number;
  totalStories: number;
  activeUsers: number;
  verifiedUsers: number;
  bannedUsers: number;
  pendingReports: number;
  totalReports: number;
  uptimeSeconds: number;
  memoryUsageMb: number;
}

interface ServiceHealth {
  name: string;
  status: 'operational' | 'standby' | 'disabled' | 'degraded';
  latencyMs: number;
  region: string;
}

interface HealthResponse {
  status: 'healthy' | 'maintenance';
  uptimeSeconds: number;
  memoryUsageMb: number;
  services: ServiceHealth[];
}

interface ModerationReport {
  id: string;
  targetType: 'post' | 'user' | 'comment';
  targetId: string;
  reporterId: string;
  reporter?: User | null;
  reason: string;
  severity: 'low' | 'medium' | 'high' | 'critical';
  status: 'pending' | 'resolved' | 'dismissed';
  resolutionNote?: string;
  createdAt: string;
}

interface FeatureFlag {
  key: string;
  label: string;
  description: string;
  enabled: boolean;
  category: string;
}

interface SystemSettings {
  maintenanceMode: boolean;
  registrationOpen: boolean;
  maxPostLength: number;
  rateLimitPerMin: number;
  globalAnnouncement: string;
  announcementActive: boolean;
}

interface AuditLog {
  id: string;
  actorId: string;
  actor?: User | null;
  action: string;
  target: string;
  details: string;
  createdAt: string;
}

const TABS: { key: TabKey; label: string; icon: React.ReactNode }[] = [
  { key: 'overview', label: 'Overview', icon: <Activity className="w-4 h-4" /> },
  { key: 'users', label: 'Users', icon: <Users className="w-4 h-4" /> },
  { key: 'moderation', label: 'Moderation', icon: <ShieldAlert className="w-4 h-4" /> },
  { key: 'flags', label: 'Feature Flags', icon: <Flag className="w-4 h-4" /> },
  { key: 'settings', label: 'Settings', icon: <Sliders className="w-4 h-4" /> },
  { key: 'audit', label: 'Audit Logs', icon: <History className="w-4 h-4" /> },
];

export const AdminPage: React.FC = () => {
  const navigate = useNavigate();
  const [activeTab, setActiveTab] = useState<TabKey>('overview');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [toast, setToast] = useState<string | null>(null);

  const [stats, setStats] = useState<AdminStats | null>(null);
  const [health, setHealth] = useState<HealthResponse | null>(null);
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [posts, setPosts] = useState<Post[]>([]);
  const [reports, setReports] = useState<ModerationReport[]>([]);
  const [flags, setFlags] = useState<FeatureFlag[]>([]);
  const [settings, setSettings] = useState<SystemSettings | null>(null);
  const [auditLogs, setAuditLogs] = useState<AuditLog[]>([]);

  const [userSearch, setUserSearch] = useState('');
  const [userFilter, setUserFilter] = useState<'all' | 'verified' | 'banned' | 'admins'>('all');
  const [postSearch, setPostSearch] = useState('');
  const [savingSettings, setSavingSettings] = useState(false);

  const showToast = (msg: string) => {
    setToast(msg);
    setTimeout(() => setToast(null), 3000);
  };

  const loadAllData = async () => {
    setLoading(true);
    setError(null);
    try {
      const [s, h, u, p, r, f, st, a] = await Promise.all([
        apiFetch<AdminStats>('/admin/stats'),
        apiFetch<HealthResponse>('/admin/health'),
        apiFetch<AdminUser[]>('/admin/users'),
        apiFetch<Post[]>('/admin/posts'),
        apiFetch<ModerationReport[]>('/admin/reports'),
        apiFetch<FeatureFlag[]>('/admin/flags'),
        apiFetch<SystemSettings>('/admin/settings'),
        apiFetch<AuditLog[]>('/admin/audit-logs'),
      ]);
      setStats(s);
      setHealth(h);
      setUsers(u);
      setPosts(p);
      setReports(r);
      setFlags(f);
      setSettings(st);
      setAuditLogs(a);
    } catch (err: any) {
      setError(err?.message || 'Failed to load control panel data. Make sure you are signed in.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAllData();
  }, []);

  const toggleVerify = async (userId: string) => {
    const updated = await apiFetch<AdminUser>(`/admin/users/${userId}/verify`, { method: 'POST' });
    setUsers((prev) => prev.map((u) => (u.id === userId ? updated : u)));
    showToast(`Updated verification for @${updated.username}`);
  };

  const toggleBan = async (user: AdminUser) => {
    const nextStatus = user.status === 'banned' ? 'active' : 'banned';
    const updated = await apiFetch<AdminUser>(`/admin/users/${user.id}/ban`, {
      method: 'POST',
      body: JSON.stringify({ status: nextStatus }),
    });
    setUsers((prev) => prev.map((u) => (u.id === user.id ? updated : u)));
    showToast(`@${updated.username} is now ${nextStatus}`);
  };

  const changeRole = async (userId: string, role: 'user' | 'moderator' | 'admin') => {
    const updated = await apiFetch<AdminUser>(`/admin/users/${userId}/role`, {
      method: 'POST',
      body: JSON.stringify({ role }),
    });
    setUsers((prev) => prev.map((u) => (u.id === userId ? updated : u)));
    showToast(`Changed @${updated.username} role to ${role}`);
  };

  const deletePost = async (postId: string) => {
    await apiFetch(`/admin/posts/${postId}`, { method: 'DELETE' });
    setPosts((prev) => prev.filter((p) => p.id !== postId));
    showToast('Post removed');
  };

  const resolveReport = async (reportId: string, status: 'resolved' | 'dismissed') => {
    const updated = await apiFetch<ModerationReport>(`/admin/reports/${reportId}/resolve`, {
      method: 'POST',
      body: JSON.stringify({
        status,
        resolutionNote: status === 'resolved' ? 'Action taken by admin' : 'Dismissed after review',
      }),
    });
    setReports((prev) => prev.map((r) => (r.id === reportId ? updated : r)));
    showToast(`Report ${status}`);
  };

  const toggleFlag = async (key: string) => {
    const updated = await apiFetch<FeatureFlag>(`/admin/flags/${key}`, { method: 'POST' });
    setFlags((prev) => prev.map((f) => (f.key === key ? updated : f)));
    showToast(`${updated.label} ${updated.enabled ? 'enabled' : 'disabled'}`);
  };

  const saveSettings = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!settings) return;
    setSavingSettings(true);
    try {
      const updated = await apiFetch<SystemSettings>('/admin/settings', {
        method: 'PUT',
        body: JSON.stringify(settings),
      });
      setSettings(updated);
      showToast('Platform settings saved');
    } finally {
      setSavingSettings(false);
    }
  };

  const filteredUsers = useMemo(() => {
    return users.filter((u) => {
      const matchesSearch =
        u.username.toLowerCase().includes(userSearch.toLowerCase()) ||
        u.displayName.toLowerCase().includes(userSearch.toLowerCase()) ||
        u.email.toLowerCase().includes(userSearch.toLowerCase());
      if (!matchesSearch) return false;
      if (userFilter === 'verified') return u.isVerified;
      if (userFilter === 'banned') return u.status === 'banned' || u.status === 'suspended';
      if (userFilter === 'admins') return u.role === 'admin' || u.role === 'moderator' || u.isAdmin;
      return true;
    });
  }, [users, userSearch, userFilter]);

  const filteredPosts = useMemo(() => {
    return posts.filter(
      (p) =>
        p.content.toLowerCase().includes(postSearch.toLowerCase()) ||
        p.author?.username.toLowerCase().includes(postSearch.toLowerCase())
    );
  }, [posts, postSearch]);

  const pendingReportsCount = reports.filter((r) => r.status === 'pending').length;

  return (
    <div className="min-h-screen pb-20">
      {/* Header */}
      <header className="sticky top-0 z-30 bg-white/95 dark:bg-[#0F172A]/95 backdrop-blur-md border-b border-[#E2E8F0] dark:border-[#334155] px-4 h-14 flex items-center justify-between">
        <div className="flex items-center gap-3">
          <button
            onClick={() => navigate(-1)}
            className="p-1.5 rounded-full hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B] cursor-pointer"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <div>
            <h1 className="font-bold text-[17px] leading-tight flex items-center gap-2">
              Control System
              <span className="text-[11px] font-semibold px-2 py-0.5 rounded-full bg-[#0095F6]/10 text-[#0095F6]">
                Admin
              </span>
            </h1>
            <p className="text-[11px] text-[#94A3B8]">Parallaxa Platform Operations</p>
          </div>
        </div>
        <button
          onClick={loadAllData}
          className="p-2 rounded-lg hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B] text-[#64748B] dark:text-[#94A3B8] cursor-pointer"
          title="Refresh data"
        >
          <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
        </button>
      </header>

      {/* Toast */}
      {toast && (
        <div className="fixed bottom-20 right-4 z-50 bg-[#0F172A] dark:bg-white text-white dark:text-[#0F172A] px-4 py-2.5 rounded-xl shadow-lg text-[13px] font-semibold">
          {toast}
        </div>
      )}

      {/* Navigation Tabs */}
      <div className="border-b border-[#E2E8F0] dark:border-[#334155] bg-white dark:bg-[#0F172A] px-4 overflow-x-auto">
        <div className="flex items-center gap-1 min-w-max">
          {TABS.map((tab) => {
            const isActive = activeTab === tab.key;
            return (
              <button
                key={tab.key}
                onClick={() => setActiveTab(tab.key)}
                className={`flex items-center gap-2 px-3.5 py-3 text-[13px] font-semibold border-b-2 transition-colors cursor-pointer ${
                  isActive
                    ? 'border-[#0095F6] text-[#0095F6]'
                    : 'border-transparent text-[#64748B] dark:text-[#94A3B8] hover:text-[#0F172A] dark:hover:text-white'
                }`}
              >
                {tab.icon}
                {tab.label}
                {tab.key === 'moderation' && pendingReportsCount > 0 && (
                  <span className="px-1.5 py-0.5 text-[10px] rounded-full bg-rose-500 text-white">
                    {pendingReportsCount}
                  </span>
                )}
              </button>
            );
          })}
        </div>
      </div>

      {/* Error State */}
      {error && (
        <div className="m-4 p-4 rounded-2xl bg-rose-500/10 border border-rose-500/20 text-rose-500 text-[13px]">
          {error}
        </div>
      )}

      {/* OVERVIEW TAB */}
      {activeTab === 'overview' && stats && (
        <div className="p-4 space-y-6">
          <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
            <StatCard icon={<Users className="w-5 h-5 text-[#0095F6]" />} label="Total Users" value={stats.totalUsers} sub={`${stats.activeUsers} online`} />
            <StatCard icon={<FileText className="w-5 h-5 text-[#E91E8C]" />} label="Total Posts" value={stats.totalPosts} sub={`${stats.totalComments} comments`} />
            <StatCard icon={<ShieldAlert className="w-5 h-5 text-rose-500" />} label="Pending Reports" value={stats.pendingReports} sub={`${stats.totalReports} total`} />
            <StatCard icon={<BadgeCheck className="w-5 h-5 text-[#1D9BF0]" />} label="Verified Users" value={stats.verifiedUsers} sub={`${stats.bannedUsers} banned`} />
            <StatCard icon={<MessageSquare className="w-5 h-5 text-emerald-500" />} label="Messages" value={stats.totalMessages} sub={`${stats.totalStories} active stories`} />
            <StatCard icon={<Server className="w-5 h-5 text-amber-500" />} label="Memory" value={`${stats.memoryUsageMb} MB`} sub={`Uptime ${stats.uptimeSeconds}s`} />
          </div>

          {/* System Health */}
          {health && (
            <div className="rounded-2xl border border-[#E2E8F0] dark:border-[#334155] bg-[#F8FAFC] dark:bg-[#1E293B] p-4">
              <div className="flex items-center justify-between mb-3">
                <h2 className="font-bold text-[15px] flex items-center gap-2">
                  <Activity className="w-4 h-4 text-emerald-500" />
                  System Health & Services
                </h2>
                <span
                  className={`text-[11px] font-semibold px-2.5 py-1 rounded-full ${
                    health.status === 'healthy'
                      ? 'bg-emerald-500/10 text-emerald-500'
                      : 'bg-amber-500/10 text-amber-500'
                  }`}
                >
                  {health.status === 'healthy' ? 'All Systems Operational' : 'Maintenance Mode'}
                </span>
              </div>
              <div className="divide-y divide-[#E2E8F0] dark:divide-[#334155]">
                {health.services.map((svc) => (
                  <div key={svc.name} className="py-2.5 flex items-center justify-between text-[13px]">
                    <div>
                      <div className="font-semibold">{svc.name}</div>
                      <div className="text-[11px] text-[#94A3B8]">{svc.region}</div>
                    </div>
                    <div className="flex items-center gap-3">
                      <span className="text-[12px] text-[#94A3B8]">{svc.latencyMs} ms</span>
                      <span
                        className={`px-2 py-0.5 rounded-full text-[11px] font-semibold ${
                          svc.status === 'operational'
                            ? 'bg-emerald-500/10 text-emerald-500'
                            : svc.status === 'standby'
                            ? 'bg-amber-500/10 text-amber-500'
                            : 'bg-slate-500/10 text-slate-400'
                        }`}
                      >
                        {svc.status}
                      </span>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      )}

      {/* USERS TAB */}
      {activeTab === 'users' && (
        <div className="p-4 space-y-4">
          <div className="flex flex-col sm:flex-row gap-2">
            <div className="relative flex-1">
              <Search className="w-4 h-4 text-[#94A3B8] absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                placeholder="Search users by name, @username, or email..."
                value={userSearch}
                onChange={(e) => setUserSearch(e.target.value)}
                className="w-full pl-9 pr-3 py-2 rounded-xl bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] text-[13px] outline-none focus:border-[#0095F6]"
              />
            </div>
            <div className="flex gap-1.5">
              {(['all', 'verified', 'admins', 'banned'] as const).map((f) => (
                <button
                  key={f}
                  onClick={() => setUserFilter(f)}
                  className={`px-3 py-1.5 rounded-xl text-[12px] font-semibold capitalize cursor-pointer ${
                    userFilter === f
                      ? 'bg-[#0095F6] text-white'
                      : 'bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155]'
                  }`}
                >
                  {f}
                </button>
              ))}
            </div>
          </div>

          <div className="rounded-2xl border border-[#E2E8F0] dark:border-[#334155] divide-y divide-[#E2E8F0] dark:divide-[#334155] overflow-hidden">
            {filteredUsers.map((u) => (
              <div key={u.id} className="p-3.5 flex flex-col sm:flex-row sm:items-center justify-between gap-3 bg-white dark:bg-[#0F172A]">
                <div className="flex items-center gap-3">
                  <UserAvatar src={u.avatarUrl} name={u.displayName} size="md" />
                  <div>
                    <div className="flex items-center gap-1.5 font-semibold text-[14px]">
                      {u.displayName}
                      {u.isVerified && <VerifiedBadge className="w-4 h-4" />}
                      {u.status === 'banned' && (
                        <span className="text-[10px] px-1.5 py-0.5 rounded bg-rose-500/10 text-rose-500 font-bold">
                          BANNED
                        </span>
                      )}
                    </div>
                    <div className="text-[12px] text-[#94A3B8]">
                      @{u.username} · {u.email}
                    </div>
                  </div>
                </div>

                <div className="flex items-center gap-2 flex-wrap">
                  <select
                    value={u.role || (u.isAdmin ? 'admin' : 'user')}
                    onChange={(e) => changeRole(u.id, e.target.value as any)}
                    className="px-2.5 py-1.5 rounded-lg text-[12px] font-semibold bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] cursor-pointer"
                  >
                    <option value="user">User</option>
                    <option value="moderator">Moderator</option>
                    <option value="admin">Admin</option>
                  </select>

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

                  <button
                    onClick={() => toggleBan(u)}
                    className={`px-3 py-1.5 rounded-lg text-[12px] font-semibold flex items-center gap-1 cursor-pointer ${
                      u.status === 'banned'
                        ? 'bg-emerald-500/10 text-emerald-500'
                        : 'bg-rose-500/10 text-rose-500'
                    }`}
                  >
                    <Ban className="w-3.5 h-3.5" />
                    {u.status === 'banned' ? 'Unban' : 'Ban'}
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* MODERATION TAB */}
      {activeTab === 'moderation' && (
        <div className="p-4 space-y-6">
          {/* Reports Queue */}
          <div>
            <h2 className="font-bold text-[15px] mb-3 flex items-center gap-2">
              <ShieldAlert className="w-4 h-4 text-rose-500" />
              Moderation Queue ({reports.length})
            </h2>
            <div className="space-y-2.5">
              {reports.map((rep) => (
                <div
                  key={rep.id}
                  className="p-3.5 rounded-2xl border border-[#E2E8F0] dark:border-[#334155] bg-[#F8FAFC] dark:bg-[#1E293B] flex flex-col sm:flex-row sm:items-center justify-between gap-3"
                >
                  <div className="space-y-1">
                    <div className="flex items-center gap-2">
                      <span
                        className={`text-[10px] font-bold uppercase px-2 py-0.5 rounded-full ${
                          rep.severity === 'high' || rep.severity === 'critical'
                            ? 'bg-rose-500/15 text-rose-500'
                            : rep.severity === 'medium'
                            ? 'bg-amber-500/15 text-amber-500'
                            : 'bg-slate-500/15 text-slate-400'
                        }`}
                      >
                        {rep.severity}
                      </span>
                      <span className="text-[12px] font-semibold uppercase text-[#64748B] dark:text-[#94A3B8]">
                        {rep.targetType} · {rep.targetId}
                      </span>
                      <span
                        className={`text-[11px] font-semibold px-2 py-0.5 rounded-full ${
                          rep.status === 'pending'
                            ? 'bg-amber-500/10 text-amber-500'
                            : rep.status === 'resolved'
                            ? 'bg-emerald-500/10 text-emerald-500'
                            : 'bg-slate-500/10 text-slate-400'
                        }`}
                      >
                        {rep.status}
                      </span>
                    </div>
                    <div className="text-[13px] font-medium">{rep.reason}</div>
                    <div className="text-[11px] text-[#94A3B8]">
                      Reported by @{rep.reporter?.username || rep.reporterId}
                    </div>
                  </div>

                  {rep.status === 'pending' && (
                    <div className="flex items-center gap-2">
                      <button
                        onClick={() => resolveReport(rep.id, 'resolved')}
                        className="px-3 py-1.5 rounded-lg bg-emerald-500 text-white text-[12px] font-semibold flex items-center gap-1 cursor-pointer"
                      >
                        <CheckCircle2 className="w-3.5 h-3.5" />
                        Resolve
                      </button>
                      <button
                        onClick={() => resolveReport(rep.id, 'dismissed')}
                        className="px-3 py-1.5 rounded-lg bg-white dark:bg-[#0F172A] border border-[#E2E8F0] dark:border-[#334155] text-[12px] font-semibold flex items-center gap-1 cursor-pointer"
                      >
                        <XCircle className="w-3.5 h-3.5" />
                        Dismiss
                      </button>
                    </div>
                  )}
                </div>
              ))}
            </div>
          </div>

          {/* Content Posts */}
          <div>
            <div className="flex items-center justify-between mb-3 gap-2">
              <h2 className="font-bold text-[15px]">Platform Posts ({posts.length})</h2>
              <div className="relative w-64">
                <Search className="w-3.5 h-3.5 text-[#94A3B8] absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  placeholder="Filter posts..."
                  value={postSearch}
                  onChange={(e) => setPostSearch(e.target.value)}
                  className="w-full pl-8 pr-3 py-1.5 rounded-xl bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] text-[12px] outline-none"
                />
              </div>
            </div>
            <div className="rounded-2xl border border-[#E2E8F0] dark:border-[#334155] divide-y divide-[#E2E8F0] dark:divide-[#334155]">
              {filteredPosts.map((p) => (
                <div key={p.id} className="p-3.5 flex items-start justify-between gap-3">
                  <div className="space-y-1">
                    <div className="text-[13px] font-semibold">
                      @{p.author?.username || p.authorId}
                    </div>
                    <p className="text-[13px] text-[#475569] dark:text-[#CBD5E1] line-clamp-2">
                      {p.content}
                    </p>
                    <div className="text-[11px] text-[#94A3B8]">
                      {p.likesCount} likes · {p.commentsCount} comments
                    </div>
                  </div>
                  <button
                    onClick={() => deletePost(p.id)}
                    className="p-2 rounded-lg text-rose-500 hover:bg-rose-500/10 cursor-pointer"
                    title="Delete post"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* FEATURE FLAGS TAB */}
      {activeTab === 'flags' && (
        <div className="p-4 space-y-3">
          <div className="flex items-center gap-2 mb-2">
            <Sparkles className="w-4 h-4 text-[#0095F6]" />
            <h2 className="font-bold text-[15px]">Platform Feature Flags</h2>
          </div>
          <div className="rounded-2xl border border-[#E2E8F0] dark:border-[#334155] divide-y divide-[#E2E8F0] dark:divide-[#334155]">
            {flags.map((flag) => (
              <div key={flag.key} className="p-4 flex items-center justify-between gap-4">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-semibold text-[14px]">{flag.label}</span>
                    <span className="text-[10px] font-semibold px-2 py-0.5 rounded-full bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] text-[#64748B] dark:text-[#94A3B8]">
                      {flag.category}
                    </span>
                  </div>
                  <p className="text-[12px] text-[#94A3B8] mt-0.5">{flag.description}</p>
                </div>
                <button
                  onClick={() => toggleFlag(flag.key)}
                  className={`w-11 h-6 rounded-full transition-colors p-0.5 cursor-pointer shrink-0 ${
                    flag.enabled ? 'bg-[#0095F6]' : 'bg-[#CBD5E1] dark:bg-[#334155]'
                  }`}
                >
                  <div
                    className={`w-5 h-5 rounded-full bg-white transition-transform ${
                      flag.enabled ? 'translate-x-5' : 'translate-x-0'
                    }`}
                  />
                </button>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* SETTINGS TAB */}
      {activeTab === 'settings' && settings && (
        <form onSubmit={saveSettings} className="p-4 space-y-5 max-w-2xl">
          <div className="rounded-2xl border border-[#E2E8F0] dark:border-[#334155] p-4 space-y-4">
            <h2 className="font-bold text-[15px] flex items-center gap-2">
              <Shield className="w-4 h-4 text-[#0095F6]" />
              Access & Limits
            </h2>

            <label className="flex items-center justify-between cursor-pointer">
              <div>
                <div className="font-semibold text-[14px]">Maintenance Mode</div>
                <div className="text-[12px] text-[#94A3B8]">Temporarily restrict platform access for non-admins</div>
              </div>
              <input
                type="checkbox"
                checked={settings.maintenanceMode}
                onChange={(e) => setSettings({ ...settings, maintenanceMode: e.target.checked })}
                className="w-4 h-4 accent-[#0095F6]"
              />
            </label>

            <label className="flex items-center justify-between cursor-pointer">
              <div>
                <div className="font-semibold text-[14px]">Open Registration</div>
                <div className="text-[12px] text-[#94A3B8]">Allow new users to create accounts</div>
              </div>
              <input
                type="checkbox"
                checked={settings.registrationOpen}
                onChange={(e) => setSettings({ ...settings, registrationOpen: e.target.checked })}
                className="w-4 h-4 accent-[#0095F6]"
              />
            </label>

            <div className="grid grid-cols-2 gap-3 pt-2">
              <div>
                <label className="block text-[12px] font-semibold text-[#64748B] dark:text-[#94A3B8] mb-1">
                  Max Post Length (chars)
                </label>
                <input
                  type="number"
                  value={settings.maxPostLength}
                  onChange={(e) => setSettings({ ...settings, maxPostLength: Number(e.target.value) })}
                  className="w-full px-3 py-2 rounded-xl bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] text-[13px]"
                />
              </div>
              <div>
                <label className="block text-[12px] font-semibold text-[#64748B] dark:text-[#94A3B8] mb-1">
                  API Rate Limit (req/min)
                </label>
                <input
                  type="number"
                  value={settings.rateLimitPerMin}
                  onChange={(e) => setSettings({ ...settings, rateLimitPerMin: Number(e.target.value) })}
                  className="w-full px-3 py-2 rounded-xl bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] text-[13px]"
                />
              </div>
            </div>
          </div>

          <div className="rounded-2xl border border-[#E2E8F0] dark:border-[#334155] p-4 space-y-3">
            <h2 className="font-bold text-[15px] flex items-center gap-2">
              <Megaphone className="w-4 h-4 text-amber-500" />
              Global Announcement
            </h2>
            <label className="flex items-center gap-2 text-[13px] font-semibold cursor-pointer">
              <input
                type="checkbox"
                checked={settings.announcementActive}
                onChange={(e) => setSettings({ ...settings, announcementActive: e.target.checked })}
                className="w-4 h-4 accent-[#0095F6]"
              />
              Show announcement banner to all users
            </label>
            <textarea
              rows={2}
              value={settings.globalAnnouncement}
              onChange={(e) => setSettings({ ...settings, globalAnnouncement: e.target.value })}
              className="w-full px-3 py-2 rounded-xl bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] text-[13px]"
            />
          </div>

          <button
            type="submit"
            disabled={savingSettings}
            className="px-5 py-2.5 rounded-xl bg-[#0095F6] text-white font-semibold text-[14px] hover:bg-[#0081D6] disabled:opacity-50 cursor-pointer"
          >
            {savingSettings ? 'Saving...' : 'Save Configuration'}
          </button>
        </form>
      )}

      {/* AUDIT LOGS TAB */}
      {activeTab === 'audit' && (
        <div className="p-4">
          <div className="rounded-2xl border border-[#E2E8F0] dark:border-[#334155] divide-y divide-[#E2E8F0] dark:divide-[#334155]">
            {auditLogs.map((log) => (
              <div key={log.id} className="p-3.5 flex items-start justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="text-[11px] font-bold px-2 py-0.5 rounded bg-[#0095F6]/10 text-[#0095F6]">
                      {log.action}
                    </span>
                    <span className="text-[13px] font-semibold">{log.target}</span>
                  </div>
                  <div className="text-[12px] text-[#64748B] dark:text-[#94A3B8] mt-1">
                    {log.details} · by @{log.actor?.username || log.actorId}
                  </div>
                </div>
                <div className="text-[11px] text-[#94A3B8] whitespace-nowrap">
                  {new Date(log.createdAt).toLocaleString()}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};

const StatCard: React.FC<{
  icon: React.ReactNode;
  label: string;
  value: string | number;
  sub?: string;
}> = ({ icon, label, value, sub }) => (
  <div className="p-3.5 rounded-2xl bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155]">
    <div className="mb-1.5">{icon}</div>
    <div className="text-[20px] font-bold">{value}</div>
    <div className="text-[12px] font-medium text-[#64748B] dark:text-[#94A3B8]">{label}</div>
    {sub && <div className="text-[11px] text-[#94A3B8] mt-0.5">{sub}</div>}
  </div>
);

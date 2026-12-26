import React from 'react';
import { Outlet, useLocation, useNavigate } from 'react-router-dom';
import { Home, Search, PlusSquare, MessageCircle, User, Bell, Moon, Sun, Shield } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { UserAvatar } from './UserAvatar';

export const MainLayout: React.FC = () => {
  const location = useLocation();
  const navigate = useNavigate();
  const { user, isGuest } = useAuth();
  const { isDark, toggleTheme } = useTheme();

  const navItems = [
    { path: '/feed', icon: Home, label: 'Home' },
    { path: '/explore', icon: Search, label: 'Explore' },
    { path: '/create-post', icon: PlusSquare, label: 'Create', restricted: true },
    { path: '/messages', icon: MessageCircle, label: 'Messages', restricted: true },
    { path: '/notifications', icon: Bell, label: 'Activity', restricted: true, desktopOnly: true },
    { path: '/profile', icon: User, label: 'Profile', restricted: true },
  ];

  const handleNav = (item: typeof navItems[0]) => {
    if (item.restricted && isGuest) {
      navigate('/login');
      return;
    }
    navigate(item.path);
  };

  return (
    <div className="min-h-screen bg-white dark:bg-[#0F172A] text-[#0F172A] dark:text-white flex justify-center">
      {/* Desktop Left Sidebar */}
      <aside className="hidden md:flex flex-col w-64 border-r border-[#E2E8F0] dark:border-[#334155] px-4 py-6 sticky top-0 h-screen shrink-0">
        <div
          onClick={() => navigate('/feed')}
          className="flex items-center gap-2.5 px-3 mb-8 cursor-pointer"
        >
          <img
            src={isDark ? '/assets/images/text-logo-dark.svg' : '/assets/images/text-logo.svg'}
            alt="Parallaxa"
            className="h-7 object-contain"
          />
        </div>

        <nav className="flex-1 space-y-1.5">
          {navItems.map((item) => {
            const active = location.pathname === item.path;
            const Icon = item.icon;
            return (
              <button
                key={item.path}
                onClick={() => handleNav(item)}
                className={`w-full flex items-center gap-3.5 px-3.5 py-3 rounded-xl text-[15px] transition-colors ${
                  active
                    ? 'bg-[#0095F6]/10 text-[#0095F6] font-semibold'
                    : 'text-[#64748B] dark:text-[#94A3B8] hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B] hover:text-[#0F172A] dark:hover:text-white'
                }`}
              >
                <Icon className="w-5 h-5" />
                <span>{item.label}</span>
              </button>
            );
          })}

          {user?.isAdmin && (
            <button
              onClick={() => navigate('/admin')}
              className={`w-full flex items-center gap-3.5 px-3.5 py-3 rounded-xl text-[15px] transition-colors ${
                location.pathname.startsWith('/admin')
                  ? 'bg-[#0095F6]/10 text-[#0095F6] font-semibold'
                  : 'text-[#64748B] dark:text-[#94A3B8] hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B]'
              }`}
            >
              <Shield className="w-5 h-5" />
              <span>Admin</span>
            </button>
          )}
        </nav>

        <div className="pt-4 border-t border-[#E2E8F0] dark:border-[#334155] space-y-2">
          <button
            onClick={toggleTheme}
            className="w-full flex items-center gap-3.5 px-3.5 py-2.5 rounded-xl text-[14px] text-[#64748B] dark:text-[#94A3B8] hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B]"
          >
            {isDark ? <Sun className="w-5 h-5" /> : <Moon className="w-5 h-5" />}
            <span>{isDark ? 'Light Mode' : 'Dark Mode'}</span>
          </button>

          {user && (
            <div
              onClick={() => navigate('/profile')}
              className="flex items-center gap-3 px-3 py-2 rounded-xl cursor-pointer hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B]"
            >
              <UserAvatar src={user.avatarUrl} name={user.displayName} size="sm" isOnline />
              <div className="min-w-0">
                <div className="text-[14px] font-semibold truncate">{user.displayName}</div>
                <div className="text-[12px] text-[#94A3B8] truncate">@{user.username}</div>
              </div>
            </div>
          )}
        </div>
      </aside>

      {/* Main Content Column (centered 600px max-width like Flutter mobile frame) */}
      <main className="w-full max-w-[600px] min-h-screen border-x-0 md:border-x border-[#E2E8F0] dark:border-[#334155] pb-20 md:pb-6">
        <Outlet />
      </main>

      {/* Mobile Bottom Navigation Bar */}
      <nav className="md:hidden fixed bottom-0 inset-x-0 h-16 bg-white/95 dark:bg-[#0F172A]/95 backdrop-blur-md border-t border-[#E2E8F0] dark:border-[#334155] flex items-center justify-around px-2 z-40">
        {navItems
          .filter((i) => !i.desktopOnly)
          .map((item) => {
            const active = location.pathname === item.path;
            const Icon = item.icon;
            return (
              <button
                key={item.path}
                onClick={() => handleNav(item)}
                className={`p-2.5 rounded-xl transition-colors ${
                  active ? 'text-[#0095F6]' : 'text-[#64748B] dark:text-[#94A3B8]'
                }`}
              >
                <Icon className={`w-6 h-6 ${active ? 'stroke-[2.5]' : 'stroke-[1.8]'}`} />
              </button>
            );
          })}
      </nav>
    </div>
  );
};

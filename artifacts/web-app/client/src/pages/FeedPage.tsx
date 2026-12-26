import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bell, Moon, Sun, X } from 'lucide-react';
import { Post, Story } from '../types';
import { apiFetch } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { PostCard } from '../components/PostCard';
import { UserAvatar } from '../components/UserAvatar';

export const FeedPage: React.FC = () => {
  const { user, isGuest } = useAuth();
  const { isDark, toggleTheme } = useTheme();
  const navigate = useNavigate();

  const [posts, setPosts] = useState<Post[]>([]);
  const [stories, setStories] = useState<Story[]>([]);
  const [activeStory, setActiveStory] = useState<Story | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([apiFetch<Post[]>('/posts'), apiFetch<Story[]>('/stories')])
      .then(([p, s]) => {
        setPosts(p);
        setStories(s);
      })
      .finally(() => setLoading(false));
  }, []);

  const handleLike = async (postId: string) => {
    if (isGuest || !user) return navigate('/login');
    const updated = await apiFetch<Post>(`/posts/${postId}/like`, { method: 'POST' });
    setPosts((prev) => prev.map((p) => (p.id === postId ? updated : p)));
  };

  const handleBookmark = async (postId: string) => {
    if (isGuest || !user) return navigate('/login');
    const updated = await apiFetch<Post>(`/posts/${postId}/bookmark`, { method: 'POST' });
    setPosts((prev) => prev.map((p) => (p.id === postId ? updated : p)));
  };

  return (
    <div>
      {/* Top App Bar */}
      <header className="sticky top-0 z-30 bg-white/95 dark:bg-[#0F172A]/95 backdrop-blur-md border-b border-[#E2E8F0] dark:border-[#334155] px-4 h-14 flex items-center justify-between">
        <img
          src={isDark ? '/assets/images/text-logo-dark.svg' : '/assets/images/text-logo.svg'}
          alt="Parallaxa"
          className="h-6 object-contain md:hidden"
        />
        <span className="hidden md:block font-bold text-[18px]">Home</span>

        <div className="flex items-center gap-2">
          <button
            onClick={toggleTheme}
            className="md:hidden p-2 rounded-full text-[#0F172A] dark:text-white hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B]"
          >
            {isDark ? <Sun className="w-5 h-5" /> : <Moon className="w-5 h-5" />}
          </button>
          <button
            onClick={() => navigate(isGuest ? '/login' : '/notifications')}
            className="p-2 rounded-full text-[#0F172A] dark:text-white hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B]"
          >
            <Bell className="w-5 h-5" />
          </button>
        </div>
      </header>

      {/* Stories Strip */}
      {stories.length > 0 && (
        <div className="flex items-center gap-4 px-4 py-3.5 overflow-x-auto border-b border-[#E2E8F0] dark:border-[#334155]">
          {stories.map((story) => (
            <div
              key={story.id}
              onClick={() => setActiveStory(story)}
              className="flex flex-col items-center gap-1.5 shrink-0 cursor-pointer"
            >
              <UserAvatar
                src={story.user.avatarUrl}
                name={story.user.displayName}
                size="lg"
                hasStory
              />
              <span className="text-[12px] text-[#64748B] dark:text-[#94A3B8] max-w-[68px] truncate">
                {story.user.username}
              </span>
            </div>
          ))}
        </div>
      )}

      {/* Feed Posts */}
      {loading ? (
        <div className="p-8 text-center text-[#94A3B8]">Loading feed...</div>
      ) : (
        <div>
          {posts.map((post) => (
            <PostCard
              key={post.id}
              post={post}
              onLike={handleLike}
              onBookmark={handleBookmark}
            />
          ))}
        </div>
      )}

      {/* Story Viewer Modal */}
      {activeStory && (
        <div
          onClick={() => setActiveStory(null)}
          className="fixed inset-0 z-50 bg-black/90 flex items-center justify-center p-4"
        >
          <div className="relative max-w-sm w-full rounded-2xl overflow-hidden bg-black">
            <div className="absolute top-3 inset-x-3 flex items-center justify-between z-10">
              <div className="flex items-center gap-2">
                <UserAvatar src={activeStory.user.avatarUrl} size="sm" />
                <span className="text-white text-sm font-semibold">{activeStory.user.displayName}</span>
              </div>
              <button
                onClick={() => setActiveStory(null)}
                className="p-1.5 rounded-full bg-black/50 text-white"
              >
                <X className="w-5 h-5" />
              </button>
            </div>
            <img src={activeStory.imageUrl} alt="Story" className="w-full h-[75vh] object-cover" />
          </div>
        </div>
      )}
    </div>
  );
};

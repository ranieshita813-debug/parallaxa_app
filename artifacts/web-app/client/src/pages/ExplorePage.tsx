import React, { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Search, Hash } from 'lucide-react';
import { Post, User } from '../types';
import { apiFetch } from '../lib/api';
import { UserAvatar, VerifiedBadge } from '../components/UserAvatar';

export const ExplorePage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const [query, setQuery] = useState(searchParams.get('q') || '');
  const [users, setUsers] = useState<User[]>([]);
  const [posts, setPosts] = useState<Post[]>([]);
  const [hashtags, setHashtags] = useState<string[]>([]);

  useEffect(() => {
    const timer = setTimeout(() => {
      apiFetch<{ users: User[]; posts: Post[]; hashtags: string[] }>(
        `/search?q=${encodeURIComponent(query)}`
      ).then((res) => {
        setUsers(res.users);
        setPosts(res.posts);
        setHashtags(res.hashtags);
      });
    }, 200);
    return () => clearTimeout(timer);
  }, [query]);

  return (
    <div>
      <header className="sticky top-0 z-30 bg-white/95 dark:bg-[#0F172A]/95 backdrop-blur-md border-b border-[#E2E8F0] dark:border-[#334155] p-3">
        <div className="relative flex items-center">
          <Search className="w-4 h-4 text-[#94A3B8] absolute left-3.5" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search people, posts, #hashtags..."
            className="w-full pl-10 pr-4 py-2.5 rounded-xl bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] text-[14px] outline-none focus:border-[#0095F6]"
          />
        </div>
      </header>

      {/* Trending Hashtags */}
      {hashtags.length > 0 && (
        <div className="px-4 py-3 flex items-center gap-2 overflow-x-auto border-b border-[#E2E8F0] dark:border-[#334155]">
          {hashtags.map((tag) => (
            <button
              key={tag}
              onClick={() => setQuery(tag)}
              className="inline-flex items-center gap-1 px-3 py-1.5 rounded-full bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] text-[13px] font-medium text-[#0095F6] shrink-0 cursor-pointer"
            >
              <Hash className="w-3.5 h-3.5" />
              {tag.replace('#', '')}
            </button>
          ))}
        </div>
      )}

      {/* People */}
      {users.length > 0 && (
        <div className="border-b border-[#E2E8F0] dark:border-[#334155]">
          <div className="px-4 pt-3 pb-1 text-[12px] font-semibold uppercase tracking-wider text-[#94A3B8]">
            People
          </div>
          {users.map((u) => (
            <div
              key={u.id}
              onClick={() => navigate(`/user/${u.id}`)}
              className="px-4 py-3 flex items-center justify-between hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B] cursor-pointer"
            >
              <div className="flex items-center gap-3">
                <UserAvatar src={u.avatarUrl} name={u.displayName} size="md" isOnline={u.isOnline} />
                <div>
                  <div className="flex items-center gap-1 font-semibold text-[15px]">
                    {u.displayName}
                    {u.isVerified && <VerifiedBadge className="w-4 h-4" />}
                  </div>
                  <div className="text-[13px] text-[#94A3B8]">@{u.username}</div>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Posts Grid */}
      <div className="grid grid-cols-3 gap-0.5 p-0.5">
        {posts
          .filter((p) => p.mediaUrls.length > 0)
          .map((p) => (
            <div
              key={p.id}
              onClick={() => navigate(`/post/${p.id}`)}
              className="aspect-square bg-[#F8FAFC] dark:bg-[#1E293B] cursor-pointer overflow-hidden"
            >
              <img src={p.mediaUrls[0]} alt="" className="w-full h-full object-cover hover:scale-105 transition-transform" />
            </div>
          ))}
      </div>
    </div>
  );
};

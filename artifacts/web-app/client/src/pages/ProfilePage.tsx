import React, { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { Settings, MessageCircle, Grid, Bookmark } from 'lucide-react';
import { Post, User } from '../types';
import { apiFetch } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import { UserAvatar, VerifiedBadge } from '../components/UserAvatar';
import { PostCard } from '../components/PostCard';

export const ProfilePage: React.FC = () => {
  const { userId } = useParams<{ userId?: string }>();
  const navigate = useNavigate();
  const { user: currentUser } = useAuth();

  const targetId = userId || 'me';
  const isMe = targetId === 'me' || targetId === currentUser?.id;

  const [profile, setProfile] = useState<User | null>(null);
  const [posts, setPosts] = useState<Post[]>([]);
  const [bookmarks, setBookmarks] = useState<Post[]>([]);
  const [tab, setTab] = useState<'posts' | 'bookmarks'>('posts');

  useEffect(() => {
    apiFetch<{ user: User; posts: Post[] }>(`/users/${targetId}`).then((res) => {
      setProfile(res.user);
      setPosts(res.posts);
    });
    if (isMe) {
      apiFetch<Post[]>('/posts/bookmarks').then(setBookmarks).catch(() => {});
    }
  }, [targetId, isMe]);

  const handleFollow = async () => {
    if (!profile) return;
    const updated = await apiFetch<User>(`/users/${profile.id}/follow`, { method: 'POST' });
    setProfile(updated);
  };

  const handleMessage = async () => {
    if (!profile) return;
    const conv = await apiFetch<{ id: string }>('/messages/conversations', {
      method: 'POST',
      body: JSON.stringify({ participantId: profile.id }),
    });
    navigate(`/messages/${conv.id}`, { state: { name: profile.displayName } });
  };

  const handleLike = async (postId: string) => {
    const updated = await apiFetch<Post>(`/posts/${postId}/like`, { method: 'POST' });
    setPosts((prev) => prev.map((p) => (p.id === postId ? updated : p)));
    setBookmarks((prev) => prev.map((p) => (p.id === postId ? updated : p)));
  };

  const handleBookmark = async (postId: string) => {
    const updated = await apiFetch<Post>(`/posts/${postId}/bookmark`, { method: 'POST' });
    setPosts((prev) => prev.map((p) => (p.id === postId ? updated : p)));
    setBookmarks((prev) => prev.map((p) => (p.id === postId ? updated : p)));
  };

  if (!profile) return <div className="p-8 text-center text-[#94A3B8]">Loading profile...</div>;

  const displayedPosts = tab === 'posts' ? posts : bookmarks;

  return (
    <div>
      {/* Cover */}
      <div className="relative h-36 bg-gradient-to-r from-[#0095F6] to-[#E91E8C]">
        {profile.coverUrl && (
          <img src={profile.coverUrl} alt="Cover" className="w-full h-full object-cover" />
        )}
        {isMe && (
          <button
            onClick={() => navigate('/settings')}
            className="absolute top-3 right-3 p-2 rounded-full bg-black/40 text-white backdrop-blur-sm cursor-pointer"
          >
            <Settings className="w-5 h-5" />
          </button>
        )}
      </div>

      {/* Profile Info */}
      <div className="px-4 pb-4">
        <div className="flex items-end justify-between -mt-10 mb-3">
          <div className="p-1 rounded-full bg-white dark:bg-[#0F172A]">
            <UserAvatar src={profile.avatarUrl} name={profile.displayName} size="xl" isOnline={profile.isOnline} />
          </div>

          {!isMe && (
            <div className="flex items-center gap-2">
              <button
                onClick={handleMessage}
                className="p-2.5 rounded-xl border border-[#E2E8F0] dark:border-[#334155] hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B] cursor-pointer"
              >
                <MessageCircle className="w-5 h-5" />
              </button>
              <button
                onClick={handleFollow}
                className={`px-5 py-2 rounded-xl font-semibold text-[14px] transition-colors cursor-pointer ${
                  profile.isFollowing
                    ? 'border border-[#E2E8F0] dark:border-[#334155] text-[#0F172A] dark:text-white'
                    : 'bg-[#0095F6] text-white'
                }`}
              >
                {profile.isFollowing ? 'Following' : 'Follow'}
              </button>
            </div>
          )}
        </div>

        <div className="flex items-center gap-1.5">
          <h1 className="text-[20px] font-bold">{profile.displayName}</h1>
          {profile.isVerified && <VerifiedBadge className="w-5 h-5" />}
        </div>
        <div className="text-[14px] text-[#94A3B8]">@{profile.username}</div>
        {profile.bio && <p className="text-[14px] mt-2.5 leading-relaxed">{profile.bio}</p>}

        {/* Stats */}
        <div className="flex items-center gap-6 mt-4 pt-4 border-t border-[#E2E8F0] dark:border-[#334155]">
          <div>
            <span className="font-bold text-[16px]">{profile.postsCount}</span>{' '}
            <span className="text-[13px] text-[#94A3B8]">Posts</span>
          </div>
          <div>
            <span className="font-bold text-[16px]">{profile.followersCount}</span>{' '}
            <span className="text-[13px] text-[#94A3B8]">Followers</span>
          </div>
          <div>
            <span className="font-bold text-[16px]">{profile.followingCount}</span>{' '}
            <span className="text-[13px] text-[#94A3B8]">Following</span>
          </div>
        </div>
      </div>

      {/* Tabs */}
      <div className="flex border-y border-[#E2E8F0] dark:border-[#334155]">
        <button
          onClick={() => setTab('posts')}
          className={`flex-1 py-3 flex items-center justify-center gap-2 text-[14px] font-semibold border-b-2 transition-colors cursor-pointer ${
            tab === 'posts'
              ? 'border-[#0095F6] text-[#0095F6]'
              : 'border-transparent text-[#94A3B8]'
          }`}
        >
          <Grid className="w-4 h-4" />
          Posts
        </button>
        {isMe && (
          <button
            onClick={() => setTab('bookmarks')}
            className={`flex-1 py-3 flex items-center justify-center gap-2 text-[14px] font-semibold border-b-2 transition-colors cursor-pointer ${
              tab === 'bookmarks'
                ? 'border-[#0095F6] text-[#0095F6]'
                : 'border-transparent text-[#94A3B8]'
            }`}
          >
            <Bookmark className="w-4 h-4" />
            Saved
          </button>
        )}
      </div>

      {/* Posts */}
      <div>
        {displayedPosts.length === 0 ? (
          <div className="p-10 text-center text-[#94A3B8]">No posts yet.</div>
        ) : (
          displayedPosts.map((p) => (
            <PostCard key={p.id} post={p} onLike={handleLike} onBookmark={handleBookmark} />
          ))
        )}
      </div>
    </div>
  );
};

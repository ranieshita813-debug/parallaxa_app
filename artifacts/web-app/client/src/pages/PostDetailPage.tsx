import React, { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Send } from 'lucide-react';
import { Post } from '../types';
import { apiFetch } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import { PostCard } from '../components/PostCard';
import { UserAvatar, VerifiedBadge } from '../components/UserAvatar';

export const PostDetailPage: React.FC = () => {
  const { postId } = useParams<{ postId: string }>();
  const navigate = useNavigate();
  const { user, isGuest } = useAuth();

  const [post, setPost] = useState<Post | null>(null);
  const [comment, setComment] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (postId) {
      apiFetch<Post>(`/posts/${postId}`).then(setPost);
    }
  }, [postId]);

  const handleLike = async (id: string) => {
    if (isGuest || !user) return navigate('/login');
    const updated = await apiFetch<Post>(`/posts/${id}/like`, { method: 'POST' });
    setPost(updated);
  };

  const handleBookmark = async (id: string) => {
    if (isGuest || !user) return navigate('/login');
    const updated = await apiFetch<Post>(`/posts/${id}/bookmark`, { method: 'POST' });
    setPost(updated);
  };

  const handleComment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!comment.trim() || !postId) return;
    if (isGuest || !user) return navigate('/login');
    setSubmitting(true);
    try {
      const updated = await apiFetch<Post>(`/posts/${postId}/comments`, {
        method: 'POST',
        body: JSON.stringify({ content: comment }),
      });
      setPost(updated);
      setComment('');
    } finally {
      setSubmitting(false);
    }
  };

  if (!post) {
    return <div className="p-8 text-center text-[#94A3B8]">Loading post...</div>;
  }

  return (
    <div className="min-h-screen flex flex-col">
      <header className="sticky top-0 z-30 bg-white/95 dark:bg-[#0F172A]/95 backdrop-blur-md border-b border-[#E2E8F0] dark:border-[#334155] px-4 h-14 flex items-center gap-3">
        <button onClick={() => navigate(-1)} className="p-1.5 rounded-full hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B]">
          <ArrowLeft className="w-5 h-5" />
        </button>
        <h1 className="font-bold text-[17px]">Post</h1>
      </header>

      <PostCard post={post} onLike={handleLike} onBookmark={handleBookmark} />

      <div className="flex-1 divide-y divide-[#E2E8F0] dark:divide-[#334155]">
        {post.comments?.map((c) => (
          <div key={c.id} className="px-4 py-3.5 flex gap-3">
            <UserAvatar src={c.author.avatarUrl} name={c.author.displayName} size="sm" />
            <div className="flex-1">
              <div className="flex items-center gap-1">
                <span className="font-semibold text-[14px]">{c.author.displayName}</span>
                {c.author.isVerified && <VerifiedBadge className="w-3.5 h-3.5" />}
                <span className="text-[12px] text-[#94A3B8]">@{c.author.username}</span>
              </div>
              <p className="text-[14px] text-[#0F172A] dark:text-slate-200 mt-1">{c.content}</p>
            </div>
          </div>
        ))}
      </div>

      <form
        onSubmit={handleComment}
        className="sticky bottom-16 md:bottom-0 bg-white dark:bg-[#0F172A] border-t border-[#E2E8F0] dark:border-[#334155] px-4 py-3 flex items-center gap-2.5"
      >
        <input
          type="text"
          value={comment}
          onChange={(e) => setComment(e.target.value)}
          placeholder="Write a comment..."
          className="flex-1 px-4 py-2.5 rounded-full bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] text-[14px] outline-none focus:border-[#0095F6]"
        />
        <button
          type="submit"
          disabled={submitting || !comment.trim()}
          className="p-2.5 rounded-full bg-[#0095F6] text-white disabled:opacity-50 cursor-pointer"
        >
          <Send className="w-4 h-4" />
        </button>
      </form>
    </div>
  );
};

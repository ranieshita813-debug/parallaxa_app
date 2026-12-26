import React from 'react';
import { useNavigate } from 'react-router-dom';
import { Heart, MessageCircle, Bookmark, Share2, MoreHorizontal } from 'lucide-react';
import { Post } from '../types';
import { UserAvatar, VerifiedBadge } from './UserAvatar';

interface PostCardProps {
  post: Post;
  onLike: (postId: string) => void;
  onBookmark: (postId: string) => void;
}

function formatTimeAgo(iso: string) {
  const diff = (Date.now() - new Date(iso).getTime()) / 1000;
  if (diff < 60) return 'just now';
  if (diff < 3600) return `${Math.floor(diff / 60)}m`;
  if (diff < 86400) return `${Math.floor(diff / 3600)}h`;
  return `${Math.floor(diff / 86400)}d`;
}

export const PostCard: React.FC<PostCardProps> = ({ post, onLike, onBookmark }) => {
  const navigate = useNavigate();

  const renderContent = (text: string) => {
    return text.split(/(\s+)/).map((part, i) => {
      if (part.startsWith('#') || part.startsWith('@')) {
        return (
          <span
            key={i}
            onClick={(e) => {
              e.stopPropagation();
              navigate(`/explore?q=${encodeURIComponent(part)}`);
            }}
            className="text-[#0095F6] font-medium cursor-pointer hover:underline"
          >
            {part}
          </span>
        );
      }
      return part;
    });
  };

  return (
    <article className="bg-white dark:bg-[#0F172A] border-b border-[#E2E8F0] dark:border-[#334155] px-4 py-3.5 transition-colors">
      {/* Header */}
      <div className="flex items-center justify-between mb-2.5">
        <div
          className="flex items-center gap-3 cursor-pointer"
          onClick={() => navigate(`/user/${post.author.id}`)}
        >
          <UserAvatar
            src={post.author.avatarUrl}
            name={post.author.displayName}
            size="md"
            isOnline={post.author.isOnline}
          />
          <div>
            <div className="flex items-center gap-1">
              <span className="font-semibold text-[15px] text-[#0F172A] dark:text-white leading-tight">
                {post.author.displayName}
              </span>
              {post.author.isVerified && <VerifiedBadge className="w-4 h-4" />}
            </div>
            <div className="text-[12px] text-[#94A3B8] dark:text-[#64748B]">
              @{post.author.username} · {formatTimeAgo(post.createdAt)}
            </div>
          </div>
        </div>
        <button
          onClick={() => navigate(`/post/${post.id}`)}
          className="p-1.5 rounded-full text-[#94A3B8] hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B]"
        >
          <MoreHorizontal className="w-5 h-5" />
        </button>
      </div>

      {/* Content */}
      {post.content && (
        <p
          onClick={() => navigate(`/post/${post.id}`)}
          className="text-[15px] leading-relaxed text-[#0F172A] dark:text-slate-100 mb-3 cursor-pointer whitespace-pre-wrap"
        >
          {renderContent(post.content)}
        </p>
      )}

      {/* Media */}
      {post.mediaUrls && post.mediaUrls.length > 0 && (
        <div
          onClick={() => navigate(`/post/${post.id}`)}
          className="mb-3 rounded-2xl overflow-hidden border border-[#E2E8F0] dark:border-[#334155] cursor-pointer bg-[#F8FAFC] dark:bg-[#1E293B]"
        >
          <img
            src={post.mediaUrls[0]}
            alt="Post attachment"
            className="w-full max-h-[460px] object-cover"
            loading="lazy"
          />
        </div>
      )}

      {/* Actions */}
      <div className="flex items-center justify-between pt-1">
        <div className="flex items-center gap-6">
          <button
            onClick={() => onLike(post.id)}
            className={`flex items-center gap-1.5 text-[13px] font-medium transition-colors ${
              post.isLiked
                ? 'text-[#F91880]'
                : 'text-[#64748B] dark:text-[#94A3B8] hover:text-[#F91880]'
            }`}
          >
            <Heart className={`w-5 h-5 ${post.isLiked ? 'fill-[#F91880]' : ''}`} />
            <span>{post.likesCount}</span>
          </button>

          <button
            onClick={() => navigate(`/post/${post.id}`)}
            className="flex items-center gap-1.5 text-[13px] font-medium text-[#64748B] dark:text-[#94A3B8] hover:text-[#0095F6] transition-colors"
          >
            <MessageCircle className="w-5 h-5" />
            <span>{post.commentsCount}</span>
          </button>

          <button
            onClick={() => {
              navigator.clipboard?.writeText(window.location.origin + `/post/${post.id}`);
            }}
            className="flex items-center gap-1.5 text-[13px] font-medium text-[#64748B] dark:text-[#94A3B8] hover:text-[#0095F6] transition-colors"
          >
            <Share2 className="w-5 h-5" />
          </button>
        </div>

        <button
          onClick={() => onBookmark(post.id)}
          className={`p-1.5 rounded-full transition-colors ${
            post.isBookmarked
              ? 'text-[#1D9BF0]'
              : 'text-[#64748B] dark:text-[#94A3B8] hover:text-[#1D9BF0]'
          }`}
        >
          <Bookmark className={`w-5 h-5 ${post.isBookmarked ? 'fill-[#1D9BF0]' : ''}`} />
        </button>
      </div>
    </article>
  );
};

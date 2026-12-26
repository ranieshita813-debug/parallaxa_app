import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { MessageSquarePlus } from 'lucide-react';
import { Conversation } from '../types';
import { apiFetch } from '../lib/api';
import { UserAvatar, VerifiedBadge } from '../components/UserAvatar';

export const ConversationsPage: React.FC = () => {
  const navigate = useNavigate();
  const [conversations, setConversations] = useState<Conversation[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    apiFetch<Conversation[]>('/messages/conversations')
      .then(setConversations)
      .finally(() => setLoading(false));
  }, []);

  return (
    <div>
      <header className="sticky top-0 z-30 bg-white/95 dark:bg-[#0F172A]/95 backdrop-blur-md border-b border-[#E2E8F0] dark:border-[#334155] px-4 h-14 flex items-center justify-between">
        <h1 className="font-bold text-[18px]">Messages</h1>
        <button
          onClick={() => navigate('/explore')}
          className="p-2 rounded-full hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B]"
        >
          <MessageSquarePlus className="w-5 h-5" />
        </button>
      </header>

      {loading ? (
        <div className="p-8 text-center text-[#94A3B8]">Loading messages...</div>
      ) : conversations.length === 0 ? (
        <div className="p-10 text-center text-[#94A3B8]">No conversations yet.</div>
      ) : (
        <div className="divide-y divide-[#E2E8F0] dark:divide-[#334155]">
          {conversations.map((c) => (
            <div
              key={c.id}
              onClick={() => navigate(`/messages/${c.id}`, { state: { name: c.participant.displayName } })}
              className="px-4 py-3.5 flex items-center gap-3.5 hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B] cursor-pointer"
            >
              <UserAvatar
                src={c.participant.avatarUrl}
                name={c.participant.displayName}
                size="md"
                isOnline={c.participant.isOnline}
              />
              <div className="flex-1 min-w-0">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-1 font-semibold text-[15px] truncate">
                    {c.participant.displayName}
                    {c.participant.isVerified && <VerifiedBadge className="w-4 h-4" />}
                  </div>
                  {c.unreadCount > 0 && (
                    <span className="w-5 h-5 rounded-full bg-[#0095F6] text-white text-[11px] font-bold flex items-center justify-center">
                      {c.unreadCount}
                    </span>
                  )}
                </div>
                <p className="text-[13px] text-[#64748B] dark:text-[#94A3B8] truncate mt-0.5">
                  {c.lastMessage?.content || 'Start a conversation'}
                </p>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

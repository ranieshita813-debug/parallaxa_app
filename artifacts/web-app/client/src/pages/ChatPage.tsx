import React, { useEffect, useRef, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Send } from 'lucide-react';
import { Message } from '../types';
import { apiFetch } from '../lib/api';
import { useAuth } from '../context/AuthContext';

export const ChatPage: React.FC = () => {
  const { conversationId } = useParams<{ conversationId: string }>();
  const location = useLocation();
  const navigate = useNavigate();
  const { user } = useAuth();
  const participantName = (location.state as any)?.name || 'Chat';

  const [messages, setMessages] = useState<Message[]>([]);
  const [text, setText] = useState('');
  const bottomRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (conversationId) {
      apiFetch<Message[]>(`/messages/${conversationId}`).then(setMessages);
    }
  }, [conversationId]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  const handleSend = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!text.trim() || !conversationId) return;
    const msg = await apiFetch<Message>(`/messages/${conversationId}`, {
      method: 'POST',
      body: JSON.stringify({ content: text }),
    });
    setMessages((prev) => [...prev, msg]);
    setText('');
  };

  return (
    <div className="min-h-screen flex flex-col">
      <header className="sticky top-0 z-30 bg-white/95 dark:bg-[#0F172A]/95 backdrop-blur-md border-b border-[#E2E8F0] dark:border-[#334155] px-4 h-14 flex items-center gap-3">
        <button onClick={() => navigate(-1)} className="p-1.5 rounded-full hover:bg-[#F8FAFC] dark:hover:bg-[#1E293B]">
          <ArrowLeft className="w-5 h-5" />
        </button>
        <h1 className="font-bold text-[17px]">{participantName}</h1>
      </header>

      <div className="flex-1 p-4 space-y-3 overflow-y-auto">
        {messages.map((m) => {
          const isMe = m.senderId === user?.id;
          return (
            <div key={m.id} className={`flex ${isMe ? 'justify-end' : 'justify-start'}`}>
              <div
                className={`max-w-[75%] px-4 py-2.5 rounded-2xl text-[14px] ${
                  isMe
                    ? 'bg-[#0095F6] text-white rounded-br-sm'
                    : 'bg-[#F8FAFC] dark:bg-[#1E293B] text-[#0F172A] dark:text-white border border-[#E2E8F0] dark:border-[#334155] rounded-bl-sm'
                }`}
              >
                {m.content}
              </div>
            </div>
          );
        })}
        <div ref={bottomRef} />
      </div>

      <form
        onSubmit={handleSend}
        className="sticky bottom-0 bg-white dark:bg-[#0F172A] border-t border-[#E2E8F0] dark:border-[#334155] px-4 py-3 flex items-center gap-2.5"
      >
        <input
          type="text"
          value={text}
          onChange={(e) => setText(e.target.value)}
          placeholder="Message..."
          className="flex-1 px-4 py-2.5 rounded-full bg-[#F8FAFC] dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] text-[14px] outline-none focus:border-[#0095F6]"
        />
        <button
          type="submit"
          disabled={!text.trim()}
          className="p-2.5 rounded-full bg-[#0095F6] text-white disabled:opacity-50 cursor-pointer"
        >
          <Send className="w-4 h-4" />
        </button>
      </form>
    </div>
  );
};

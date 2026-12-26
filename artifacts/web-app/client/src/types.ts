export interface User {
  id: string;
  username: string;
  displayName: string;
  email: string;
  bio: string;
  avatarUrl: string;
  coverUrl?: string;
  isVerified: boolean;
  isAdmin: boolean;
  isOnline?: boolean;
  followersCount: number;
  followingCount: number;
  postsCount: number;
  twoFactorEnabled?: boolean;
  isFollowing?: boolean;
  createdAt: string;
}

export interface Comment {
  id: string;
  postId: string;
  authorId: string;
  author: User;
  content: string;
  createdAt: string;
}

export interface Post {
  id: string;
  authorId: string;
  author: User;
  content: string;
  mediaUrls: string[];
  likesCount: number;
  isLiked: boolean;
  isBookmarked: boolean;
  commentsCount: number;
  comments?: Comment[];
  createdAt: string;
}

export interface Story {
  id: string;
  userId: string;
  user: User;
  imageUrl: string;
  createdAt: string;
}

export interface Message {
  id: string;
  conversationId: string;
  senderId: string;
  content: string;
  createdAt: string;
  read: boolean;
}

export interface Conversation {
  id: string;
  participants: string[];
  participant: User;
  lastMessage: Message | null;
  unreadCount: number;
  updatedAt: string;
}

export interface Notification {
  id: string;
  userId: string;
  actorId: string;
  actor: User;
  type: 'like' | 'comment' | 'follow';
  postId?: string;
  message: string;
  read: boolean;
  createdAt: string;
}

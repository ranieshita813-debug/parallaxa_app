import express from 'express';
import cors from 'cors';
import jwt from 'jsonwebtoken';
import bcrypt from 'bcryptjs';
import { v4 as uuid } from 'uuid';
import multer from 'multer';
import path from 'path';
import fs from 'fs';
import { db } from './data.js';

const app = express();
const PORT = process.env.PORT || 4000;
const JWT_SECRET = process.env.JWT_SECRET || 'parallaxa-secret-key-2026';

app.use(cors());
app.use(express.json({ limit: '10mb' }));

const uploadDir = path.resolve('uploads');
if (!fs.existsSync(uploadDir)) fs.mkdirSync(uploadDir, { recursive: true });
app.use('/uploads', express.static(uploadDir));

const storage = multer.diskStorage({
  destination: (_, __, cb) => cb(null, uploadDir),
  filename: (_, file, cb) => cb(null, `${Date.now()}-${file.originalname.replace(/\s+/g, '_')}`),
});
const upload = multer({ storage });

const sanitizeUser = (u, currentUserId = null) => {
  if (!u) return null;
  const { passwordHash, ...rest } = u;
  const isFollowing = currentUserId
    ? db.follows.some((f) => f.followerId === currentUserId && f.followingId === u.id)
    : false;
  return { ...rest, isFollowing };
};

const enrichPost = (p, currentUserId = null) => {
  const author = sanitizeUser(db.users.find((u) => u.id === p.authorId), currentUserId);
  const comments = db.comments
    .filter((c) => c.postId === p.id)
    .map((c) => ({
      ...c,
      author: sanitizeUser(db.users.find((u) => u.id === c.authorId), currentUserId),
    }));
  return {
    ...p,
    author,
    likesCount: p.likes.length,
    isLiked: currentUserId ? p.likes.includes(currentUserId) : false,
    isBookmarked: currentUserId ? p.bookmarks.includes(currentUserId) : false,
    commentsCount: comments.length,
    comments,
  };
};

const authMiddleware = (req, res, next) => {
  const header = req.headers.authorization;
  if (!header) return res.status(401).json({ error: 'Unauthorized' });
  try {
    const token = header.replace('Bearer ', '');
    const decoded = jwt.verify(token, JWT_SECRET);
    req.userId = decoded.userId;
    next();
  } catch {
    res.status(401).json({ error: 'Invalid token' });
  }
};

const optionalAuth = (req, _, next) => {
  const header = req.headers.authorization;
  if (header) {
    try {
      const decoded = jwt.verify(header.replace('Bearer ', ''), JWT_SECRET);
      req.userId = decoded.userId;
    } catch {}
  }
  next();
};

// Health
app.get('/api/health', (_, res) => res.json({ status: 'ok', app: 'Parallaxa API' }));

// Auth
app.post('/api/auth/login', (req, res) => {
  const { email, username, password } = req.body;
  const identifier = (email || username || '').toLowerCase();
  const user = db.users.find(
    (u) => u.email.toLowerCase() === identifier || u.username.toLowerCase() === identifier
  );
  if (!user || !bcrypt.compareSync(password || '', user.passwordHash)) {
    return res.status(401).json({ error: 'Invalid credentials' });
  }
  const token = jwt.sign({ userId: user.id }, JWT_SECRET, { expiresIn: '7d' });
  res.json({ token, user: sanitizeUser(user, user.id) });
});

app.post('/api/auth/register', (req, res) => {
  const { username, displayName, email, password } = req.body;
  if (!username || !email || !password) {
    return res.status(400).json({ error: 'Missing required fields' });
  }
  if (db.users.some((u) => u.email === email || u.username === username)) {
    return res.status(409).json({ error: 'User already exists' });
  }
  const newUser = {
    id: uuid(),
    username,
    displayName: displayName || username,
    email,
    passwordHash: bcrypt.hashSync(password, 10),
    bio: '',
    avatarUrl: `https://api.dicebear.com/9.x/avataaars/svg?seed=${encodeURIComponent(username)}`,
    coverUrl: 'https://images.unsplash.com/photo-1506744038136-46273834b3fb?w=800&h=300&fit=crop',
    isVerified: false,
    isAdmin: false,
    isOnline: true,
    followersCount: 0,
    followingCount: 0,
    postsCount: 0,
    twoFactorEnabled: false,
    createdAt: new Date().toISOString(),
  };
  db.users.push(newUser);
  const token = jwt.sign({ userId: newUser.id }, JWT_SECRET, { expiresIn: '7d' });
  res.status(201).json({ token, user: sanitizeUser(newUser, newUser.id) });
});

app.get('/api/auth/me', authMiddleware, (req, res) => {
  const user = db.users.find((u) => u.id === req.userId);
  if (!user) return res.status(404).json({ error: 'User not found' });
  res.json(sanitizeUser(user, req.userId));
});

// Upload
app.post('/api/upload', authMiddleware, upload.single('file'), (req, res) => {
  if (!req.file) return res.status(400).json({ error: 'No file uploaded' });
  res.json({ url: `/uploads/${req.file.filename}` });
});

// Stories
app.get('/api/stories', optionalAuth, (req, res) => {
  const stories = db.stories.map((s) => ({
    ...s,
    user: sanitizeUser(db.users.find((u) => u.id === s.userId), req.userId),
  }));
  res.json(stories);
});

// Posts
app.get('/api/posts', optionalAuth, (req, res) => {
  const sorted = [...db.posts].sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
  res.json(sorted.map((p) => enrichPost(p, req.userId)));
});

app.get('/api/posts/bookmarks', authMiddleware, (req, res) => {
  const bookmarked = db.posts
    .filter((p) => p.bookmarks.includes(req.userId))
    .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
  res.json(bookmarked.map((p) => enrichPost(p, req.userId)));
});

app.get('/api/posts/:id', optionalAuth, (req, res) => {
  const post = db.posts.find((p) => p.id === req.params.id);
  if (!post) return res.status(404).json({ error: 'Post not found' });
  res.json(enrichPost(post, req.userId));
});

app.post('/api/posts', authMiddleware, (req, res) => {
  const { content, mediaUrls = [] } = req.body;
  if (!content && mediaUrls.length === 0) {
    return res.status(400).json({ error: 'Post cannot be empty' });
  }
  const newPost = {
    id: uuid(),
    authorId: req.userId,
    content: content || '',
    mediaUrls,
    likes: [],
    bookmarks: [],
    commentsCount: 0,
    createdAt: new Date().toISOString(),
  };
  db.posts.unshift(newPost);
  const user = db.users.find((u) => u.id === req.userId);
  if (user) user.postsCount += 1;
  res.status(201).json(enrichPost(newPost, req.userId));
});

app.post('/api/posts/:id/like', authMiddleware, (req, res) => {
  const post = db.posts.find((p) => p.id === req.params.id);
  if (!post) return res.status(404).json({ error: 'Post not found' });
  const idx = post.likes.indexOf(req.userId);
  if (idx === -1) {
    post.likes.push(req.userId);
    if (post.authorId !== req.userId) {
      db.notifications.unshift({
        id: uuid(),
        userId: post.authorId,
        actorId: req.userId,
        type: 'like',
        postId: post.id,
        message: 'liked your post',
        read: false,
        createdAt: new Date().toISOString(),
      });
    }
  } else {
    post.likes.splice(idx, 1);
  }
  res.json(enrichPost(post, req.userId));
});

app.post('/api/posts/:id/bookmark', authMiddleware, (req, res) => {
  const post = db.posts.find((p) => p.id === req.params.id);
  if (!post) return res.status(404).json({ error: 'Post not found' });
  const idx = post.bookmarks.indexOf(req.userId);
  if (idx === -1) post.bookmarks.push(req.userId);
  else post.bookmarks.splice(idx, 1);
  res.json(enrichPost(post, req.userId));
});

app.post('/api/posts/:id/comments', authMiddleware, (req, res) => {
  const post = db.posts.find((p) => p.id === req.params.id);
  if (!post) return res.status(404).json({ error: 'Post not found' });
  const { content } = req.body;
  if (!content) return res.status(400).json({ error: 'Comment cannot be empty' });
  const comment = {
    id: uuid(),
    postId: post.id,
    authorId: req.userId,
    content,
    createdAt: new Date().toISOString(),
  };
  db.comments.push(comment);
  if (post.authorId !== req.userId) {
    db.notifications.unshift({
      id: uuid(),
      userId: post.authorId,
      actorId: req.userId,
      type: 'comment',
      postId: post.id,
      message: `commented: "${content}"`,
      read: false,
      createdAt: new Date().toISOString(),
    });
  }
  res.status(201).json(enrichPost(post, req.userId));
});

app.delete('/api/posts/:id', authMiddleware, (req, res) => {
  const idx = db.posts.findIndex((p) => p.id === req.params.id);
  if (idx === -1) return res.status(404).json({ error: 'Post not found' });
  const user = db.users.find((u) => u.id === req.userId);
  if (db.posts[idx].authorId !== req.userId && !user?.isAdmin) {
    return res.status(403).json({ error: 'Forbidden' });
  }
  db.posts.splice(idx, 1);
  res.json({ success: true });
});

// Users & Profile
app.get('/api/users/:id', optionalAuth, (req, res) => {
  const targetId = req.params.id === 'me' ? req.userId : req.params.id;
  const user = db.users.find((u) => u.id === targetId || u.username === targetId);
  if (!user) return res.status(404).json({ error: 'User not found' });
  const posts = db.posts
    .filter((p) => p.authorId === user.id)
    .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt))
    .map((p) => enrichPost(p, req.userId));
  res.json({ user: sanitizeUser(user, req.userId), posts });
});

app.put('/api/users/me', authMiddleware, (req, res) => {
  const user = db.users.find((u) => u.id === req.userId);
  if (!user) return res.status(404).json({ error: 'User not found' });
  const { displayName, bio, avatarUrl, coverUrl, twoFactorEnabled } = req.body;
  if (displayName !== undefined) user.displayName = displayName;
  if (bio !== undefined) user.bio = bio;
  if (avatarUrl !== undefined) user.avatarUrl = avatarUrl;
  if (coverUrl !== undefined) user.coverUrl = coverUrl;
  if (twoFactorEnabled !== undefined) user.twoFactorEnabled = twoFactorEnabled;
  res.json(sanitizeUser(user, req.userId));
});

app.post('/api/users/:id/follow', authMiddleware, (req, res) => {
  const target = db.users.find((u) => u.id === req.params.id);
  const me = db.users.find((u) => u.id === req.userId);
  if (!target || !me) return res.status(404).json({ error: 'User not found' });
  const idx = db.follows.findIndex((f) => f.followerId === me.id && f.followingId === target.id);
  if (idx === -1) {
    db.follows.push({ followerId: me.id, followingId: target.id });
    target.followersCount += 1;
    me.followingCount += 1;
    db.notifications.unshift({
      id: uuid(),
      userId: target.id,
      actorId: me.id,
      type: 'follow',
      message: 'started following you',
      read: false,
      createdAt: new Date().toISOString(),
    });
  } else {
    db.follows.splice(idx, 1);
    target.followersCount = Math.max(0, target.followersCount - 1);
    me.followingCount = Math.max(0, me.followingCount - 1);
  }
  res.json(sanitizeUser(target, me.id));
});

// Search
app.get('/api/search', optionalAuth, (req, res) => {
  const q = (req.query.q || '').toString().toLowerCase().trim();
  const users = db.users
    .filter(
      (u) =>
        !q ||
        u.username.toLowerCase().includes(q) ||
        u.displayName.toLowerCase().includes(q) ||
        u.bio.toLowerCase().includes(q)
    )
    .map((u) => sanitizeUser(u, req.userId));
  const posts = db.posts
    .filter((p) => !q || p.content.toLowerCase().includes(q))
    .map((p) => enrichPost(p, req.userId));
  const hashtags = ['#design', '#minimalism', '#parallaxa', '#flutter', '#react', '#nature', '#coding'];
  res.json({ users, posts, hashtags: hashtags.filter((h) => !q || h.includes(q)) });
});

// Messaging
app.get('/api/messages/conversations', authMiddleware, (req, res) => {
  const convs = db.conversations
    .filter((c) => c.participants.includes(req.userId))
    .map((c) => {
      const otherId = c.participants.find((id) => id !== req.userId);
      const participant = sanitizeUser(db.users.find((u) => u.id === otherId), req.userId);
      const msgs = db.messages.filter((m) => m.conversationId === c.id);
      const lastMessage = msgs[msgs.length - 1] || null;
      const unreadCount = msgs.filter((m) => m.senderId !== req.userId && !m.read).length;
      return { ...c, participant, lastMessage, unreadCount };
    })
    .sort((a, b) => new Date(b.updatedAt) - new Date(a.updatedAt));
  res.json(convs);
});

app.post('/api/messages/conversations', authMiddleware, (req, res) => {
  const { participantId } = req.body;
  let conv = db.conversations.find(
    (c) => c.participants.includes(req.userId) && c.participants.includes(participantId)
  );
  if (!conv) {
    conv = {
      id: uuid(),
      participants: [req.userId, participantId],
      updatedAt: new Date().toISOString(),
    };
    db.conversations.unshift(conv);
  }
  const participant = sanitizeUser(db.users.find((u) => u.id === participantId), req.userId);
  res.json({ ...conv, participant });
});

app.get('/api/messages/:conversationId', authMiddleware, (req, res) => {
  const msgs = db.messages
    .filter((m) => m.conversationId === req.params.conversationId)
    .map((m) => {
      if (m.senderId !== req.userId) m.read = true;
      return m;
    });
  res.json(msgs);
});

app.post('/api/messages/:conversationId', authMiddleware, (req, res) => {
  const { content } = req.body;
  if (!content) return res.status(400).json({ error: 'Message cannot be empty' });
  const msg = {
    id: uuid(),
    conversationId: req.params.conversationId,
    senderId: req.userId,
    content,
    createdAt: new Date().toISOString(),
    read: false,
  };
  db.messages.push(msg);
  const conv = db.conversations.find((c) => c.id === req.params.conversationId);
  if (conv) conv.updatedAt = msg.createdAt;
  res.status(201).json(msg);
});

// Notifications
app.get('/api/notifications', authMiddleware, (req, res) => {
  const notifs = db.notifications
    .filter((n) => n.userId === req.userId)
    .map((n) => ({
      ...n,
      actor: sanitizeUser(db.users.find((u) => u.id === n.actorId), req.userId),
    }));
  res.json(notifs);
});

app.post('/api/notifications/read-all', authMiddleware, (req, res) => {
  db.notifications.forEach((n) => {
    if (n.userId === req.userId) n.read = true;
  });
  res.json({ success: true });
});

// Admin
app.get('/api/admin/stats', authMiddleware, (req, res) => {
  res.json({
    totalUsers: db.users.length,
    totalPosts: db.posts.length,
    totalComments: db.comments.length,
    activeUsers: db.users.filter((u) => u.isOnline).length,
    verifiedUsers: db.users.filter((u) => u.isVerified).length,
  });
});

app.get('/api/admin/users', authMiddleware, (req, res) => {
  res.json(db.users.map((u) => sanitizeUser(u, req.userId)));
});

app.post('/api/admin/users/:id/verify', authMiddleware, (req, res) => {
  const user = db.users.find((u) => u.id === req.params.id);
  if (!user) return res.status(404).json({ error: 'User not found' });
  user.isVerified = !user.isVerified;
  res.json(sanitizeUser(user, req.userId));
});

app.listen(PORT, () => {
  console.log(`Parallaxa Express server running on http://localhost:${PORT}`);
});

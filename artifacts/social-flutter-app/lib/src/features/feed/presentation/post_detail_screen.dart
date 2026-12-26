import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:cached_network_image/cached_network_image.dart';
import 'package:hugeicons/hugeicons.dart';
import 'package:intl/intl.dart';
import '../../auth/data/auth_repository.dart';
import '../data/post_repository.dart';
import '../domain/post.dart';
import '../../../core/app_colors.dart';
import '../../profile/presentation/widgets/user_avatar.dart';

// ── Constants ─────────────────────────────────────────────────────────────────
const double parentAvatarSize = 38;
const double replyAvatarSize = 28;
const double threadPadding = 14;
const double replyIndent = 40;
const double avatarGap = 10;
const double connectorRadius = 10;
const double arrowLength = 6;
const double arrowHalfHeight = 4;
const double connectorStrokeWidth = 1.5;

class PostDetailScreen extends ConsumerStatefulWidget {
  final String postId;

  const PostDetailScreen({super.key, required this.postId});

  @override
  ConsumerState<PostDetailScreen> createState() => _PostDetailScreenState();
}

class _PostDetailScreenState extends ConsumerState<PostDetailScreen> {
  final _commentController = TextEditingController();
  final _focusNode = FocusNode();
  bool _isSubmitting = false;
  String? _replyTargetId;
  String? _replyTargetUsername;
  bool _isTranslating = false;
  String? _translatedContent;

  @override
  void dispose() {
    _commentController.dispose();
    _focusNode.dispose();
    super.dispose();
  }

  Future<void> _translatePost(String content) async {
    if (_isTranslating) return;
    setState(() => _isTranslating = true);
    // Simulated translation
    await Future.delayed(const Duration(seconds: 1));
    if (mounted) {
      setState(() {
        _translatedContent =
            'This is a simulated translation of the post: $content';
        _isTranslating = false;
      });
    }
  }

  Future<void> _submitComment() async {
    final content = _commentController.text.trim();
    if (content.isEmpty) return;

    setState(() => _isSubmitting = true);
    try {
      await ref.read(postRepositoryProvider).createPost(
            content: content,
            parentPostId: _replyTargetId ?? widget.postId,
          );
      _commentController.clear();
      setState(() {
        _replyTargetId = null;
        _replyTargetUsername = null;
      });
      ref.invalidate(postRepliesProvider(widget.postId));
      ref.invalidate(postDetailProvider(widget.postId));
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Failed to post comment')),
        );
      }
    } finally {
      if (mounted) setState(() => _isSubmitting = false);
    }
  }

  void _onReply(String commentId, String username) {
    setState(() {
      _replyTargetId = commentId;
      _replyTargetUsername = username;
    });
    _focusNode.requestFocus();
  }

  void _cancelReply() {
    setState(() {
      _replyTargetId = null;
      _replyTargetUsername = null;
    });
  }

  String _formatFullDate(DateTime dt) {
    return DateFormat('h:mm a · MMM d, y').format(dt);
  }

  String _fmtCount(int n) {
    if (n >= 1000000) return '${(n / 1000000).toStringAsFixed(1)}M';
    if (n >= 1000) return '${(n / 1000).toStringAsFixed(1)}K';
    return '$n';
  }

  @override
  Widget build(BuildContext context) {
    final postAsync = ref.watch(postDetailProvider(widget.postId));
    final repliesAsync = ref.watch(postRepliesProvider(widget.postId));

    return Scaffold(
      backgroundColor: AppColors.background,
      appBar: AppBar(
        title: const Text('Post'),
        centerTitle: true,
        leading: IconButton(
          icon: const HugeIcon(
            icon: HugeIcons.strokeRoundedArrowLeft01,
            color: AppColors.textPrimary,
          ),
          onPressed: () => context.pop(),
        ),
      ),
      body: Column(
        children: [
          Expanded(
            child: RefreshIndicator(
              onRefresh: () async {
                ref.invalidate(postDetailProvider(widget.postId));
                ref.invalidate(postRepliesProvider(widget.postId));
              },
              child: ListView(
                children: [
                  postAsync.when(
                    data: (post) => _ParentPostView(
                      post: post,
                      onReply: () => _onReply(post.id, post.author.username),
                      onTranslate: () => _translatePost(post.content ?? ''),
                      isTranslating: _isTranslating,
                      translatedContent: _translatedContent,
                      formatDate: _formatFullDate,
                      fmtCount: _fmtCount,
                    ),
                    loading: () => const Center(
                      child: Padding(
                        padding: EdgeInsets.all(32),
                        child: CircularProgressIndicator(),
                      ),
                    ),
                    error: (e, _) => Center(child: Text('Error: $e')),
                  ),

                  if (_replyTargetUsername != null)
                    Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 16,
                        vertical: 8,
                      ),
                      decoration: BoxDecoration(
                        color: AppColors.primary.withValues(alpha: 0.05),
                        border: const Border(
                          bottom: BorderSide(
                            color: AppColors.border,
                            width: 0.5,
                          ),
                        ),
                      ),
                      child: Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text.rich(
                            TextSpan(
                              text: 'Replying to ',
                              style: const TextStyle(
                                fontSize: 13,
                                color: AppColors.mutedForeground,
                              ),
                              children: [
                                TextSpan(
                                  text: '@$_replyTargetUsername',
                                  style: const TextStyle(
                                    color: AppColors.primary,
                                  ),
                                ),
                              ],
                            ),
                          ),
                          GestureDetector(
                            onTap: _cancelReply,
                            child: const Text(
                              'Cancel',
                              style: TextStyle(
                                fontSize: 13,
                                fontWeight: FontWeight.w500,
                                color: AppColors.primary,
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),

                  repliesAsync.when(
                    data: (page) {
                      final tree = _buildCommentTree(page.items);
                      return Column(
                        children: tree
                            .map(
                              (comment) => _CommentItem(
                                comment: comment,
                                onReply: _onReply,
                                depth: 0,
                              ),
                            )
                            .toList(),
                      );
                    },
                    loading: () => const Center(
                      child: Padding(
                        padding: EdgeInsets.all(32),
                        child: CircularProgressIndicator(),
                      ),
                    ),
                    error: (e, _) => Center(child: Text('Error: $e')),
                  ),
                ],
              ),
            ),
          ),
          _CommentInput(
            controller: _commentController,
            focusNode: _focusNode,
            isSubmitting: _isSubmitting,
            onSend: _submitComment,
            replyTargetUsername: _replyTargetUsername,
          ),
        ],
      ),
    );
  }

  List<_CommentNode> _buildCommentTree(List<Post> flat) {
    final map = <String, _CommentNode>{};
    final roots = <_CommentNode>[];

    final sorted = [...flat]
      ..sort((a, b) => a.createdAt.compareTo(b.createdAt));

    for (final p in sorted) {
      map[p.id] = _CommentNode(p);
    }

    for (final p in sorted) {
      final node = map[p.id]!;
      if (p.parentPostId != null &&
          p.parentPostId != widget.postId &&
          map.containsKey(p.parentPostId)) {
        map[p.parentPostId]!.replies.add(node);
      } else {
        roots.add(node);
      }
    }
    return roots;
  }
}

class _CommentNode {
  final Post post;
  final List<_CommentNode> replies = [];
  _CommentNode(this.post);
}

// ── Parent Post View ──────────────────────────────────────────────────────────

class _ParentPostView extends StatelessWidget {
  final Post post;
  final VoidCallback onReply;
  final VoidCallback onTranslate;
  final bool isTranslating;
  final String? translatedContent;
  final String Function(DateTime) formatDate;
  final String Function(int) fmtCount;

  const _ParentPostView({
    required this.post,
    required this.onReply,
    required this.onTranslate,
    required this.isTranslating,
    this.translatedContent,
    required this.formatDate,
    required this.fmtCount,
  });

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 16, 16, 4),
          child: Row(
            children: [
              GestureDetector(
                onTap: () => context.push('/user/${post.author.id}'),
                child: UserAvatar(uri: post.author.avatarUrl, size: 44),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: GestureDetector(
                  onTap: () => context.push('/user/${post.author.id}'),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        children: [
                          Flexible(
                            child: Text(
                              post.author.displayName,
                              style: const TextStyle(
                                fontWeight: FontWeight.w500,
                                fontSize: 15,
                              ),
                              overflow: TextOverflow.ellipsis,
                            ),
                          ),
                          if (post.author.isVerified) ...[
                            const SizedBox(width: 4),
                            const HugeIcon(
                              icon: HugeIcons.strokeRoundedCheckmarkBadge01,
                              size: 16,
                              color: AppColors.primary,
                            ),
                          ],
                        ],
                      ),
                      Text(
                        '@${post.author.username}',
                        style: const TextStyle(
                          fontSize: 14,
                          color: AppColors.mutedForeground,
                        ),
                      ),
                    ],
                  ),
                ),
              ),
              const HugeIcon(
                icon: HugeIcons.strokeRoundedMoreHorizontal,
                size: 20,
                color: AppColors.mutedForeground,
              ),
            ],
          ),
        ),

        if (post.content != null && post.content!.isNotEmpty)
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  post.content!,
                  style: const TextStyle(fontSize: 18, height: 1.4),
                ),
                if (translatedContent != null) ...[
                  const SizedBox(height: 12),
                  const Divider(height: 1),
                  const SizedBox(height: 12),
                  Text(
                    translatedContent!,
                    style: const TextStyle(
                      fontSize: 16,
                      height: 1.4,
                      fontStyle: FontStyle.italic,
                      color: AppColors.primary,
                    ),
                  ),
                ],
                const SizedBox(height: 8),
                GestureDetector(
                  onTap: onTranslate,
                  child: Row(
                    children: [
                      const HugeIcon(
                        icon: HugeIcons.strokeRoundedTranslate,
                        size: 14,
                        color: AppColors.primary,
                      ),
                      const SizedBox(width: 4),
                      Text(
                        isTranslating ? 'Translating...' : 'Translate post',
                        style: const TextStyle(
                          fontSize: 13,
                          fontWeight: FontWeight.w500,
                          color: AppColors.primary,
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),

        if (post.imageUrl != null)
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
            child: ClipRRect(
              borderRadius: BorderRadius.circular(16),
              child: AspectRatio(
                aspectRatio: 16 / 9,
                child: CachedNetworkImage(
                  imageUrl: post.imageUrl!,
                  width: double.infinity,
                  fit: BoxFit.cover,
                ),
              ),
            ),
          ),

        if (post.repostOf != null)
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
            child: _NestedOriginalPost(post: post.repostOf!),
          ),

        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
          child: Text(
            formatDate(post.createdAt),
            style: const TextStyle(
              fontSize: 14,
              color: AppColors.mutedForeground,
            ),
          ),
        ),

        const Divider(height: 1),

        if (post.likesCount > 0 || post.repliesCount > 0)
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
            child: Row(
              children: [
                if (post.repliesCount > 0) ...[
                  Text(
                    fmtCount(post.repliesCount),
                    style: const TextStyle(fontWeight: FontWeight.w500),
                  ),
                  const Text(
                    ' Replies',
                    style: TextStyle(color: AppColors.mutedForeground),
                  ),
                  const SizedBox(width: 16),
                ],
                if (post.likesCount > 0) ...[
                  Text(
                    fmtCount(post.likesCount),
                    style: const TextStyle(fontWeight: FontWeight.w500),
                  ),
                  Text(
                    post.likesCount == 1 ? ' Like' : ' Likes',
                    style: const TextStyle(color: AppColors.mutedForeground),
                  ),
                ],
              ],
            ),
          ),

        if (post.likesCount > 0 || post.repliesCount > 0)
          const Divider(height: 1),

        Padding(
          padding: const EdgeInsets.symmetric(vertical: 4),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceAround,
            children: [
              IconButton(
                icon: const HugeIcon(
                  icon: HugeIcons.strokeRoundedAiChat01,
                  color: AppColors.mutedForeground,
                ),
                onPressed: onReply,
              ),
              IconButton(
                icon: const HugeIcon(
                  icon: HugeIcons.strokeRoundedArrowUp01,
                  color: AppColors.mutedForeground,
                ),
                onPressed: () {},
              ),
              IconButton(
                icon: HugeIcon(
                  icon: HugeIcons.strokeRoundedFavourite,
                  color: post.isLiked
                      ? AppColors.like
                      : AppColors.mutedForeground,
                ),
                onPressed: () {},
              ),
              IconButton(
                icon: HugeIcon(
                  icon: HugeIcons.strokeRoundedBookmark01,
                  color: post.isSaved
                      ? AppColors.saved
                      : AppColors.mutedForeground,
                ),
                onPressed: () {},
              ),
              IconButton(
                icon: const HugeIcon(
                  icon: HugeIcons.strokeRoundedShare01,
                  color: AppColors.mutedForeground,
                ),
                onPressed: () {},
              ),
            ],
          ),
        ),
        const Divider(height: 1),
      ],
    );
  }
}

class _NestedOriginalPost extends StatelessWidget {
  final Post post;
  const _NestedOriginalPost({required this.post});

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    return Container(
      margin: const EdgeInsets.only(top: 8, bottom: 8),
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: theme.colorScheme.surfaceContainer,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: theme.dividerColor, width: 0.5),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              UserAvatar(uri: post.author.avatarUrl, size: 24),
              const SizedBox(width: 8),
              Expanded(
                child: Text(
                  post.author.displayName,
                  style: const TextStyle(
                    fontWeight: FontWeight.w500,
                    fontSize: 13,
                  ),
                  overflow: TextOverflow.ellipsis,
                ),
              ),
              const SizedBox(width: 4),
              Text(
                '@${post.author.username}',
                style: TextStyle(
                  fontSize: 11,
                  color: theme.colorScheme.onSurfaceVariant,
                ),
                overflow: TextOverflow.ellipsis,
              ),
            ],
          ),
          const SizedBox(height: 6),
          if (post.content != null && post.content!.isNotEmpty)
            Text(
              post.content!,
              style: const TextStyle(fontSize: 13),
              maxLines: 3,
              overflow: TextOverflow.ellipsis,
            ),
          if (post.imageUrl != null) ...[
            const SizedBox(height: 6),
            ClipRRect(
              borderRadius: BorderRadius.circular(8),
              child: AspectRatio(
                aspectRatio: 16 / 9,
                child: CachedNetworkImage(
                  imageUrl: post.imageUrl!,
                  fit: BoxFit.cover,
                ),
              ),
            ),
          ],
        ],
      ),
    );
  }
}

// ── Comment Item ──────────────────────────────────────────────────────────────

class _CommentItem extends StatefulWidget {
  final _CommentNode comment;
  final void Function(String commentId, String username) onReply;
  final int depth;

  /// Center x of the parent avatar. Null for top-level comments.
  final double? parentX;

  const _CommentItem({
    required this.comment,
    required this.onReply,
    required this.depth,
    this.parentX,
  });

  @override
  State<_CommentItem> createState() => _CommentItemState();
}

class _CommentItemState extends State<_CommentItem> {
  bool _showAll = false;

  bool get _isReply => widget.depth > 0;
  double get _avatarSize => _isReply ? replyAvatarSize : parentAvatarSize;
  double get _topPad => _isReply ? 12 : 14;
  double get _left => threadPadding + widget.depth * replyIndent;
  double get _centerX => _left + _avatarSize / 2;
  double get _centerY => _topPad + _avatarSize / 2;

  @override
  Widget build(BuildContext context) {
    final post = widget.comment.post;
    final replies = widget.comment.replies;
    final visible = _showAll ? replies : replies.take(1).toList();

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Stack(
          children: [
            // Curved connector from the parent avatar into this reply.
            if (widget.parentX != null)
              Positioned.fill(
                child: CustomPaint(
                  painter: _ConnectorPainter(
                    parentX: widget.parentX!,
                    childLeft: _left,
                    centerY: _centerY,
                    color: AppColors.border,
                  ),
                ),
              ),

            // Vertical rail from this avatar down through its replies.
            if (visible.isNotEmpty)
              Positioned.fill(
                child: CustomPaint(
                  painter: _RailPainter(
                    x: _centerX,
                    fromY: _topPad + _avatarSize + 4,
                    color: AppColors.border,
                  ),
                ),
              ),

            Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Padding(
                  padding: EdgeInsets.fromLTRB(_left, _topPad, 16, 0),
                  child: Row(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      GestureDetector(
                        onTap: () => context.push('/user/${post.author.id}'),
                        child: UserAvatar(
                          uri: post.author.avatarUrl,
                          size: _avatarSize,
                        ),
                      ),
                      const SizedBox(width: avatarGap),
                      Expanded(child: _buildBody(context, post)),
                    ],
                  ),
                ),
                for (final reply in visible)
                  _CommentItem(
                    comment: reply,
                    onReply: widget.onReply,
                    depth: widget.depth + 1,
                    parentX: _centerX,
                  ),
              ],
            ),
          ],
        ),

        if (replies.length > 1)
          Padding(
            padding: EdgeInsets.only(
              left: _left + _avatarSize + avatarGap,
              top: 4,
              bottom: 8,
            ),
            child: GestureDetector(
              onTap: () => setState(() => _showAll = !_showAll),
              child: Text(
                _showAll ? 'See less' : 'See more',
                style: const TextStyle(
                  fontSize: 13,
                  fontWeight: FontWeight.w500,
                  color: AppColors.primary,
                ),
              ),
            ),
          ),

        if (_isReply) const SizedBox(height: 6),
        if (!_isReply) const Divider(height: 1),
      ],
    );
  }

  Widget _buildBody(BuildContext context, Post post) {
    final nameSize = _isReply ? 13.0 : 14.0;
    final metaSize = _isReply ? 12.0 : 13.0;
    final bodySize = _isReply ? 13.0 : 14.0;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Wrap(
          crossAxisAlignment: WrapCrossAlignment.center,
          spacing: 4,
          children: [
            Text(
              post.author.displayName,
              style: TextStyle(
                fontSize: nameSize,
                fontWeight: FontWeight.w500,
              ),
            ),
            if (post.author.isVerified)
              HugeIcon(
                icon: HugeIcons.strokeRoundedCheckmarkBadge01,
                size: _isReply ? 12 : 14,
                color: AppColors.primary,
              ),
            Text(
              '@${post.author.username} · ${_timeAgo(post.createdAt)}',
              style: TextStyle(
                fontSize: metaSize,
                color: AppColors.mutedForeground,
              ),
            ),
          ],
        ),
        const SizedBox(height: 4),
        Text(
          post.content ?? '',
          style: TextStyle(fontSize: bodySize, height: 1.45),
        ),
        const SizedBox(height: 8),
        Row(
          children: [
            _CommentAction(
              icon: HugeIcon(
                icon: HugeIcons.strokeRoundedAiChat01,
                color: AppColors.mutedForeground,
                size: _isReply ? 14 : 16,
              ),
              count: post.repliesCount,
              size: _isReply ? 14 : 16,
              onTap: () => widget.onReply(post.id, post.author.username),
            ),
            const SizedBox(width: 20),
            _CommentAction(
              icon: HugeIcon(
                icon: HugeIcons.strokeRoundedFavourite,
                size: _isReply ? 14 : 16,
                color: post.isLiked ? Colors.red : AppColors.mutedForeground,
              ),
              count: post.likesCount,
              size: _isReply ? 14 : 16,
              color: post.isLiked ? Colors.red : null,
              onTap: () {},
            ),
            const SizedBox(width: 20),
            _CommentAction(
              icon: HugeIcon(
                icon: HugeIcons.strokeRoundedShare01,
                color: AppColors.mutedForeground,
                size: _isReply ? 14 : 16,
              ),
              count: 0,
              size: _isReply ? 14 : 16,
              onTap: () {},
            ),
          ],
        ),
      ],
    );
  }

  String _timeAgo(DateTime dt) {
    final diff = DateTime.now().difference(dt);
    if (diff.inSeconds < 60) return 'now';
    if (diff.inMinutes < 60) return '${diff.inMinutes}m';
    if (diff.inHours < 24) return '${diff.inHours}h';
    return '${diff.inDays}d';
  }
}

class _CommentAction extends StatelessWidget {
  final Widget icon;
  final int count;
  final VoidCallback onTap;
  final double size;
  final Color? color;

  const _CommentAction({
    required this.icon,
    required this.count,
    required this.onTap,
    this.size = 16,
    this.color,
  });

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: Row(
        children: [
          icon,
          if (count > 0) ...[
            const SizedBox(width: 4),
            Text(
              '$count',
              style: TextStyle(
                fontSize: size * 0.75,
                color: color ?? AppColors.mutedForeground,
              ),
            ),
          ],
        ],
      ),
    );
  }
}

// ── Connector painters ────────────────────────────────────────────────────────

/// Solid vertical rail from [fromY] down to the bottom of its box.
class _RailPainter extends CustomPainter {
  final double x;
  final double fromY;
  final Color color;

  const _RailPainter({
    required this.x,
    required this.fromY,
    required this.color,
  });

  @override
  void paint(Canvas canvas, Size size) {
    if (fromY >= size.height) return;
    final paint = Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeWidth = connectorStrokeWidth
      ..strokeCap = StrokeCap.round;
    canvas.drawLine(Offset(x, fromY), Offset(x, size.height), paint);
  }

  @override
  bool shouldRepaint(covariant _RailPainter old) =>
      old.x != x || old.fromY != fromY || old.color != color;
}

/// Solid elbow from the parent rail into a reply, ending in an unfilled arrow.
class _ConnectorPainter extends CustomPainter {
  final double parentX;
  final double childLeft;
  final double centerY;
  final Color color;

  const _ConnectorPainter({
    required this.parentX,
    required this.childLeft,
    required this.centerY,
    required this.color,
  });

  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeWidth = connectorStrokeWidth
      ..strokeCap = StrokeCap.round
      ..strokeJoin = StrokeJoin.round;

    final tipX = childLeft - 3;
    final baseX = tipX - arrowLength;
    final r = math.min(connectorRadius, (baseX - parentX) / 2);

    final path = Path()
      ..moveTo(parentX, 0)
      ..lineTo(parentX, centerY - r)
      ..quadraticBezierTo(parentX, centerY, parentX + r, centerY)
      ..lineTo(baseX, centerY);
    canvas.drawPath(path, paint);

    final arrow = Path()
      ..moveTo(baseX, centerY - arrowHalfHeight)
      ..lineTo(tipX, centerY)
      ..lineTo(baseX, centerY + arrowHalfHeight);
    canvas.drawPath(arrow, paint);
  }

  @override
  bool shouldRepaint(covariant _ConnectorPainter old) =>
      old.parentX != parentX ||
      old.childLeft != childLeft ||
      old.centerY != centerY ||
      old.color != color;
}

// ── Comment Input ─────────────────────────────────────────────────────────────

class _CommentInput extends ConsumerWidget {
  final TextEditingController controller;
  final FocusNode focusNode;
  final bool isSubmitting;
  final VoidCallback onSend;
  final String? replyTargetUsername;

  const _CommentInput({
    required this.controller,
    required this.focusNode,
    required this.isSubmitting,
    required this.onSend,
    this.replyTargetUsername,
  });

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final me = ref.watch(currentUserProvider).value;

    return Container(
      padding: EdgeInsets.only(
        left: 14,
        right: 14,
        top: 10,
        bottom: MediaQuery.of(context).padding.bottom + 10,
      ),
      decoration: const BoxDecoration(
        color: AppColors.background,
        border: Border(top: BorderSide(color: AppColors.border, width: 0.5)),
      ),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.end,
        children: [
          UserAvatar(uri: me?.avatarUrl, size: 36),
          const SizedBox(width: 10),
          Expanded(
            child: TextField(
              controller: controller,
              focusNode: focusNode,
              decoration: InputDecoration(
                hintText: replyTargetUsername != null
                    ? 'Reply to @$replyTargetUsername…'
                    : 'Post your reply',
                border: InputBorder.none,
                enabledBorder: InputBorder.none,
                focusedBorder: InputBorder.none,
                filled: false,
                contentPadding: const EdgeInsets.symmetric(vertical: 8),
              ),
              maxLines: 5,
              minLines: 1,
              style: const TextStyle(fontSize: 15),
            ),
          ),
          const SizedBox(width: 10),
          if (isSubmitting)
            const Padding(
              padding: EdgeInsets.all(8.0),
              child: SizedBox(
                width: 20,
                height: 20,
                child: CircularProgressIndicator(strokeWidth: 2),
              ),
            )
          else
            ElevatedButton(
              onPressed: onSend,
              style: ElevatedButton.styleFrom(
                minimumSize: const Size(68, 36),
                padding: const EdgeInsets.symmetric(horizontal: 16),
              ),
              child: const Text('Reply'),
            ),
        ],
      ),
    );
  }
}

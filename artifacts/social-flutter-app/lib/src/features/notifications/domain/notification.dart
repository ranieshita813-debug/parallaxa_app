import 'package:json_annotation/json_annotation.dart';
import '../../feed/domain/post.dart';

part 'notification.g.dart';

@JsonSerializable()
class NotificationItem {
  final String id;
  final String type; // 'like', 'comment', 'follow', 'mention', 'reply', 'face_match'
  final UserSummary fromUser;
  final Post? post;
  final String? commentContent;
  final bool isRead;
  final DateTime createdAt;

  NotificationItem({
    required this.id,
    required this.type,
    required this.fromUser,
    this.post,
    this.commentContent,
    required this.isRead,
    required this.createdAt,
  });

  factory NotificationItem.fromJson(Map<String, dynamic> json) =>
      _$NotificationItemFromJson(json);
  Map<String, dynamic> toJson() => _$NotificationItemToJson(this);
}

/// v2 cursor-paginated page of notifications.
@JsonSerializable()
class NotificationPage {
  final List<NotificationItem> items;
  final String? nextCursor;
  final int size;
  final bool hasNext;
  final int totalElements;

  NotificationPage({
    required this.items,
    this.nextCursor,
    this.size = 20,
    this.hasNext = false,
    this.totalElements = 0,
  });

  factory NotificationPage.fromJson(Map<String, dynamic> json) =>
      _$NotificationPageFromJson(json);
  Map<String, dynamic> toJson() => _$NotificationPageToJson(this);
}

import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api_client.dart';
import '../domain/notification.dart';

final notificationRepositoryProvider = Provider<NotificationRepository>((ref) {
  return NotificationRepository(ref.watch(dioProvider));
});

class NotificationRepository {
  final Dio _dio;

  NotificationRepository(this._dio);

  /// Get cursor-paginated notifications — v2: GET /api/v2/notifications
  Future<NotificationPage> getNotifications({
    String? cursor,
    int limit = 20,
  }) async {
    final response = await _dio.get(
      'notifications',
      queryParameters: {'cursor': cursor, 'size': limit},
    );
    return NotificationPage.fromJson(response.data as Map<String, dynamic>);
  }

  /// Mark a single notification as read — v2: PUT /api/v2/notifications/{id}/read
  Future<void> markAsRead(String notificationId) async {
    await _dio.put('notifications/$notificationId/read');
  }

  /// Mark all notifications as read — v2: PUT /api/v2/notifications/read-all
  Future<int> markAllAsRead() async {
    final response = await _dio.put('notifications/read-all');
    return response.data['markedRead'] as int? ?? 0;
  }

  /// Get unread count — v2: GET /api/v2/notifications/unread-count
  Future<int> getUnreadCount() async {
    final response = await _dio.get('notifications/unread-count');
    // v2 envelope data: { "unreadCount": 5 }
    return response.data['unreadCount'] as int? ?? 0;
  }

  /// Delete a notification — v2: DELETE /api/v2/notifications/{id}
  Future<void> deleteNotification(String notificationId) async {
    await _dio.delete('notifications/$notificationId');
  }

  /// Blur face in a notification photo — v2: POST /api/v2/notifications/{id}/blur
  Future<void> blurFace(String notificationId) async {
    await _dio.post('notifications/$notificationId/blur');
  }

  /// Delete photo from a notification — v2: POST /api/v2/notifications/{id}/delete-photo
  Future<void> deletePhoto(String notificationId) async {
    await _dio.post('notifications/$notificationId/delete-photo');
  }
}

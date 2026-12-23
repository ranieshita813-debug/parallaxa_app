import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api_client.dart';
import '../domain/message.dart';

final messageRepositoryProvider = Provider<MessageRepository>((ref) {
  return MessageRepository(ref.watch(dioProvider));
});

class MessageRepository {
  final Dio _dio;

  MessageRepository(this._dio);

  /// List conversations — v2: GET /api/v2/messages/conversations
  Future<List<Conversation>> getConversations() async {
    final response = await _dio.get('messages/conversations');
    // response.data is unwrapped: List of conversation maps
    final data = response.data as List;
    return data
        .map((e) => Conversation.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  /// Get messages in a conversation — v2: GET /api/v2/messages/{conversationId}
  Future<MessagePage> getMessages(
    String conversationId, {
    String? cursor,
    int limit = 30,
  }) async {
    final response = await _dio.get(
      'messages/$conversationId',
      queryParameters: {'cursor': cursor, 'size': limit},
    );
    return MessagePage.fromJson(response.data as Map<String, dynamic>);
  }

  /// Send a message — v2: POST /api/v2/messages/{conversationId}
  Future<Message> sendMessage(
    String conversationId, {
    String? content,
    String? mediaUrl,
  }) async {
    final response = await _dio.post(
      'messages/$conversationId',
      data: {'content': content, 'mediaUrl': mediaUrl},
    );
    return Message.fromJson(response.data as Map<String, dynamic>);
  }

  /// Start a conversation — v2: POST /api/v2/messages/start/{userId}
  Future<Conversation> startConversation(String userId) async {
    final response = await _dio.post(
      'messages/start/$userId',
    );
    return Conversation.fromJson(response.data as Map<String, dynamic>);
  }

  /// Mark message as read — v2: PUT /api/v2/messages/{messageId}/read
  Future<void> markAsRead(String messageId) async {
    await _dio.put('messages/$messageId/read');
  }
}

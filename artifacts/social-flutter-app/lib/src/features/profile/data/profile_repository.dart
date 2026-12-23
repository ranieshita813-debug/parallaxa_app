import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api_client.dart';
import '../../auth/domain/user.dart';
import '../../feed/domain/post.dart';

final profileRepositoryProvider = Provider<ProfileRepository>((ref) {
  return ProfileRepository(ref.watch(dioProvider));
});

class ProfileRepository {
  final Dio _dio;

  ProfileRepository(this._dio);

  /// Get user profile — v2: GET /api/v2/users/{userId}
  /// If userId is 'me', returns the authenticated user's profile.
  Future<User> getUserProfile(String userId) async {
    final path = userId == 'me' ? 'users/me' : 'users/$userId';
    final response = await _dio.get(path);
    return User.fromJson(response.data as Map<String, dynamic>);
  }

  /// Get cursor-paginated user posts — v2: GET /api/v2/users/{userId}/posts
  Future<PostPage> getUserPosts(
    String userId, {
    String? cursor,
    int limit = 20,
  }) async {
    final response = await _dio.get(
      'users/$userId/posts',
      queryParameters: {'cursor': cursor, 'size': limit},
    );
    return PostPage.fromJson(response.data as Map<String, dynamic>);
  }

  /// Follow user — v2: POST /api/v2/users/{userId}/follow
  Future<void> followUser(String userId) async {
    await _dio.post('users/$userId/follow');
  }

  /// Unfollow user — v2: DELETE /api/v2/users/{userId}/follow
  Future<void> unfollowUser(String userId) async {
    await _dio.delete('users/$userId/follow');
  }

  /// Update profile — v2: PUT /api/v2/users/me
  Future<User> updateProfile({
    String? displayName,
    String? bio,
    String? website,
    String? avatarUrl,
    String? coverUrl,
    bool? isPrivate,
  }) async {
    final response = await _dio.put(
      'users/me',
      data: {
        'displayName': displayName,
        'bio': bio,
        'website': website,
        'avatarUrl': avatarUrl,
        'coverUrl': coverUrl,
        'isPrivate': isPrivate,
      },
    );
    return User.fromJson(response.data as Map<String, dynamic>);
  }
}

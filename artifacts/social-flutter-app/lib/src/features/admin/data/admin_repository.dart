import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api_client.dart';
import '../../auth/domain/user.dart';

final adminRepositoryProvider = Provider<AdminRepository>((ref) {
  return AdminRepository(ref.watch(dioProvider));
});

final adminStatsProvider = FutureProvider<AdminStats>((ref) async {
  return ref.watch(adminRepositoryProvider).getStats();
});

final adminUsersProvider = FutureProvider<List<User>>((ref) async {
  return ref.watch(adminRepositoryProvider).getUsers();
});

class AdminStats {
  final int totalUsers;
  final int totalPosts;
  final int totalStories;

  AdminStats({
    required this.totalUsers,
    required this.totalPosts,
    required this.totalStories,
  });

  factory AdminStats.fromJson(Map<String, dynamic> json) {
    return AdminStats(
      totalUsers: json['totalUsers'] as int? ?? 0,
      totalPosts: json['totalPosts'] as int? ?? 0,
      totalStories: json['totalStories'] as int? ?? 0,
    );
  }
}

class AdminRepository {
  final Dio _dio;

  AdminRepository(this._dio);

  /// Freeze user — v2: POST /api/v2/admin/users/{userId}/freeze
  Future<void> freezeUser(String userId) async {
    await _dio.post('admin/users/$userId/freeze');
  }

  /// Unfreeze user — v2: POST /api/v2/admin/users/{userId}/unfreeze
  Future<void> unfreezeUser(String userId) async {
    await _dio.post('admin/users/$userId/unfreeze');
  }

  /// Approve verification — v2: POST /api/v2/admin/users/{userId}/approve-verification
  Future<void> approveVerification(String userId) async {
    await _dio.post('admin/users/$userId/approve-verification');
  }

  /// Delete post — v2: DELETE /api/v2/admin/posts/{postId}
  Future<void> deletePost(String postId) async {
    await _dio.delete('admin/posts/$postId');
  }

  /// Get platform stats — v2: GET /api/v2/admin/stats
  Future<AdminStats> getStats() async {
    final response = await _dio.get('admin/stats');
    return AdminStats.fromJson(response.data as Map<String, dynamic>);
  }

  /// Get all users — v2: GET /api/v2/admin/users
  Future<List<User>> getUsers() async {
    final response = await _dio.get('admin/users');
    final data = response.data['items'] as List? ?? response.data as List;
    return data.map((u) => User.fromJson(u as Map<String, dynamic>)).toList();
  }

  /// Verify user — v2: POST /api/v2/admin/users/{userId}/approve-verification
  Future<void> verifyUser(String userId) async {
    await _dio.post('admin/users/$userId/approve-verification');
  }
}

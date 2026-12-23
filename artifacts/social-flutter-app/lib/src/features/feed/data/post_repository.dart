import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api_client.dart';
import '../domain/post.dart';

final postRepositoryProvider = Provider<PostRepository>((ref) {
  return PostRepository(ref.watch(dioProvider));
});

final publicFeedProvider = FutureProvider<List<Post>>((ref) async {
  final page = await ref.watch(postRepositoryProvider).getFeed();
  return page.items;
});

final followingFeedProvider = FutureProvider<List<Post>>((ref) async {
  final page = await ref.watch(postRepositoryProvider).getFollowingFeed();
  return page.items;
});

final trendingFeedProvider = FutureProvider<List<Post>>((ref) async {
  final page = await ref.watch(postRepositoryProvider).getExplorePosts();
  return page.items;
});

class PostRepository {
  final Dio _dio;

  PostRepository(this._dio);

  /// Get cursor-paginated feed — v2 returns { items, nextCursor, size, hasNext, totalElements }
  Future<PostPage> getFeed({String? cursor, int limit = 20}) async {
    final response = await _dio.get(
      'posts',
      queryParameters: {'cursor': cursor, 'size': limit},
    );
    return PostPage.fromJson(response.data as Map<String, dynamic>);
  }

  Future<PostPage> getFollowingFeed({String? cursor, int limit = 20}) async {
    try {
      final response = await _dio.get(
        'posts/following',
        queryParameters: {'cursor': cursor, 'size': limit},
      );
      return PostPage.fromJson(response.data as Map<String, dynamic>);
    } catch (_) {
      return PostPage(items: const [], nextCursor: null);
    }
  }

  /// Create post — multipart form data.
  Future<Post> createPost({
    String? content,
    String? imageUrl,
    String? videoUrl,
    String? location,
    List<String>? hashtags,
    String? parentPostId,
  }) async {
    final response = await _dio.post(
      'posts',
      data: {
        'content': content,
        'imageUrl': imageUrl,
        'videoUrl': videoUrl,
        'location': location,
        'hashtags': hashtags,
        'parentPostId': parentPostId,
      },
    );
    return Post.fromJson(response.data as Map<String, dynamic>);
  }

  Future<PostPage> getExplorePosts({String? cursor, int limit = 20}) async {
    final response = await _dio.get(
      'posts/explore',
      queryParameters: {'cursor': cursor, 'size': limit},
    );
    return PostPage.fromJson(response.data as Map<String, dynamic>);
  }

  Future<Post> getPost(String postId) async {
    final response = await _dio.get('posts/$postId');
    return Post.fromJson(response.data as Map<String, dynamic>);
  }

  Future<void> likePost(String postId) async {
    await _dio.post('posts/$postId/like');
  }

  Future<void> unlikePost(String postId) async {
    await _dio.delete('posts/$postId/like');
  }

  Future<void> deletePost(String postId) async {
    await _dio.delete('posts/$postId');
  }

  Future<PostPage> getPostReplies(String postId) async {
    final response = await _dio.get(
      'posts/$postId/replies',
      queryParameters: {'size': 20},
    );
    return PostPage.fromJson(response.data as Map<String, dynamic>);
  }

  Future<void> repostPost(String postId, {String? content}) async {
    await _dio.post(
      'posts/$postId/repost',
      data: content != null && content.isNotEmpty ? {'content': content} : null,
    );
  }
}

final postDetailProvider = FutureProvider.family<Post, String>((ref, id) {
  return ref.watch(postRepositoryProvider).getPost(id);
});

final postRepliesProvider = FutureProvider.family<PostPage, String>((ref, id) {
  return ref.watch(postRepositoryProvider).getPostReplies(id);
});

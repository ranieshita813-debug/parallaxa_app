import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api_client.dart';
import '../domain/search.dart';
import '../../feed/domain/post.dart';

final searchRepositoryProvider = Provider<SearchRepository>((ref) {
  return SearchRepository(ref.watch(dioProvider));
});

class SearchRepository {
  final Dio _dio;

  SearchRepository(this._dio);

  /// Search — v2: GET /api/v2/search?q=...&type=...
  Future<SearchResults> search(String query, {String type = 'all'}) async {
    final response = await _dio.get(
      'search',
      queryParameters: {'q': query, 'type': type},
    );
    return SearchResults.fromJson(response.data as Map<String, dynamic>);
  }

  /// Get explore posts — v2: GET /api/v2/posts/explore
  Future<PostPage> getExplorePosts({String? cursor, int limit = 20}) async {
    final response = await _dio.get(
      'posts/explore',
      queryParameters: {'cursor': cursor, 'size': limit},
    );
    return PostPage.fromJson(response.data as Map<String, dynamic>);
  }
}

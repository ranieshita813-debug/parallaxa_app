import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'storage_service.dart';
import '../features/auth/data/auth_provider.dart';

/// API version used by the Flutter client.
/// Keep in sync with the backend [ApiVersion] enum.
const String apiVersion = 'v2';

class AppConfig {
  static const String appName = 'Parallaxa';
  static const String baseUrl = String.fromEnvironment(
    'API_BASE_URL',
    defaultValue: 'https://parallaxa-backend.onrender.com/api/$apiVersion/',
  );
}

/// Standard API response envelope returned by the backend.
///
/// Matches the Java [ApiResponse] class:
/// { success, code, message, timestamp, path, version, data, pagination }
class ApiEnvelope<T> {
  final bool success;
  final int code;
  final String message;
  final String timestamp;
  final String? path;
  final String? version;
  final T? data;

  ApiEnvelope({
    required this.success,
    required this.code,
    required this.message,
    required this.timestamp,
    this.path,
    this.version,
    this.data,
  });

  factory ApiEnvelope.fromJson(Map<String, dynamic> json, T Function(dynamic) dataFromJson) {
    return ApiEnvelope<T>(
      success: json['success'] as bool,
      code: json['code'] as int,
      message: json['message'] as String,
      timestamp: json['timestamp'] as String,
      path: json['path'] as String?,
      version: json['version'] as String?,
      data: json['data'] != null ? dataFromJson(json['data']) : null,
    );
  }
}

/// Custom Dio exception for API errors returned in the envelope.
class ApiErrorException implements Exception {
  final int statusCode;
  final String message;
  final String? errorCode;
  final String? requestId;

  ApiErrorException({
    required this.statusCode,
    required this.message,
    this.errorCode,
    this.requestId,
  });

  @override
  String toString() => 'ApiErrorException(statusCode: $statusCode, message: $message)';
}

final storageServiceProvider = Provider<StorageService>((ref) {
  throw UnimplementedError('StorageService must be initialized in main()');
});

final dioProvider = Provider<Dio>((ref) {
  final storageService = ref.watch(storageServiceProvider);

  final dio = Dio(
    BaseOptions(
      baseUrl: AppConfig.baseUrl,
      connectTimeout: const Duration(seconds: 15),
      receiveTimeout: const Duration(seconds: 15),
      headers: {
        'API-Version': apiVersion,
        'Accept': 'application/json',
      },
    ),
  );

  // ── Request interceptor: attach Bearer token ──────────────────────────
  dio.interceptors.add(
    InterceptorsWrapper(
      onRequest: (options, handler) async {
        final token = await storageService.getAuthToken();
        // ignore: unnecessary_null_comparison
        if (token != null) {
          options.headers['Authorization'] = 'Bearer $token';
        }
        return handler.next(options);
      },
      // ── Response interceptor: unwrap ApiResponse envelope ─────────────
      onResponse: (response, handler) async {
        try {
          final data = response.data;
          if (data is Map<String, dynamic> && data.containsKey('success')) {
            final envelope = ApiEnvelope.fromJson(
              data,
              (v) => v as Map<String, dynamic>,
            );

            if (!envelope.success) {
              // Error envelope — throw so catch blocks can handle it
              return handler.reject(
                DioException(
                  requestOptions: response.requestOptions,
                  response: response,
                  error: ApiErrorException(
                    statusCode: envelope.code,
                    message: envelope.message,
                    errorCode: envelope.data != null
                        ? (envelope.data as Map).containsKey('errorCode')
                            ? (envelope.data as Map)['errorCode']
                            : null
                        : null,
                  ),
                ),
              );
            }

            // Success envelope — unwrap the inner data
            response = Response(
              requestOptions: response.requestOptions,
              statusCode: response.statusCode,
              statusMessage: response.statusMessage,
              data: envelope.data,
              extra: response.extra,
              headers: response.headers,
              isRedirect: response.isRedirect,
              persisted: response.persisted,
            );
          }
        } catch (e) {
          // If unwrapping fails, pass through the raw response
        }
        return handler.next(response);
      },
      // ── Error interceptor: extract message from error envelope ────────
      onError: (DioException e, handler) async {
        // If the server returned an error envelope, extract the message
        if (e.response != null &&
            e.response?.data is Map<String, dynamic>) {
          final raw = e.response!.data as Map<String, dynamic>;
          if (raw.containsKey('success') && !raw['success']) {
            return handler.reject(
              DioException(
                requestOptions: e.requestOptions,
                response: e.response,
                error: ApiErrorException(
                  statusCode: raw['code'] ?? e.response?.statusCode ?? 500,
                  message: raw['message'] ?? 'Request failed',
                  errorCode: raw.containsKey('data') &&
                          raw['data'] is Map
                      ? (raw['data'] as Map)['errorCode']
                      : null,
                ),
              ),
            );
          }
        }

        // 401 — clear auth and let the UI handle redirect
        if (e.response?.statusCode == 401) {
          await storageService.clearAll();
          ref.read(authStateProvider.notifier).clearAuth();
        }

        return handler.next(e);
      },
    ),
  );

  return dio;
});

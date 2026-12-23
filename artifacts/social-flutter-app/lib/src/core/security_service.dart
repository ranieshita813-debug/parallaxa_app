class SecurityService {
  SecurityService._();

  /// Enforces HTTPS for all production API requests.
  static bool isSecureUrl(String url) {
    final uri = Uri.tryParse(url);
    if (uri == null) return false;
    if (uri.host == 'localhost' || uri.host == '127.0.0.1') return true;
    return uri.scheme == 'https';
  }

  /// Strips control characters and trims excessive whitespace from user input.
  static String sanitizeInput(String input, {int maxLength = 2000}) {
    final cleaned = input.replaceAll(RegExp(r'[\x00-\x08\x0B\x0C\x0E-\x1F\x7F]'), '').trim();
    if (cleaned.length <= maxLength) return cleaned;
    return cleaned.substring(0, maxLength);
  }

  /// Builds standard authenticated JSON headers.
  static Map<String, String> authHeaders(String? token, {String? apiKey}) {
    final headers = <String, String>{
      'Content-Type': 'application/json',
      'Accept': 'application/json',
    };
    if (token != null && token.isNotEmpty) {
      headers['Authorization'] = 'Bearer $token';
    }
    if (apiKey != null && apiKey.isNotEmpty) {
      headers['X-API-Key'] = apiKey;
    }
    return headers;
  }
}

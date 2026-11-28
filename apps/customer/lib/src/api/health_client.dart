import 'dart:convert';

import 'package:http/http.dart' as http;

/// Whether the API answered its health check.
enum ApiStatus {
  /// The API reported `UP`.
  up,

  /// The API was unreachable, slow or not healthy.
  down,
}

/// Checks the API's actuator health endpoint.
class HealthClient {
  /// Creates a client for the API at [baseUrl].
  HealthClient({required this.baseUrl, http.Client? httpClient}) : _http = httpClient ?? http.Client();

  /// Requests taking longer than this count as [ApiStatus.down].
  static const timeout = Duration(seconds: 3);

  /// Base URL of the API.
  final String baseUrl;

  final http.Client _http;

  /// Returns [ApiStatus.up] only when the API reports `UP`; any failure is [ApiStatus.down].
  Future<ApiStatus> fetchStatus() async {
    try {
      final response = await _http.get(Uri.parse('$baseUrl/actuator/health')).timeout(timeout);
      if (response.statusCode != 200) {
        return ApiStatus.down;
      }
      final body = jsonDecode(response.body) as Map<String, dynamic>;
      return body['status'] == 'UP' ? ApiStatus.up : ApiStatus.down;
    } on Exception {
      return ApiStatus.down;
    }
  }
}

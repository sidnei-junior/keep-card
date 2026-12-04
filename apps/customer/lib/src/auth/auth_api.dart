import 'dart:convert';

import 'package:http/http.dart' as http;

import 'session.dart';

/// Why an authentication call failed.
enum AuthError {
  /// Wrong email or password.
  invalidCredentials,

  /// The email already has an account.
  emailAlreadyRegistered,

  /// The token is missing, expired or its account no longer exists.
  unauthorized,

  /// The API rejected the data sent.
  invalidData,

  /// Google sign-in failed or is not configured on the API.
  googleFailed,

  /// The API could not be reached or answered unexpectedly.
  unavailable,
}

/// Thrown by [AuthApi] calls.
class AuthException implements Exception {
  /// Creates the exception.
  const AuthException(this.error);

  /// What went wrong.
  final AuthError error;

  @override
  String toString() => 'AuthException($error)';
}

/// Calls the API's `/api/auth` endpoints.
class AuthApi {
  /// Creates a client for the API at [baseUrl].
  AuthApi({required this.baseUrl, http.Client? httpClient}) : _http = httpClient ?? http.Client();

  /// Requests taking longer than this fail with [AuthError.unavailable].
  static const timeout = Duration(seconds: 10);

  /// Base URL of the API.
  final String baseUrl;

  final http.Client _http;

  /// Creates a customer account and returns its session; [phone] is optional and sent as typed.
  Future<Session> signUp({required String name, required String email, required String password, String? phone}) async {
    final body = await _send(
      () => _http.post(
        Uri.parse('$baseUrl/api/auth/signup'),
        headers: const {'Content-Type': 'application/json'},
        body: jsonEncode({
          'name': name,
          'email': email,
          'password': password,
          if (phone != null && phone.isNotEmpty) 'phone': phone,
        }),
      ),
    );
    return Session.fromAuthResponse(body);
  }

  /// Logs in with email and password.
  Future<Session> logIn({required String email, required String password}) async {
    final body = await _send(
      () => _http.post(
        Uri.parse('$baseUrl/api/auth/login'),
        headers: const {'Content-Type': 'application/json'},
        body: jsonEncode({'email': email, 'password': password}),
      ),
    );
    return Session.fromAuthResponse(body);
  }

  /// Exchanges a Google ID token for a keep-card session, creating the account on first use.
  Future<Session> signInWithGoogle(String idToken) async {
    final body = await _send(
      () => _http.post(
        Uri.parse('$baseUrl/api/auth/google'),
        headers: const {'Content-Type': 'application/json'},
        body: jsonEncode({'idToken': idToken}),
      ),
    );
    return Session.fromAuthResponse(body);
  }

  /// Checks that [session] is still valid and returns it with the current account data.
  Future<Session> refreshAccount(Session session) async {
    final body = await _send(
      () => _http.get(Uri.parse('$baseUrl/api/auth/me'), headers: {'Authorization': 'Bearer ${session.accessToken}'}),
    );
    return session.withAccount(name: body['name'] as String, email: body['email'] as String);
  }

  Future<Map<String, dynamic>> _send(Future<http.Response> Function() request) async {
    final http.Response response;
    try {
      response = await request().timeout(timeout);
    } on Exception {
      throw const AuthException(AuthError.unavailable);
    }
    if (response.statusCode >= 200 && response.statusCode < 300) {
      return jsonDecode(response.body) as Map<String, dynamic>;
    }
    throw AuthException(_errorFor(response));
  }

  static AuthError _errorFor(http.Response response) {
    final code = _problemCode(response.body);
    return switch ((response.statusCode, code)) {
      (409, _) => AuthError.emailAlreadyRegistered,
      (401, 'invalid-credentials') => AuthError.invalidCredentials,
      (401, 'invalid-google-token') => AuthError.googleFailed,
      (503, 'google-sign-in-disabled') => AuthError.googleFailed,
      (401, _) => AuthError.unauthorized,
      (400, _) => AuthError.invalidData,
      _ => AuthError.unavailable,
    };
  }

  static String? _problemCode(String body) {
    try {
      final json = jsonDecode(body);
      return json is Map<String, dynamic> ? json['code'] as String? : null;
    } on FormatException {
      return null;
    }
  }
}

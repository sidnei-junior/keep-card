import 'dart:convert';

import 'package:flutter_secure_storage/flutter_secure_storage.dart';

import 'session.dart';

/// Keeps the session between app launches.
abstract interface class SessionStore {
  /// Returns the saved session, if any.
  Future<Session?> read();

  /// Saves [session], replacing any previous one.
  Future<void> write(Session session);

  /// Removes the saved session.
  Future<void> clear();
}

/// [SessionStore] backed by the platform's secure storage (Keystore on Android, encrypted storage on web).
class SecureSessionStore implements SessionStore {
  /// Creates the store.
  SecureSessionStore([FlutterSecureStorage storage = const FlutterSecureStorage()]) : _storage = storage;

  static const _key = 'keepcard.session';

  final FlutterSecureStorage _storage;

  @override
  Future<Session?> read() async {
    final raw = await _storage.read(key: _key);
    if (raw == null) {
      return null;
    }
    final json = jsonDecode(raw) as Map<String, dynamic>;
    return Session(
      accessToken: json['accessToken'] as String,
      expiresAt: DateTime.parse(json['expiresAt'] as String),
      name: json['name'] as String,
      email: json['email'] as String,
    );
  }

  @override
  Future<void> write(Session session) => _storage.write(
    key: _key,
    value: jsonEncode({
      'accessToken': session.accessToken,
      'expiresAt': session.expiresAt.toIso8601String(),
      'name': session.name,
      'email': session.email,
    }),
  );

  @override
  Future<void> clear() => _storage.delete(key: _key);
}

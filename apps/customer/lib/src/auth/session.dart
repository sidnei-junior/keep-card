/// An authenticated account: its access token and who it belongs to.
class Session {
  /// Creates a session.
  const Session({required this.accessToken, required this.expiresAt, required this.name, required this.email});

  /// Reads a session from the API's auth response (`accessToken`, `expiresAt`, `account`).
  factory Session.fromAuthResponse(Map<String, dynamic> json) {
    final account = json['account'] as Map<String, dynamic>;
    return Session(
      accessToken: json['accessToken'] as String,
      expiresAt: DateTime.parse(json['expiresAt'] as String),
      name: account['name'] as String,
      email: account['email'] as String,
    );
  }

  /// Bearer token for the `Authorization` header.
  final String accessToken;

  /// When the token stops being accepted.
  final DateTime expiresAt;

  /// Display name of the account.
  final String name;

  /// Email of the account.
  final String email;

  /// Whether the token is past its expiry at [now].
  bool isExpiredAt(DateTime now) => !now.isBefore(expiresAt);

  /// Returns a copy with another [name] and [email], keeping the token.
  Session withAccount({required String name, required String email}) =>
      Session(accessToken: accessToken, expiresAt: expiresAt, name: name, email: email);
}

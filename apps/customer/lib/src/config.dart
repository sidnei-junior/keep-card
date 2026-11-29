/// Build-time settings, passed with `--dart-define`.
class AppConfig {
  /// Creates a configuration pointing at [apiBaseUrl].
  const AppConfig({required this.apiBaseUrl, this.googleWebClientId = ''});

  /// Reads `API_BASE_URL` (falling back to [defaultApiBaseUrl]) and `GOOGLE_WEB_CLIENT_ID`.
  factory AppConfig.fromEnvironment() => const AppConfig(
    apiBaseUrl: String.fromEnvironment('API_BASE_URL', defaultValue: defaultApiBaseUrl),
    googleWebClientId: String.fromEnvironment('GOOGLE_WEB_CLIENT_ID'),
  );

  /// API used when `API_BASE_URL` is not defined.
  static const defaultApiBaseUrl = 'http://localhost:8080';

  /// Base URL of the keep-card API, without a trailing slash.
  final String apiBaseUrl;

  /// OAuth web client id for Google sign-in; empty hides the Google button. Android uses it as the server client
  /// id, so the ID tokens it gets are valid for the API too.
  final String googleWebClientId;
}

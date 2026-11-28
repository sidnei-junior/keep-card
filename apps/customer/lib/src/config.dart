/// Build-time settings, passed with `--dart-define`.
class AppConfig {
  /// Creates a configuration pointing at [apiBaseUrl].
  const AppConfig({required this.apiBaseUrl});

  /// Reads `API_BASE_URL`, falling back to [defaultApiBaseUrl].
  factory AppConfig.fromEnvironment() =>
      const AppConfig(apiBaseUrl: String.fromEnvironment('API_BASE_URL', defaultValue: defaultApiBaseUrl));

  /// API used when `API_BASE_URL` is not defined.
  static const defaultApiBaseUrl = 'http://localhost:8080';

  /// Base URL of the keep-card API, without a trailing slash.
  final String apiBaseUrl;
}

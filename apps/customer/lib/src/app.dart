import 'package:material_ui/material_ui.dart';

import 'api/health_client.dart';
import 'config.dart';
import 'home/home_screen.dart';
import 'theme/theme.dart';

/// Root widget of the keep-card customer app.
class KeepCardApp extends StatelessWidget {
  /// Creates the app; [healthClient] defaults to one built from [config].
  KeepCardApp({super.key, required this.config, HealthClient? healthClient})
    : healthClient = healthClient ?? HealthClient(baseUrl: config.apiBaseUrl);

  /// Build-time settings.
  final AppConfig config;

  /// Client used by the home screen to show the API status.
  final HealthClient healthClient;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'keep·card',
      debugShowCheckedModeBanner: false,
      theme: keepCardTheme(),
      home: HomeScreen(loadStatus: healthClient.fetchStatus),
    );
  }
}

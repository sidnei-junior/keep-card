import 'dart:async';

import 'package:material_ui/material_ui.dart';

import 'api/health_client.dart';
import 'auth/auth_api.dart';
import 'auth/auth_controller.dart';
import 'auth/login_screen.dart';
import 'auth/session_store.dart';
import 'config.dart';
import 'home/home_screen.dart';
import 'theme/theme.dart';

/// Root widget of the keep-card customer app.
class KeepCardApp extends StatefulWidget {
  /// Creates the app; the optional collaborators default to real implementations built from [config].
  const KeepCardApp({super.key, required this.config, this.healthClient, this.authApi, this.sessionStore});

  /// Build-time settings.
  final AppConfig config;

  /// Checks the API status shown on the login screen.
  final HealthClient? healthClient;

  /// Authentication API client.
  final AuthApi? authApi;

  /// Where the session is kept between launches.
  final SessionStore? sessionStore;

  @override
  State<KeepCardApp> createState() => _KeepCardAppState();
}

class _KeepCardAppState extends State<KeepCardApp> {
  late final HealthClient _health = widget.healthClient ?? HealthClient(baseUrl: widget.config.apiBaseUrl);
  late final AuthController _auth = AuthController(
    api: widget.authApi ?? AuthApi(baseUrl: widget.config.apiBaseUrl),
    store: widget.sessionStore ?? SecureSessionStore(),
  );

  @override
  void initState() {
    super.initState();
    unawaited(_auth.restore());
  }

  @override
  void dispose() {
    _auth.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'keep·card',
      debugShowCheckedModeBanner: false,
      theme: keepCardTheme(),
      home: ListenableBuilder(
        listenable: _auth,
        builder: (context, _) => switch (_auth.status) {
          AuthStatus.restoring => const Scaffold(body: Center(child: CircularProgressIndicator())),
          AuthStatus.signedOut => LoginScreen(controller: _auth, loadStatus: _health.fetchStatus),
          AuthStatus.signedIn => HomeScreen(name: _auth.session!.name, onLogOut: _auth.logOut),
        },
      ),
    );
  }
}

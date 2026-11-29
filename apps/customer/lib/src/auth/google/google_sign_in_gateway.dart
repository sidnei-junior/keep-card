import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:google_sign_in/google_sign_in.dart';
import 'package:material_ui/material_ui.dart';

import 'web_button.dart' as web;

/// Gets Google ID tokens from the platform's Google sign-in.
abstract interface class GoogleSignInGateway {
  /// Whether Google sign-in is configured for this platform.
  bool get isAvailable;

  /// ID tokens of successful Google sign-ins, to be exchanged for a keep-card session.
  Stream<String> get idTokens;

  /// The button that starts the Google sign-in.
  Widget buildButton();

  /// Forgets the Google account so the next sign-in can pick another one.
  Future<void> signOut();
}

/// [GoogleSignInGateway] that is never available, used when no client id is configured.
class DisabledGoogleSignIn implements GoogleSignInGateway {
  /// Creates the gateway.
  const DisabledGoogleSignIn();

  @override
  bool get isAvailable => false;

  @override
  Stream<String> get idTokens => const Stream.empty();

  @override
  Widget buildButton() => const SizedBox.shrink();

  @override
  Future<void> signOut() async {}
}

/// [GoogleSignInGateway] backed by the `google_sign_in` plugin: the Google-rendered button on web, and an app
/// button calling `authenticate` on Android.
class PluginGoogleSignIn implements GoogleSignInGateway {
  /// Creates the gateway; [webClientId] is used on web and [serverClientId] (the web client id too) on Android.
  PluginGoogleSignIn({required this.webClientId, required this.serverClientId});

  /// OAuth client id of the web app.
  final String webClientId;

  /// OAuth client id the Android app requests ID tokens for.
  final String serverClientId;

  final _signIn = GoogleSignIn.instance;
  Future<void>? _initialized;

  Future<void> _initialize() => _initialized ??= _signIn.initialize(
    clientId: kIsWeb ? webClientId : null,
    serverClientId: kIsWeb ? null : serverClientId,
  );

  @override
  bool get isAvailable => (kIsWeb ? webClientId : serverClientId).isNotEmpty;

  @override
  Stream<String> get idTokens async* {
    await _initialize();
    await for (final event in _signIn.authenticationEvents) {
      if (event case GoogleSignInAuthenticationEventSignIn(:final user)) {
        final idToken = user.authentication.idToken;
        if (idToken != null) {
          yield idToken;
        }
      }
    }
  }

  @override
  Widget buildButton() {
    if (kIsWeb) {
      return FutureBuilder<void>(
        future: _initialize(),
        builder: (context, snapshot) =>
            snapshot.connectionState == ConnectionState.done ? web.renderButton() : const SizedBox(height: 44),
      );
    }
    return OutlinedButton(
      onPressed: () async {
        await _initialize();
        try {
          await _signIn.authenticate();
        } on GoogleSignInException {
          return;
        }
      },
      style: OutlinedButton.styleFrom(minimumSize: const Size.fromHeight(44), shape: const StadiumBorder()),
      child: const Text('Entrar com Google'),
    );
  }

  @override
  Future<void> signOut() async {
    await _initialize();
    await _signIn.signOut();
  }
}

import 'dart:async';

import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import '../auth_api.dart';
import '../auth_controller.dart';
import '../auth_messages.dart';
import 'google_sign_in_gateway.dart';

/// "ou" divider plus the Google button; exchanges each Google ID token for a keep-card session. Renders nothing
/// when Google sign-in is not configured.
class GoogleSignInSection extends StatefulWidget {
  /// Creates the section.
  const GoogleSignInSection({super.key, required this.gateway, required this.controller});

  /// Source of Google ID tokens.
  final GoogleSignInGateway gateway;

  /// Turns ID tokens into a session.
  final AuthController controller;

  @override
  State<GoogleSignInSection> createState() => _GoogleSignInSectionState();
}

class _GoogleSignInSectionState extends State<GoogleSignInSection> {
  StreamSubscription<String>? _subscription;
  String? _error;

  @override
  void initState() {
    super.initState();
    if (widget.gateway.isAvailable) {
      _subscription = widget.gateway.idTokens.listen(_signIn);
    }
  }

  @override
  void dispose() {
    unawaited(_subscription?.cancel());
    super.dispose();
  }

  Future<void> _signIn(String idToken) async {
    setState(() => _error = null);
    try {
      await widget.controller.signInWithGoogle(idToken);
    } on AuthException catch (exception) {
      if (mounted) {
        setState(() => _error = authErrorMessage(exception.error));
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    if (!widget.gateway.isAvailable) {
      return const SizedBox.shrink();
    }
    final textTheme = Theme.of(context).textTheme;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Row(
          children: [
            const Expanded(child: Divider(color: KeepCardColors.line)),
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 12),
              child: Text('ou', style: textTheme.bodyMedium?.copyWith(color: KeepCardColors.inkMuted)),
            ),
            const Expanded(child: Divider(color: KeepCardColors.line)),
          ],
        ),
        const SizedBox(height: 12),
        Center(child: widget.gateway.buildButton()),
        if (_error != null) ...[
          const SizedBox(height: 12),
          Semantics(
            liveRegion: true,
            child: Text(_error!, style: textTheme.bodyMedium?.copyWith(color: KeepCardColors.alert)),
          ),
        ],
      ],
    );
  }
}

import 'package:material_ui/material_ui.dart';

import '../api/health_client.dart';
import '../home/home_screen.dart';
import 'auth_controller.dart';
import 'auth_form.dart';
import 'auth_messages.dart';
import 'google/google_sign_in_gateway.dart';
import 'google/google_sign_in_section.dart';
import 'signup_screen.dart';

/// Login with email and password, with a link to create an account.
class LoginScreen extends StatefulWidget {
  /// Creates the screen.
  const LoginScreen({
    super.key,
    required this.controller,
    required this.loadStatus,
    this.google = const DisabledGoogleSignIn(),
  });

  /// Runs the login.
  final AuthController controller;

  /// Loads the API status shown at the bottom.
  final Future<ApiStatus> Function() loadStatus;

  /// Google sign-in, hidden when not available.
  final GoogleSignInGateway google;

  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _email = TextEditingController();
  final _password = TextEditingController();
  late final Future<ApiStatus> _status = widget.loadStatus();

  @override
  void dispose() {
    _email.dispose();
    _password.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return AuthForm(
      title: 'Entrar',
      subtitle: 'Veja seus carimbos e prêmios.',
      submitLabel: 'Entrar',
      onSubmit: () => widget.controller.logIn(email: _email.text.trim(), password: _password.text),
      fields: [
        TextFormField(
          controller: _email,
          decoration: const InputDecoration(labelText: 'E-mail'),
          keyboardType: TextInputType.emailAddress,
          autofillHints: const [AutofillHints.email],
          validator: validateEmail,
        ),
        TextFormField(
          controller: _password,
          decoration: const InputDecoration(labelText: 'Senha'),
          obscureText: true,
          autofillHints: const [AutofillHints.password],
          validator: validateRequiredPassword,
        ),
      ],
      footer: [
        GoogleSignInSection(gateway: widget.google, controller: widget.controller),
        const SizedBox(height: 12),
        TextButton(
          onPressed: () =>
              Navigator.of(context)
                  .push(MaterialPageRoute<void>(builder: (_) => SignUpScreen(controller: widget.controller))),
          child: const Text('Ainda não tem conta? Criar conta'),
        ),
        const SizedBox(height: 16),
        FutureBuilder<ApiStatus>(
          future: _status,
          builder: (context, snapshot) => Center(child: ApiStatusBadge(status: snapshot.data)),
        ),
      ],
    );
  }
}

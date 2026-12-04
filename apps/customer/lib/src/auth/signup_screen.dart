import 'package:material_ui/material_ui.dart';

import 'auth_controller.dart';
import 'auth_form.dart';
import 'auth_messages.dart';

/// Creates a customer account with name, email, password and an optional phone.
class SignUpScreen extends StatefulWidget {
  /// Creates the screen.
  const SignUpScreen({super.key, required this.controller});

  /// Runs the sign-up.
  final AuthController controller;

  @override
  State<SignUpScreen> createState() => _SignUpScreenState();
}

class _SignUpScreenState extends State<SignUpScreen> {
  final _name = TextEditingController();
  final _email = TextEditingController();
  final _password = TextEditingController();
  final _phone = TextEditingController();

  @override
  void dispose() {
    _name.dispose();
    _email.dispose();
    _password.dispose();
    _phone.dispose();
    super.dispose();
  }

  Future<void> _signUp() async {
    await widget.controller.signUp(
      name: _name.text.trim(),
      email: _email.text.trim(),
      password: _password.text,
      phone: _phone.text.trim(),
    );
    if (mounted) {
      Navigator.of(context).pop();
    }
  }

  @override
  Widget build(BuildContext context) {
    return AuthForm(
      title: 'Criar conta',
      subtitle: 'Junte carimbos a cada compra e troque por prêmios.',
      submitLabel: 'Criar conta',
      onSubmit: _signUp,
      fields: [
        TextFormField(
          controller: _name,
          decoration: const InputDecoration(labelText: 'Nome'),
          textCapitalization: TextCapitalization.words,
          autofillHints: const [AutofillHints.name],
          validator: validateName,
        ),
        TextFormField(
          controller: _email,
          decoration: const InputDecoration(labelText: 'E-mail'),
          keyboardType: TextInputType.emailAddress,
          autofillHints: const [AutofillHints.email],
          validator: validateEmail,
        ),
        TextFormField(
          controller: _password,
          decoration: const InputDecoration(labelText: 'Senha', helperText: 'Pelo menos $minPasswordLength caracteres'),
          obscureText: true,
          autofillHints: const [AutofillHints.newPassword],
          validator: validatePassword,
        ),
        TextFormField(
          controller: _phone,
          decoration: const InputDecoration(
            labelText: 'Telefone (opcional)',
            helperText: 'Com DDD. Ajuda a loja a encontrar seus cards.',
          ),
          keyboardType: TextInputType.phone,
          autofillHints: const [AutofillHints.telephoneNumber],
          validator: validateOptionalPhone,
        ),
      ],
      footer: [TextButton(onPressed: () => Navigator.of(context).pop(), child: const Text('Já tenho conta'))],
    );
  }
}

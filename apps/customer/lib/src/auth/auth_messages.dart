import 'auth_api.dart';

/// Brazilian Portuguese message shown to the customer for [error].
String authErrorMessage(AuthError error) => switch (error) {
  AuthError.invalidCredentials => 'E-mail ou senha incorretos.',
  AuthError.emailAlreadyRegistered => 'Este e-mail já tem conta. Que tal entrar?',
  AuthError.unauthorized => 'Sua sessão expirou. Entre de novo.',
  AuthError.googleFailed => 'Não foi possível entrar com o Google. Tente de novo.',
  AuthError.invalidData => 'Confira os dados informados.',
  AuthError.unavailable => 'Não foi possível conectar. Tente de novo em instantes.',
};

/// Shortest password the API accepts.
const minPasswordLength = 8;

final _emailPattern = RegExp(r'^[^@\s]+@[^@\s]+\.[^@\s]+$');

/// Validates a required name.
String? validateName(String? value) => (value ?? '').trim().isEmpty ? 'Informe seu nome.' : null;

/// Validates an email address.
String? validateEmail(String? value) =>
    _emailPattern.hasMatch((value ?? '').trim()) ? null : 'Informe um e-mail válido.';

/// Validates a new password.
String? validatePassword(String? value) =>
    (value ?? '').length < minPasswordLength ? 'A senha precisa de pelo menos $minPasswordLength caracteres.' : null;

/// Validates that a password was typed (login).
String? validateRequiredPassword(String? value) => (value ?? '').isEmpty ? 'Informe sua senha.' : null;

/// Fewest digits of a phone with area code, e.g. `8433221100`.
const minPhoneDigits = 10;

/// Most digits of a phone with country and area code, e.g. `5584998183984`.
const maxPhoneDigits = 13;

/// Validates an optional phone: empty is fine, otherwise it needs the area code.
String? validateOptionalPhone(String? value) {
  final digits = (value ?? '').replaceAll(RegExp(r'\D'), '').length;
  if ((value ?? '').trim().isEmpty || (digits >= minPhoneDigits && digits <= maxPhoneDigits)) {
    return null;
  }
  return 'Informe o telefone com DDD, por exemplo (84) 99818-3984.';
}

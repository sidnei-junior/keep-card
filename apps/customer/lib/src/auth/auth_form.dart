import 'package:material_ui/material_ui.dart';

import '../theme/tokens.dart';
import 'auth_api.dart';
import 'auth_messages.dart';

/// Shared layout of the login and sign-up screens: title, fields, error message and submit button.
class AuthForm extends StatefulWidget {
  /// Creates the form.
  const AuthForm({
    super.key,
    required this.title,
    required this.subtitle,
    required this.fields,
    required this.submitLabel,
    required this.onSubmit,
    this.footer = const [],
  });

  /// Screen title.
  final String title;

  /// Line below the title.
  final String subtitle;

  /// Form fields, validated before [onSubmit].
  final List<Widget> fields;

  /// Label of the submit button.
  final String submitLabel;

  /// Runs when the form is valid; an [AuthException] is shown as a message.
  final Future<void> Function() onSubmit;

  /// Widgets below the submit button, such as links to the other screen.
  final List<Widget> footer;

  @override
  State<AuthForm> createState() => _AuthFormState();
}

class _AuthFormState extends State<AuthForm> {
  final _formKey = GlobalKey<FormState>();
  bool _submitting = false;
  String? _error;

  Future<void> _submit() async {
    if (!(_formKey.currentState?.validate() ?? false)) {
      return;
    }
    setState(() {
      _submitting = true;
      _error = null;
    });
    try {
      await widget.onSubmit();
    } on AuthException catch (exception) {
      if (mounted) {
        setState(() => _error = authErrorMessage(exception.error));
      }
    } finally {
      if (mounted) {
        setState(() => _submitting = false);
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    return Scaffold(
      body: SafeArea(
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 420),
            child: Form(
              key: _formKey,
              child: ListView(
                padding: const EdgeInsets.fromLTRB(20, 28, 20, 20),
                shrinkWrap: true,
                children: [
                  Text('keep·card', style: textTheme.titleLarge?.copyWith(color: KeepCardColors.accent)),
                  const SizedBox(height: 24),
                  Text(widget.title, style: textTheme.headlineMedium),
                  const SizedBox(height: 4),
                  Text(widget.subtitle, style: textTheme.bodyLarge?.copyWith(color: KeepCardColors.inkMuted)),
                  const SizedBox(height: 24),
                  for (final field in widget.fields) ...[field, const SizedBox(height: 16)],
                  if (_error != null) ...[
                    Semantics(
                      liveRegion: true,
                      child: Text(_error!, style: textTheme.bodyMedium?.copyWith(color: KeepCardColors.alert)),
                    ),
                    const SizedBox(height: 16),
                  ],
                  FilledButton(
                    onPressed: _submitting ? null : _submit,
                    child: _submitting
                        ? const SizedBox.square(
                            dimension: 20,
                            child: CircularProgressIndicator(strokeWidth: 2, color: KeepCardColors.onAccent),
                          )
                        : Text(widget.submitLabel),
                  ),
                  const SizedBox(height: 12),
                  ...widget.footer,
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

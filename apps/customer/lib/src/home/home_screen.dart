import 'package:material_ui/material_ui.dart';

import '../api/health_client.dart';
import '../theme/tokens.dart';

/// Home of a logged-in customer: greeting and logout, until the card features arrive.
class HomeScreen extends StatelessWidget {
  /// Creates the screen.
  const HomeScreen({super.key, required this.name, required this.onLogOut});

  /// Name of the logged-in customer.
  final String name;

  /// Called when the customer taps "Sair".
  final VoidCallback onLogOut;

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    return Scaffold(
      body: SafeArea(
        child: ListView(
          padding: const EdgeInsets.fromLTRB(20, 28, 20, 20),
          children: [
            Row(
              children: [
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('Olá,', style: textTheme.bodyMedium?.copyWith(color: KeepCardColors.inkMuted)),
                      Text(name, style: textTheme.headlineMedium),
                    ],
                  ),
                ),
                TextButton(onPressed: onLogOut, child: const Text('Sair')),
              ],
            ),
            const SizedBox(height: 20),
            Card(
              child: Padding(
                padding: const EdgeInsets.all(20),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text('Seus carimbos', style: textTheme.titleLarge),
                    const SizedBox(height: 4),
                    Text(
                      'Quando a loja registrar suas compras, seus carimbos aparecem aqui.',
                      style: textTheme.bodyMedium?.copyWith(color: KeepCardColors.inkMuted),
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

/// Pill showing whether the API is reachable; a `null` [status] means it is still being checked.
class ApiStatusBadge extends StatelessWidget {
  /// Creates a badge for [status].
  const ApiStatusBadge({super.key, required this.status});

  /// The API status, or `null` while loading.
  final ApiStatus? status;

  @override
  Widget build(BuildContext context) {
    final (label, dotColor) = switch (status) {
      ApiStatus.up => ('API online', KeepCardColors.success),
      ApiStatus.down => ('API offline', KeepCardColors.alert),
      null => ('Verificando API…', KeepCardColors.line),
    };
    return Semantics(
      liveRegion: true,
      child: DecoratedBox(
        decoration: const ShapeDecoration(
          color: KeepCardColors.surface,
          shape: StadiumBorder(side: BorderSide(color: KeepCardColors.line)),
        ),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              DecoratedBox(
                decoration: BoxDecoration(color: dotColor, shape: BoxShape.circle),
                child: const SizedBox.square(dimension: 10),
              ),
              const SizedBox(width: 8),
              Text(label, style: Theme.of(context).textTheme.labelLarge),
            ],
          ),
        ),
      ),
    );
  }
}

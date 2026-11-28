import 'package:material_ui/material_ui.dart';

import '../api/health_client.dart';
import '../theme/tokens.dart';

/// First screen: a welcome message and the API status, until the card features arrive.
class HomeScreen extends StatefulWidget {
  /// Creates the screen; [loadStatus] is called once when it is shown.
  const HomeScreen({super.key, required this.loadStatus});

  /// Loads the API status shown in the badge.
  final Future<ApiStatus> Function() loadStatus;

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  late final Future<ApiStatus> _status = widget.loadStatus();

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    return Scaffold(
      body: SafeArea(
        child: ListView(
          padding: const EdgeInsets.fromLTRB(20, 28, 20, 20),
          children: [
            Text('keep·card', style: textTheme.headlineMedium),
            const SizedBox(height: 4),
            Text('Seus carimbos e prêmios num lugar só.', style: textTheme.bodyLarge),
            const SizedBox(height: 20),
            FutureBuilder<ApiStatus>(
              future: _status,
              builder: (context, snapshot) => ApiStatusBadge(status: snapshot.data),
            ),
            const SizedBox(height: 20),
            Card(
              child: Padding(
                padding: const EdgeInsets.all(20),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text('Em construção', style: textTheme.titleLarge),
                    const SizedBox(height: 4),
                    Text(
                      'Cadastro, cards e prêmios chegam nas próximas versões.',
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
    return Align(
      alignment: Alignment.centerLeft,
      child: Semantics(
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
      ),
    );
  }
}

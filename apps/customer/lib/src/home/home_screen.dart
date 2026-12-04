import 'package:material_ui/material_ui.dart';

import '../api/health_client.dart';
import '../cards/cards_api.dart';
import '../cards/my_cards_section.dart';
import '../cards/rewards_section.dart';
import '../theme/tokens.dart';

/// Widest the home content grows; on tablets and desktop browsers it stays a centered phone-like column.
const maxContentWidth = 480.0;

/// Home of a logged-in customer: greeting, logout, the customer's cards and the rewards.
class HomeScreen extends StatelessWidget {
  /// Creates the screen.
  const HomeScreen({
    super.key,
    required this.name,
    required this.onLogOut,
    required this.loadCards,
    required this.loadRewards,
  });

  /// Name of the logged-in customer.
  final String name;

  /// Called when the customer taps "Sair".
  final VoidCallback onLogOut;

  /// Loads the customer's cards for the "Meus cards" section.
  final Future<List<MyCard>> Function() loadCards;

  /// Loads the rewards for the "Prêmios" section.
  final Future<MyRewards> Function() loadRewards;

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    return Scaffold(
      body: SafeArea(
        child: Align(
          alignment: Alignment.topCenter,
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: maxContentWidth),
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
                const SizedBox(height: 24),
                MyCardsSection(loadCards: loadCards),
                const SizedBox(height: 24),
                RewardsSection(loadRewards: loadRewards),
              ],
            ),
          ),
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

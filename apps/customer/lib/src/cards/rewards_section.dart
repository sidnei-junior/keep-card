import 'package:material_ui/material_ui.dart';

import '../theme/tokens.dart';
import 'cards_api.dart';
import 'stamp_card.dart';

/// "Prêmios": the store's rewards, which the customer can already take and how many stamps the others still miss.
class RewardsSection extends StatefulWidget {
  /// Creates the section.
  const RewardsSection({super.key, required this.loadRewards});

  /// Loads the rewards; throws [CardsException] on failure.
  final Future<MyRewards> Function() loadRewards;

  @override
  State<RewardsSection> createState() => _RewardsSectionState();
}

class _RewardsSectionState extends State<RewardsSection> {
  late Future<MyRewards> _rewards = widget.loadRewards();

  void _retry() {
    setState(() {
      _rewards = widget.loadRewards();
    });
  }

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Text('Prêmios', style: textTheme.titleLarge),
        const SizedBox(height: 12),
        FutureBuilder<MyRewards>(
          future: _rewards,
          builder: (context, snapshot) {
            if (snapshot.connectionState != ConnectionState.done) {
              return const Padding(
                padding: EdgeInsets.all(24),
                child: Center(child: CircularProgressIndicator()),
              );
            }
            if (snapshot.hasError) {
              final error = snapshot.error;
              final expired = error is CardsException && error.unauthorized;
              return _Note(
                text: expired
                    ? 'Sua sessão expirou. Saia e entre de novo.'
                    : 'Não foi possível carregar os prêmios. Tente de novo em instantes.',
                action: expired ? null : TextButton(onPressed: _retry, child: const Text('Tentar de novo')),
              );
            }
            final rewards = snapshot.requireData;
            return Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Text(
                  'Você tem ${formatStamps(rewards.available)} para trocar.',
                  style: textTheme.bodyMedium?.copyWith(color: KeepCardColors.inkMuted),
                ),
                const SizedBox(height: 12),
                if (rewards.rewards.isEmpty)
                  const _Note(text: 'A loja ainda não tem prêmios. Continue juntando carimbos!')
                else
                  for (final reward in rewards.rewards) _RewardTile(reward: reward),
              ],
            );
          },
        ),
      ],
    );
  }
}

class _RewardTile extends StatelessWidget {
  const _RewardTile({required this.reward});

  final Reward reward;

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    final status = reward.affordable
        ? 'Já dá pra pegar! Peça na loja.'
        : '${reward.missing == hundredthsPerStamp ? 'Falta' : 'Faltam'} ${formatStamps(reward.missing)}';
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Row(
          children: [
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(reward.name, style: textTheme.titleMedium),
                  const SizedBox(height: 4),
                  Text(
                    status,
                    style: textTheme.bodyMedium?.copyWith(
                      color: reward.affordable ? KeepCardColors.success : KeepCardColors.inkMuted,
                      fontWeight: reward.affordable ? FontWeight.w700 : null,
                    ),
                  ),
                ],
              ),
            ),
            Text(formatStamps(reward.cost), style: textTheme.labelLarge),
          ],
        ),
      ),
    );
  }
}

class _Note extends StatelessWidget {
  const _Note({required this.text, this.action});

  final String text;
  final Widget? action;

  @override
  Widget build(BuildContext context) {
    final action = this.action;
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(20),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(text, style: Theme.of(context).textTheme.bodyMedium?.copyWith(color: KeepCardColors.inkMuted)),
            if (action != null) ...[const SizedBox(height: 8), action],
          ],
        ),
      ),
    );
  }
}

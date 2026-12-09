import 'package:material_ui/material_ui.dart';

import '../theme/tokens.dart';
import 'cards_api.dart';
import 'stamp_card.dart';

/// "Meus cards": every card of the account, loaded with [loadCards], with a retry when loading fails.
class MyCardsSection extends StatefulWidget {
  /// Creates the section.
  const MyCardsSection({super.key, required this.loadCards});

  /// Loads the cards, newest first; throws [CardsException] on failure.
  final Future<List<MyCard>> Function() loadCards;

  @override
  State<MyCardsSection> createState() => _MyCardsSectionState();
}

class _MyCardsSectionState extends State<MyCardsSection> {
  late Future<List<MyCard>> _cards = widget.loadCards();

  void _retry() {
    setState(() {
      _cards = widget.loadCards();
    });
  }

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Text('Meus cards', style: textTheme.titleLarge),
        const SizedBox(height: 12),
        FutureBuilder<List<MyCard>>(
          future: _cards,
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
              return _Message(
                text: expired
                    ? 'Sua sessão expirou. Saia e entre de novo.'
                    : 'Não foi possível carregar seus cards. Tente de novo em instantes.',
                action: expired ? null : TextButton(onPressed: _retry, child: const Text('Tentar de novo')),
              );
            }
            final cards = snapshot.requireData;
            if (cards.isEmpty) {
              return Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  const StampCard.empty(),
                  const SizedBox(height: 8),
                  Text(
                    'Peça seu card na loja: ele ganha número e carimbos assim que for emitido.',
                    style: textTheme.bodyMedium?.copyWith(color: KeepCardColors.inkMuted),
                  ),
                ],
              );
            }
            return Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                for (final card in cards)
                  Padding(
                    padding: const EdgeInsets.only(bottom: 16),
                    child: StampCard(card: card),
                  ),
              ],
            );
          },
        ),
      ],
    );
  }
}

class _Message extends StatelessWidget {
  const _Message({required this.text, this.action});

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

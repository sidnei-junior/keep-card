import 'package:material_ui/material_ui.dart';

import '../theme/tokens.dart';
import 'cards_api.dart';

/// Digits shown in a card number; longer numbers keep all their digits.
const cardNumberDigits = 5;

/// Card numbers are sequential: `42` reads as `#00042`.
String formatCardNumber(int number) => '#${number.toString().padLeft(cardNumberDigits, '0')}';

/// Slots drawn per row of a card.
const stampsPerRow = 5;

/// A loyalty card drawn like the paper one: its number and one empty circle per stamp it holds.
class StampCard extends StatelessWidget {
  /// Creates the card for [card].
  const StampCard({super.key, required this.card});

  /// The card to draw.
  final MyCard card;

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    final number = formatCardNumber(card.number);
    return Semantics(
      container: true,
      label: 'Card $number, 0 de ${card.stampCapacity} carimbos',
      child: ExcludeSemantics(
        child: AspectRatio(
          aspectRatio: cardAspectRatio,
          child: DecoratedBox(
            decoration: BoxDecoration(color: KeepCardColors.accent, borderRadius: BorderRadius.circular(18)),
            child: Padding(
              padding: const EdgeInsets.all(20),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Expanded(
                        child: Text(
                          number,
                          style: textTheme.headlineMedium?.copyWith(
                            color: KeepCardColors.onAccent,
                            fontFeatures: const [FontFeature.tabularFigures()],
                          ),
                        ),
                      ),
                      Text(
                        '0 de ${card.stampCapacity}',
                        style: textTheme.labelLarge?.copyWith(color: KeepCardColors.onAccent),
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  Expanded(child: _StampGrid(capacity: card.stampCapacity)),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

/// Width-to-height ratio of a card, close to a paper loyalty card, kept on every screen size.
const cardAspectRatio = 1.6;

/// Space between stamp circles.
const stampGap = 10.0;

class _StampGrid extends StatelessWidget {
  const _StampGrid({required this.capacity});

  final int capacity;

  @override
  Widget build(BuildContext context) {
    final rows = (capacity / stampsPerRow).ceil();
    return LayoutBuilder(
      builder: (context, constraints) {
        final byWidth = (constraints.maxWidth - stampGap * (stampsPerRow - 1)) / stampsPerRow;
        final byHeight = (constraints.maxHeight - stampGap * (rows - 1)) / rows;
        final size = byWidth < byHeight ? byWidth : byHeight;
        return Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            for (var first = 0; first < capacity; first += stampsPerRow)
              Padding(
                padding: EdgeInsets.only(top: first == 0 ? 0 : stampGap),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    for (var slot = first; slot < first + stampsPerRow && slot < capacity; slot++) ...[
                      if (slot > first) const SizedBox(width: stampGap),
                      SizedBox.square(dimension: size, child: const _EmptyStamp()),
                    ],
                  ],
                ),
              ),
          ],
        );
      },
    );
  }
}

class _EmptyStamp extends StatelessWidget {
  const _EmptyStamp();

  @override
  Widget build(BuildContext context) {
    return DecoratedBox(
      key: const ValueKey('empty-stamp'),
      decoration: BoxDecoration(
        shape: BoxShape.circle,
        border: Border.all(color: KeepCardColors.onAccent.withValues(alpha: 0.6), width: 2),
      ),
    );
  }
}

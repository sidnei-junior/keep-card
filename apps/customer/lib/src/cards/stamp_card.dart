import 'package:material_ui/material_ui.dart';

import '../theme/tokens.dart';
import 'cards_api.dart';

/// Digits shown in a card number; longer numbers keep all their digits.
const cardNumberDigits = 5;

/// Card numbers are sequential: `42` reads as `#00042`.
String formatCardNumber(int number) => '#${number.toString().padLeft(cardNumberDigits, '0')}';

/// Slots drawn per row of a card.
const stampsPerRow = 5;

/// Stamps a new card holds, the same as the API gives every card; used to draw the empty card before the first one.
const defaultStampCapacity = 10;

/// A loyalty card drawn like the paper one: its number and one circle per stamp it holds, filled as stamps are earned
/// and faded once they are spent on a reward.
class StampCard extends StatelessWidget {
  /// Creates the card for [card].
  const StampCard({super.key, required MyCard this.card});

  /// Creates a blank card, without a number, for an account that has no card yet.
  const StampCard.empty({super.key}) : card = null;

  /// The card to draw, or `null` for the blank one.
  final MyCard? card;

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    final card = this.card;
    final number = card == null ? '' : formatCardNumber(card.number);
    final stamps = card?.stamps ?? 0;
    final capacity = card?.stampCapacity ?? defaultStampCapacity;
    final redeemed = card?.redeemed ?? 0;
    return Semantics(
      container: true,
      label: card == null
          ? 'Card vazio, 0 de $capacity carimbos'
          : 'Card $number, ${formatStampCount(stamps)} de $capacity carimbos'
                '${redeemed > 0 ? ', ${formatStampCount(redeemed)} resgatados' : ''}',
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
                      Column(
                        crossAxisAlignment: CrossAxisAlignment.end,
                        children: [
                          Text(
                            '${formatStampCount(stamps)} de $capacity',
                            style: textTheme.labelLarge?.copyWith(color: KeepCardColors.onAccent),
                          ),
                          if (redeemed > 0)
                            Text(
                              '${formatStampCount(redeemed)} resgatados',
                              style: textTheme.labelSmall?.copyWith(color: KeepCardColors.onAccent),
                            ),
                        ],
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  Expanded(
                    child: _StampGrid(capacity: capacity, stamps: stamps, redeemed: redeemed),
                  ),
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

/// Stamps are whole, but the API sends them in hundredths.
const hundredthsPerStamp = 100;

/// Whole stamps in an API amount: `700` reads as `7`.
String formatStampCount(int hundredths) => '${hundredths ~/ hundredthsPerStamp}';

/// Whole stamps with their unit: `1 carimbo`, `7 carimbos`.
String formatStamps(int hundredths) =>
    '${formatStampCount(hundredths)} ${hundredths ~/ hundredthsPerStamp == 1 ? 'carimbo' : 'carimbos'}';

class _StampGrid extends StatelessWidget {
  const _StampGrid({required this.capacity, required this.stamps, required this.redeemed});

  final int capacity;
  final int stamps;
  final int redeemed;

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
                      SizedBox.square(
                        dimension: size,
                        child: _Stamp(earned: _reaches(stamps, slot), redeemed: _reaches(redeemed, slot)),
                      ),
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

/// Tells whether an API amount reaches the circle at [slot], counting from zero.
bool _reaches(int hundredths, int slot) => hundredths >= (slot + 1) * hundredthsPerStamp;

class _Stamp extends StatelessWidget {
  const _Stamp({required this.earned, required this.redeemed});

  final bool earned;
  final bool redeemed;

  @override
  Widget build(BuildContext context) {
    if (redeemed) {
      return DecoratedBox(
        key: const ValueKey('redeemed-stamp'),
        decoration: BoxDecoration(shape: BoxShape.circle, color: KeepCardColors.onAccent.withValues(alpha: 0.3)),
        child: CustomPaint(painter: _CheckPainter(color: KeepCardColors.onAccent.withValues(alpha: 0.8))),
      );
    }
    if (earned) {
      return const DecoratedBox(
        key: ValueKey('full-stamp'),
        decoration: BoxDecoration(shape: BoxShape.circle, color: KeepCardColors.onAccent),
        child: CustomPaint(painter: _CheckPainter(color: KeepCardColors.accent)),
      );
    }
    return DecoratedBox(
      key: const ValueKey('empty-stamp'),
      decoration: BoxDecoration(
        shape: BoxShape.circle,
        border: Border.all(color: KeepCardColors.onAccent.withValues(alpha: 0.6), width: 2),
      ),
    );
  }
}

class _CheckPainter extends CustomPainter {
  const _CheckPainter({required this.color});

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeCap = StrokeCap.round
      ..strokeJoin = StrokeJoin.round
      ..strokeWidth = size.shortestSide * 0.08;
    final path = Path()
      ..moveTo(size.width * 0.3, size.height * 0.52)
      ..lineTo(size.width * 0.44, size.height * 0.66)
      ..lineTo(size.width * 0.71, size.height * 0.38);
    canvas.drawPath(path, paint);
  }

  @override
  bool shouldRepaint(covariant CustomPainter oldDelegate) => false;
}

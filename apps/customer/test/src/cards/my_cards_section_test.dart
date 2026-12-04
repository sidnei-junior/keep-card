import 'package:flutter_test/flutter_test.dart';
import 'package:keepcard_customer/src/cards/cards_api.dart';
import 'package:keepcard_customer/src/cards/my_cards_section.dart';
import 'package:keepcard_customer/src/cards/stamp_card.dart';
import 'package:keepcard_customer/src/theme/theme.dart';
import 'package:material_ui/material_ui.dart';

Widget _wrap(Widget child) => MaterialApp(
  theme: keepCardTheme(),
  home: Scaffold(body: ListView(children: [child])),
);

MyCard _card(int number) =>
    MyCard(id: 'k-$number', number: number, issuedAt: DateTime.utc(2026, 12, 4), stampCapacity: 10);

void main() {
  group('formatCardNumber', () {
    final cases = <({int number, String text})>[
      (number: 1, text: '#00001'),
      (number: 42, text: '#00042'),
      (number: 123456, text: '#123456'),
    ];
    for (final c in cases) {
      test('shows ${c.number} as ${c.text}', () => expect(formatCardNumber(c.number), c.text));
    }
  });

  testWidgets('shows each card with its number and ten empty stamps', (tester) async {
    await tester.pumpWidget(_wrap(MyCardsSection(loadCards: () async => [_card(42), _card(7)])));
    await tester.pumpAndSettle();

    expect(find.text('Meus cards'), findsOneWidget);
    expect(find.text('#00042'), findsOneWidget);
    expect(find.text('#00007'), findsOneWidget);
    expect(find.byKey(const ValueKey('empty-stamp')), findsNWidgets(20));
    expect(find.bySemanticsLabel('Card #00042, 0 de 10 carimbos'), findsOneWidget);
  });

  testWidgets('explains how to get a card when there is none', (tester) async {
    await tester.pumpWidget(_wrap(MyCardsSection(loadCards: () async => [])));
    await tester.pumpAndSettle();

    expect(find.textContaining('Você ainda não tem cards'), findsOneWidget);
  });

  testWidgets('offers a retry when the API is unavailable', (tester) async {
    var calls = 0;
    await tester.pumpWidget(
      _wrap(
        MyCardsSection(
          loadCards: () async {
            calls++;
            if (calls == 1) {
              throw const CardsException(unauthorized: false);
            }
            return [_card(1)];
          },
        ),
      ),
    );
    await tester.pumpAndSettle();
    expect(find.textContaining('Não foi possível carregar seus cards'), findsOneWidget);

    await tester.tap(find.text('Tentar de novo'));
    await tester.pumpAndSettle();

    expect(find.text('#00001'), findsOneWidget);
  });

  testWidgets('asks to log in again when the session expired', (tester) async {
    await tester.pumpWidget(
      _wrap(MyCardsSection(loadCards: () async => throw const CardsException(unauthorized: true))),
    );
    await tester.pumpAndSettle();

    expect(find.text('Sua sessão expirou. Saia e entre de novo.'), findsOneWidget);
    expect(find.text('Tentar de novo'), findsNothing);
  });
}

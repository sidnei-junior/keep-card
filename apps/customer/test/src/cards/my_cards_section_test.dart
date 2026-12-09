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
  stampTests();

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

  testWidgets('shows an empty card without a number when there is none', (tester) async {
    await tester.pumpWidget(_wrap(MyCardsSection(loadCards: () async => [])));
    await tester.pumpAndSettle();

    expect(find.byType(StampCard), findsOneWidget);
    expect(find.byKey(const ValueKey('empty-stamp')), findsNWidgets(defaultStampCapacity));
    expect(find.textContaining('#'), findsNothing);
    expect(find.bySemanticsLabel('Card vazio, 0 de 10 carimbos'), findsOneWidget);
    expect(find.textContaining('Peça seu card na loja'), findsOneWidget);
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

void stampTests() {
  group('formatStampCount', () {
    final cases = <({int hundredths, String text})>[
      (hundredths: 0, text: '0'),
      (hundredths: 70, text: '0,7'),
      (hundredths: 205, text: '2,05'),
      (hundredths: 770, text: '7,7'),
      (hundredths: 1000, text: '10'),
    ];
    for (final c in cases) {
      test('shows ${c.hundredths} as ${c.text}', () => expect(formatStampCount(c.hundredths), c.text));
    }
  });

  final fills = <({int stamps, int full, bool partial, int empty, String label})>[
    (stamps: 0, full: 0, partial: false, empty: 10, label: '0 de 10'),
    (stamps: 770, full: 7, partial: true, empty: 2, label: '7,7 de 10'),
    (stamps: 300, full: 3, partial: false, empty: 7, label: '3 de 10'),
    (stamps: 1000, full: 10, partial: false, empty: 0, label: '10 de 10'),
  ];
  for (final c in fills) {
    testWidgets('a card with ${c.label} carimbos fills its slots in order', (tester) async {
      final card = MyCard(id: 'k-1', number: 1, issuedAt: DateTime.utc(2026), stampCapacity: 10, stamps: c.stamps);
      await tester.pumpWidget(_wrap(StampCard(card: card)));

      expect(find.text(c.label), findsOneWidget);
      expect(find.byKey(const ValueKey('full-stamp')), findsNWidgets(c.full));
      expect(find.byKey(const ValueKey('partial-stamp')), c.partial ? findsOneWidget : findsNothing);
      expect(find.byKey(const ValueKey('empty-stamp')), findsNWidgets(c.empty));
      expect(find.bySemanticsLabel('Card #00001, ${c.label} carimbos'), findsOneWidget);
    });
  }

  testWidgets('a partial stamp shows its value', (tester) async {
    final card = MyCard(id: 'k-1', number: 1, issuedAt: DateTime.utc(2026), stampCapacity: 10, stamps: 770);
    await tester.pumpWidget(_wrap(StampCard(card: card)));

    expect(
      find.descendant(of: find.byKey(const ValueKey('partial-stamp')), matching: find.text('0,7')),
      findsOneWidget,
    );
  });

  final spent = <({int stamps, int redeemed, int redeemedSlots, int full, bool partial, String label})>[
    (stamps: 770, redeemed: 500, redeemedSlots: 5, full: 2, partial: true, label: '5 resgatados'),
    (stamps: 1000, redeemed: 1000, redeemedSlots: 10, full: 0, partial: false, label: '10 resgatados'),
    (stamps: 300, redeemed: 250, redeemedSlots: 2, full: 0, partial: true, label: '2,5 resgatados'),
  ];
  for (final c in spent) {
    testWidgets('a card with ${c.label} fades the spent stamps', (tester) async {
      final card = MyCard(
        id: 'k-1',
        number: 1,
        issuedAt: DateTime.utc(2026),
        stampCapacity: 10,
        stamps: c.stamps,
        redeemed: c.redeemed,
      );
      await tester.pumpWidget(_wrap(StampCard(card: card)));

      expect(find.text(c.label), findsOneWidget);
      expect(find.byKey(const ValueKey('redeemed-stamp')), findsNWidgets(c.redeemedSlots));
      expect(find.byKey(const ValueKey('full-stamp')), findsNWidgets(c.full));
      expect(find.byKey(const ValueKey('partial-stamp')), c.partial ? findsOneWidget : findsNothing);
      expect(find.bySemanticsLabel(RegExp(', ${c.label}\$')), findsOneWidget);
    });
  }

  test('cards read their stamps from the API', () {
    final card = MyCard.fromJson({
      'id': 'k-1',
      'number': 1,
      'issuedAt': '2026-12-04T15:00:00Z',
      'stampCapacity': 10,
      'stamps': 770,
      'redeemed': 500,
    });

    expect(card.stamps, 770);
    expect(card.redeemed, 500);
  });
}

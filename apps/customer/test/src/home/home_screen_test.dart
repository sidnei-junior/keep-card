import 'package:flutter_test/flutter_test.dart';
import 'package:keepcard_customer/src/api/health_client.dart';
import 'package:keepcard_customer/src/cards/cards_api.dart';
import 'package:keepcard_customer/src/cards/stamp_card.dart';
import 'package:keepcard_customer/src/home/home_screen.dart';
import 'package:keepcard_customer/src/theme/theme.dart';
import 'package:material_ui/material_ui.dart';

Widget _wrap(Widget child) => MaterialApp(theme: keepCardTheme(), home: child);

Future<MyRewards> _noRewards() async => const MyRewards(available: 0, rewards: []);

void main() {
  _layoutTests();

  group('ApiStatusBadge', () {
    final cases = <({ApiStatus? status, String label})>[
      (status: ApiStatus.up, label: 'API online'),
      (status: ApiStatus.down, label: 'API offline'),
      (status: null, label: 'Verificando API…'),
    ];

    for (final c in cases) {
      testWidgets('shows "${c.label}" for ${c.status}', (tester) async {
        await tester.pumpWidget(_wrap(ApiStatusBadge(status: c.status)));

        expect(find.text(c.label), findsOneWidget);
      });
    }
  });

  testWidgets('HomeScreen greets the customer, shows the cards and logs out', (tester) async {
    var loggedOut = false;
    await tester.pumpWidget(
      _wrap(
        HomeScreen(name: 'Ana', onLogOut: () => loggedOut = true, loadCards: () async => [], loadRewards: _noRewards),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Ana'), findsOneWidget);
    expect(find.text('Meus cards'), findsOneWidget);
    expect(find.text('Prêmios'), findsOneWidget);

    await tester.tap(find.text('Sair'));
    expect(loggedOut, isTrue);
  });
}

void _layoutTests() {
  final screens = <({String name, Size size, double cardWidth})>[
    (name: 'phone', size: const Size(360, 780), cardWidth: 320),
    (name: 'desktop browser', size: const Size(1440, 900), cardWidth: maxContentWidth - 40),
  ];

  for (final screen in screens) {
    testWidgets('on a ${screen.name} the card keeps its width limit and proportion', (tester) async {
      tester.view.physicalSize = screen.size;
      tester.view.devicePixelRatio = 1;
      addTearDown(tester.view.reset);
      final card = MyCard(id: 'k-1', number: 1, issuedAt: DateTime.utc(2026, 12, 4), stampCapacity: 10);

      await tester.pumpWidget(
        _wrap(HomeScreen(name: 'Ana', onLogOut: () {}, loadCards: () async => [card], loadRewards: _noRewards)),
      );
      await tester.pumpAndSettle();

      final size = tester.getSize(find.byType(StampCard));
      expect(size.width, screen.cardWidth);
      expect(size.width / size.height, closeTo(cardAspectRatio, 0.01));
      expect(tester.takeException(), isNull);
    });
  }
}

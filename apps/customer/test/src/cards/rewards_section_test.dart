import 'package:flutter_test/flutter_test.dart';
import 'package:keepcard_customer/src/cards/cards_api.dart';
import 'package:keepcard_customer/src/cards/rewards_section.dart';
import 'package:keepcard_customer/src/theme/theme.dart';
import 'package:material_ui/material_ui.dart';

Widget _wrap(Widget child) => MaterialApp(
  theme: keepCardTheme(),
  home: Scaffold(body: ListView(children: [child])),
);

void main() {
  testWidgets('shows the balance, which rewards are affordable and how many stamps the others miss', (tester) async {
    const rewards = MyRewards(
      available: 1100,
      rewards: [
        Reward(productId: 'p-2', name: 'Picolé', cost: 1000, missing: 0),
        Reward(productId: 'p-3', name: 'Pote', cost: 5000, missing: 3900),
        Reward(productId: 'p-4', name: 'Dindin', cost: 1200, missing: 100),
      ],
    );
    await tester.pumpWidget(_wrap(RewardsSection(loadRewards: () async => rewards)));
    await tester.pumpAndSettle();

    expect(find.text('Prêmios'), findsOneWidget);
    expect(find.text('Você tem 11 carimbos para trocar.'), findsOneWidget);
    expect(find.text('10 carimbos'), findsOneWidget);
    expect(find.text('Já dá pra pegar! Peça na loja.'), findsOneWidget);
    expect(find.text('Faltam 39 carimbos'), findsOneWidget);
    expect(find.text('Falta 1 carimbo'), findsOneWidget);
  });

  testWidgets('says when the store has no rewards', (tester) async {
    await tester.pumpWidget(_wrap(RewardsSection(loadRewards: () async => const MyRewards(available: 0, rewards: []))));
    await tester.pumpAndSettle();

    expect(find.textContaining('ainda não tem prêmios'), findsOneWidget);
  });

  testWidgets('retries after a failure', (tester) async {
    var calls = 0;
    await tester.pumpWidget(
      _wrap(
        RewardsSection(
          loadRewards: () async {
            calls++;
            if (calls == 1) {
              throw const CardsException(unauthorized: false);
            }
            return const MyRewards(available: 100, rewards: []);
          },
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Não foi possível carregar os prêmios. Tente de novo em instantes.'), findsOneWidget);
    await tester.tap(find.text('Tentar de novo'));
    await tester.pumpAndSettle();
    expect(find.text('Você tem 1 carimbo para trocar.'), findsOneWidget);
  });

  testWidgets('asks to log in again when the session expired', (tester) async {
    await tester.pumpWidget(
      _wrap(RewardsSection(loadRewards: () async => throw const CardsException(unauthorized: true))),
    );
    await tester.pumpAndSettle();

    expect(find.text('Sua sessão expirou. Saia e entre de novo.'), findsOneWidget);
    expect(find.text('Tentar de novo'), findsNothing);
  });
}

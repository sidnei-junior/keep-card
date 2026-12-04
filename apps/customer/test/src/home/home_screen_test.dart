import 'package:flutter_test/flutter_test.dart';
import 'package:keepcard_customer/src/api/health_client.dart';
import 'package:keepcard_customer/src/home/home_screen.dart';
import 'package:keepcard_customer/src/theme/theme.dart';
import 'package:material_ui/material_ui.dart';

Widget _wrap(Widget child) => MaterialApp(theme: keepCardTheme(), home: child);

void main() {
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
      _wrap(HomeScreen(name: 'Ana', onLogOut: () => loggedOut = true, loadCards: () async => [])),
    );
    await tester.pumpAndSettle();

    expect(find.text('Ana'), findsOneWidget);
    expect(find.text('Meus cards'), findsOneWidget);

    await tester.tap(find.text('Sair'));
    expect(loggedOut, isTrue);
  });
}

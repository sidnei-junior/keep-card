import 'dart:async';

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

  group('HomeScreen', () {
    testWidgets('loads the status once and shows it', (tester) async {
      final completer = Completer<ApiStatus>();
      var calls = 0;

      await tester.pumpWidget(
        _wrap(
          HomeScreen(
            loadStatus: () {
              calls++;
              return completer.future;
            },
          ),
        ),
      );
      expect(find.text('Verificando API…'), findsOneWidget);

      completer.complete(ApiStatus.down);
      await tester.pumpAndSettle();

      expect(find.text('API offline'), findsOneWidget);
      expect(find.text('Em construção'), findsOneWidget);
      expect(calls, 1);
    });
  });
}

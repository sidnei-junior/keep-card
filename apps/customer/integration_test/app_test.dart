import 'package:flutter_test/flutter_test.dart';
import 'package:integration_test/integration_test.dart';
import 'package:keepcard_customer/src/app.dart';
import 'package:keepcard_customer/src/config.dart';
import 'package:material_ui/material_ui.dart';

const _apiOnline = bool.fromEnvironment('E2E_EXPECT_API_ONLINE');

void main() {
  IntegrationTestWidgetsFlutterBinding.ensureInitialized();

  testWidgets('starts on the login screen with the real API status', (tester) async {
    await tester.pumpWidget(KeepCardApp(config: AppConfig.fromEnvironment()));
    await tester.pumpAndSettle(const Duration(seconds: 5));

    expect(find.text('Ainda não tem conta? Criar conta'), findsOneWidget);
    expect(find.text(_apiOnline ? 'API online' : 'API offline'), findsOneWidget);
  });

  testWidgets('signs up against the real API and logs out', (tester) async {
    final email = 'e2e-${DateTime.now().microsecondsSinceEpoch}@example.com';
    await tester.pumpWidget(KeepCardApp(config: AppConfig.fromEnvironment()));
    await tester.pumpAndSettle(const Duration(seconds: 5));

    await tester.tap(find.text('Ainda não tem conta? Criar conta'));
    await tester.pumpAndSettle();
    await tester.enterText(find.widgetWithText(TextFormField, 'Nome'), 'Cliente E2E');
    await tester.enterText(find.widgetWithText(TextFormField, 'E-mail'), email);
    await tester.enterText(find.widgetWithText(TextFormField, 'Senha'), 'secret123');
    await tester.tap(find.widgetWithText(FilledButton, 'Criar conta'));
    await tester.pumpAndSettle(const Duration(seconds: 5));

    expect(find.text('Cliente E2E'), findsOneWidget);

    await tester.tap(find.text('Sair'));
    await tester.pumpAndSettle();
    expect(find.text('Ainda não tem conta? Criar conta'), findsOneWidget);
  }, skip: !_apiOnline);
}

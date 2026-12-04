import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:keepcard_customer/src/api/health_client.dart';
import 'package:keepcard_customer/src/app.dart';
import 'package:keepcard_customer/src/auth/auth_api.dart';
import 'package:keepcard_customer/src/auth/auth_messages.dart';
import 'package:keepcard_customer/src/cards/cards_api.dart';
import 'package:keepcard_customer/src/config.dart';
import 'package:material_ui/material_ui.dart';

import 'fakes.dart';

Future<void> _pumpApp(WidgetTester tester, {required AuthApi api, InMemorySessionStore? store}) async {
  tester.view.physicalSize = const Size(800, 1200);
  tester.view.devicePixelRatio = 1;
  addTearDown(tester.view.reset);
  await tester.pumpWidget(
    KeepCardApp(
      config: const AppConfig(apiBaseUrl: 'http://api.test'),
      authApi: api,
      cardsApi: CardsApi(baseUrl: 'http://api.test', httpClient: MockClient((_) async => http.Response('[]', 200))),
      sessionStore: store ?? InMemorySessionStore(),
      healthClient: HealthClient(
        baseUrl: 'http://api.test',
        httpClient: MockClient((_) async => http.Response('{"status":"UP"}', 200)),
      ),
    ),
  );
  await tester.pumpAndSettle();
}

void main() {
  testWidgets('signed out: login screen with API status', (tester) async {
    await _pumpApp(tester, api: fakeAuthApi({}));

    expect(find.text('Entrar'), findsWidgets);
    expect(find.text('API online'), findsOneWidget);
  });

  testWidgets('login validates fields before calling the API', (tester) async {
    var calls = 0;
    await _pumpApp(
      tester,
      api: fakeAuthApi({
        '/api/auth/login': (_) async {
          calls++;
          return http.Response(authResponseJson(), 200);
        },
      }),
    );

    await tester.tap(find.widgetWithText(FilledButton, 'Entrar'));
    await tester.pumpAndSettle();

    expect(find.text('Informe um e-mail válido.'), findsOneWidget);
    expect(find.text('Informe sua senha.'), findsOneWidget);
    expect(calls, 0);
  });

  testWidgets('wrong password shows a message', (tester) async {
    await _pumpApp(tester, api: fakeAuthApi({'/api/auth/login': (_) async => problem(401, 'invalid-credentials')}));

    await tester.enterText(find.widgetWithText(TextFormField, 'E-mail'), 'ana@example.com');
    await tester.enterText(find.widgetWithText(TextFormField, 'Senha'), 'wrong-password');
    await tester.tap(find.widgetWithText(FilledButton, 'Entrar'));
    await tester.pumpAndSettle();

    expect(find.text(authErrorMessage(AuthError.invalidCredentials)), findsOneWidget);
  });

  testWidgets('login leads to the home greeting and logout returns to login', (tester) async {
    await _pumpApp(tester, api: fakeAuthApi({'/api/auth/login': (_) async => http.Response(authResponseJson(), 200)}));

    await tester.enterText(find.widgetWithText(TextFormField, 'E-mail'), 'ana@example.com');
    await tester.enterText(find.widgetWithText(TextFormField, 'Senha'), 'secret123');
    await tester.tap(find.widgetWithText(FilledButton, 'Entrar'));
    await tester.pumpAndSettle();

    expect(find.text('Ana'), findsOneWidget);
    expect(find.text('Meus cards'), findsOneWidget);

    await tester.tap(find.text('Sair'));
    await tester.pumpAndSettle();
    expect(find.text('Ainda não tem conta? Criar conta'), findsOneWidget);
  });

  testWidgets('sign-up validates, creates the account and shows the home', (tester) async {
    Map<String, dynamic>? sent;
    await _pumpApp(
      tester,
      api: fakeAuthApi({
        '/api/auth/signup': (request) async {
          sent = jsonDecode(request.body) as Map<String, dynamic>;
          return http.Response(authResponseJson(name: 'Bia'), 201);
        },
      }),
    );
    await tester.tap(find.text('Ainda não tem conta? Criar conta'));
    await tester.pumpAndSettle();

    await tester.enterText(find.widgetWithText(TextFormField, 'Senha'), 'short');
    await tester.enterText(find.widgetWithText(TextFormField, 'Telefone (opcional)'), '99818-3984');
    await tester.ensureVisible(find.widgetWithText(FilledButton, 'Criar conta'));
    await tester.tap(find.widgetWithText(FilledButton, 'Criar conta'));
    await tester.pumpAndSettle();
    expect(find.text('Informe seu nome.'), findsOneWidget);
    expect(find.text('A senha precisa de pelo menos $minPasswordLength caracteres.'), findsOneWidget);
    expect(find.text('Informe o telefone com DDD, por exemplo (84) 99818-3984.'), findsOneWidget);

    await tester.enterText(find.widgetWithText(TextFormField, 'Nome'), 'Bia');
    await tester.enterText(find.widgetWithText(TextFormField, 'E-mail'), 'bia@example.com');
    await tester.enterText(find.widgetWithText(TextFormField, 'Senha'), 'secret123');
    await tester.enterText(find.widgetWithText(TextFormField, 'Telefone (opcional)'), '(84) 99818-3984');
    await tester.ensureVisible(find.widgetWithText(FilledButton, 'Criar conta'));
    await tester.tap(find.widgetWithText(FilledButton, 'Criar conta'));
    await tester.pumpAndSettle();

    expect(find.text('Bia'), findsOneWidget);
    expect(sent?['phone'], '(84) 99818-3984');
  });

  testWidgets('sign-up screen links back to login', (tester) async {
    await _pumpApp(tester, api: fakeAuthApi({}));
    await tester.tap(find.text('Ainda não tem conta? Criar conta'));
    await tester.pumpAndSettle();

    await tester.tap(find.text('Já tenho conta'));
    await tester.pumpAndSettle();

    expect(find.text('Ainda não tem conta? Criar conta'), findsOneWidget);
  });

  testWidgets('a saved session opens the home directly', (tester) async {
    await _pumpApp(
      tester,
      api: fakeAuthApi({'/api/auth/me': (_) async => http.Response('{"name":"Ana","email":"ana@example.com"}', 200)}),
      store: InMemorySessionStore(testSession(expiresAt: DateTime.now().add(const Duration(days: 1)))),
    );

    expect(find.text('Ana'), findsOneWidget);
  });
}

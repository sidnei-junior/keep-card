import 'dart:async';
import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:keepcard_customer/src/api/health_client.dart';
import 'package:keepcard_customer/src/app.dart';
import 'package:keepcard_customer/src/auth/auth_api.dart';
import 'package:keepcard_customer/src/auth/auth_messages.dart';
import 'package:keepcard_customer/src/auth/google/google_sign_in_gateway.dart';
import 'package:keepcard_customer/src/cards/cards_api.dart';
import 'package:keepcard_customer/src/config.dart';
import 'package:material_ui/material_ui.dart';

import 'fakes.dart';

class FakeGoogleSignIn implements GoogleSignInGateway {
  final _tokens = StreamController<String>.broadcast();
  var signedOut = false;

  @override
  bool get isAvailable => true;

  @override
  Stream<String> get idTokens => _tokens.stream;

  @override
  Widget buildButton() =>
      TextButton(onPressed: () => _tokens.add('google-id-token'), child: const Text('Entrar com Google'));

  @override
  Future<void> signOut() async => signedOut = true;
}

Future<void> _pumpApp(WidgetTester tester, {required AuthApi api, required GoogleSignInGateway google}) async {
  await tester.pumpWidget(
    KeepCardApp(
      config: const AppConfig(apiBaseUrl: 'http://api.test'),
      authApi: api,
      cardsApi: CardsApi(baseUrl: 'http://api.test', httpClient: MockClient((_) async => http.Response('[]', 200))),
      sessionStore: InMemorySessionStore(),
      googleSignIn: google,
      healthClient: HealthClient(
        baseUrl: 'http://api.test',
        httpClient: MockClient((_) async => http.Response('{"status":"UP"}', 200)),
      ),
    ),
  );
  await tester.pumpAndSettle();
}

void main() {
  testWidgets('Google sign-in exchanges the ID token and opens the home', (tester) async {
    String? sentToken;
    final google = FakeGoogleSignIn();
    await _pumpApp(
      tester,
      google: google,
      api: fakeAuthApi({
        '/api/auth/google': (request) async {
          sentToken = (jsonDecode(request.body) as Map<String, dynamic>)['idToken'] as String;
          return http.Response(authResponseJson(name: 'Gabi'), 200);
        },
      }),
    );

    expect(find.text('ou'), findsOneWidget);
    await tester.tap(find.text('Entrar com Google'));
    await tester.pumpAndSettle();

    expect(sentToken, 'google-id-token');
    expect(find.text('Gabi'), findsOneWidget);

    await tester.tap(find.text('Sair'));
    await tester.pumpAndSettle();
    expect(google.signedOut, isTrue);
  });

  testWidgets('a rejected Google token shows a message', (tester) async {
    await _pumpApp(
      tester,
      google: FakeGoogleSignIn(),
      api: fakeAuthApi({'/api/auth/google': (_) async => problem(401, 'invalid-google-token')}),
    );

    await tester.tap(find.text('Entrar com Google'));
    await tester.pumpAndSettle();

    expect(find.text(authErrorMessage(AuthError.googleFailed)), findsOneWidget);
  });

  testWidgets('without a client id there is no Google button', (tester) async {
    await _pumpApp(tester, google: const DisabledGoogleSignIn(), api: fakeAuthApi({}));

    expect(find.text('ou'), findsNothing);
    expect(const DisabledGoogleSignIn().buildButton(), isA<SizedBox>());
    await expectLater(const DisabledGoogleSignIn().idTokens.isEmpty, completion(isTrue));
    await const DisabledGoogleSignIn().signOut();
  });

  test('API maps a disabled Google sign-in to googleFailed', () async {
    final api = fakeAuthApi({'/api/auth/google': (_) async => problem(503, 'google-sign-in-disabled')});

    await expectLater(
      api.signInWithGoogle('token'),
      throwsA(isA<AuthException>().having((e) => e.error, 'error', AuthError.googleFailed)),
    );
  });

  test('config reads an empty Google client id by default', () {
    expect(AppConfig.fromEnvironment().googleWebClientId, isEmpty);
  });
}

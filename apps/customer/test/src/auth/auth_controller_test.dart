import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:keepcard_customer/src/auth/auth_controller.dart';

import 'fakes.dart';

void main() {
  group('AuthController.restore', () {
    final cases = <({String name, InMemorySessionStore store, int meStatus, AuthStatus expected, bool kept})>[
      (
        name: 'no saved session',
        store: InMemorySessionStore(),
        meStatus: 200,
        expected: AuthStatus.signedOut,
        kept: false,
      ),
      (
        name: 'expired session',
        store: InMemorySessionStore(testSession(expiresAt: testNow.subtract(const Duration(minutes: 1)))),
        meStatus: 200,
        expected: AuthStatus.signedOut,
        kept: false,
      ),
      (
        name: 'valid session',
        store: InMemorySessionStore(testSession()),
        meStatus: 200,
        expected: AuthStatus.signedIn,
        kept: true,
      ),
      (
        name: 'session rejected by the API',
        store: InMemorySessionStore(testSession()),
        meStatus: 401,
        expected: AuthStatus.signedOut,
        kept: false,
      ),
      (
        name: 'API unreachable keeps the session',
        store: InMemorySessionStore(testSession()),
        meStatus: 503,
        expected: AuthStatus.signedIn,
        kept: true,
      ),
    ];

    for (final c in cases) {
      test(c.name, () async {
        final controller = AuthController(
          api: fakeAuthApi({
            '/api/auth/me': (_) async => c.meStatus == 200
                ? http.Response(jsonEncode({'name': 'Ana', 'email': 'ana@example.com'}), 200)
                : problem(c.meStatus),
          }),
          store: c.store,
          now: () => testNow,
        );

        await controller.restore();

        expect(controller.status, c.expected);
        expect(c.store.saved != null, c.kept);
      });
    }
  });

  test('logIn saves the session and logOut clears it', () async {
    final store = InMemorySessionStore();
    final controller = AuthController(
      api: fakeAuthApi({'/api/auth/login': (_) async => http.Response(authResponseJson(), 200)}),
      store: store,
      now: () => testNow,
    );
    var notifications = 0;
    controller.addListener(() => notifications++);

    await controller.logIn(email: 'ana@example.com', password: 'secret123');
    expect(controller.status, AuthStatus.signedIn);
    expect(controller.session?.name, 'Ana');
    expect(store.saved?.accessToken, 'token-Ana');

    await controller.logOut();
    expect(controller.status, AuthStatus.signedOut);
    expect(controller.session, isNull);
    expect(store.saved, isNull);
    expect(notifications, 2);
  });

  test('signUp signs the new account in', () async {
    final controller = AuthController(
      api: fakeAuthApi({'/api/auth/signup': (_) async => http.Response(authResponseJson(name: 'Bia'), 201)}),
      store: InMemorySessionStore(),
    );

    await controller.signUp(name: 'Bia', email: 'bia@example.com', password: 'secret123');

    expect(controller.session?.name, 'Bia');
  });
}

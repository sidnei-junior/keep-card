import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:keepcard_customer/src/auth/auth_api.dart';

import 'fakes.dart';

void main() {
  group('AuthApi', () {
    test('signUp sends name, email and password and returns the session', () async {
      Map<String, dynamic>? sent;
      final api = fakeAuthApi({
        '/api/auth/signup': (request) async {
          sent = jsonDecode(request.body) as Map<String, dynamic>;
          return http.Response(authResponseJson(), 201);
        },
      });

      final session = await api.signUp(name: 'Ana', email: 'ana@example.com', password: 'secret123');

      expect(sent, {'name': 'Ana', 'email': 'ana@example.com', 'password': 'secret123'});
      expect(session.accessToken, 'token-Ana');
      expect(session.name, 'Ana');
      expect(session.expiresAt, DateTime.utc(2026, 12, 28, 12));
    });

    test('signUp sends the phone only when one is typed', () async {
      final sent = <Map<String, dynamic>>[];
      final api = fakeAuthApi({
        '/api/auth/signup': (request) async {
          sent.add(jsonDecode(request.body) as Map<String, dynamic>);
          return http.Response(authResponseJson(), 201);
        },
      });

      await api.signUp(name: 'Ana', email: 'ana@example.com', password: 'secret123', phone: '(84) 99818-3984');
      await api.signUp(name: 'Ana', email: 'ana@example.com', password: 'secret123', phone: '');

      expect(sent.first['phone'], '(84) 99818-3984');
      expect(sent.last.containsKey('phone'), isFalse);
    });

    test('refreshAccount sends the bearer token and updates the account data', () async {
      String? authorization;
      final api = fakeAuthApi({
        '/api/auth/me': (request) async {
          authorization = request.headers['Authorization'];
          return http.Response(jsonEncode({'name': 'Ana Maria', 'email': 'ana@example.com'}), 200);
        },
      });

      final session = await api.refreshAccount(testSession());

      expect(authorization, 'Bearer token-Ana');
      expect(session.name, 'Ana Maria');
      expect(session.accessToken, 'token-Ana');
    });

    final errorCases = <({String name, http.Response response, AuthError expected})>[
      (name: 'wrong password', response: problem(401, 'invalid-credentials'), expected: AuthError.invalidCredentials),
      (
        name: 'duplicate email',
        response: problem(409, 'email-already-registered'),
        expected: AuthError.emailAlreadyRegistered,
      ),
      (name: 'invalid data', response: problem(400), expected: AuthError.invalidData),
      (name: 'other 401', response: problem(401), expected: AuthError.unauthorized),
      (name: 'server error', response: http.Response('oops', 500), expected: AuthError.unavailable),
    ];

    for (final c in errorCases) {
      test('logIn maps ${c.name} to ${c.expected}', () async {
        final api = fakeAuthApi({'/api/auth/login': (_) async => c.response});

        await expectLater(
          api.logIn(email: 'ana@example.com', password: 'x'),
          throwsA(isA<AuthException>().having((e) => e.error, 'error', c.expected)),
        );
      });
    }

    test('network failures are unavailable', () async {
      final api = fakeAuthApi({'/api/auth/login': (_) async => throw http.ClientException('offline')});

      await expectLater(
        api.logIn(email: 'ana@example.com', password: 'x'),
        throwsA(isA<AuthException>().having((e) => e.error, 'error', AuthError.unavailable)),
      );
      expect(const AuthException(AuthError.unavailable).toString(), contains('unavailable'));
    });
  });
}

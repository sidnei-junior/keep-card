import 'dart:convert';

import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:keepcard_customer/src/auth/auth_api.dart';
import 'package:keepcard_customer/src/auth/session.dart';
import 'package:keepcard_customer/src/auth/session_store.dart';

final testNow = DateTime.utc(2026, 11, 28, 12);

Session testSession({String name = 'Ana', DateTime? expiresAt}) => Session(
  accessToken: 'token-$name',
  expiresAt: expiresAt ?? testNow.add(const Duration(days: 30)),
  name: name,
  email: '${name.toLowerCase()}@example.com',
);

String authResponseJson({String name = 'Ana', String email = 'ana@example.com'}) => jsonEncode({
  'accessToken': 'token-$name',
  'expiresAt': '2026-12-28T12:00:00Z',
  'account': {'id': 'a-1', 'name': name, 'email': email, 'role': 'CUSTOMER'},
});

http.Response problem(int status, [String? code]) =>
    http.Response(jsonEncode({'status': status, 'code': ?code}), status, headers: {'content-type': 'application/json'});

class InMemorySessionStore implements SessionStore {
  InMemorySessionStore([this.saved]);

  Session? saved;

  @override
  Future<Session?> read() async => saved;

  @override
  Future<void> write(Session session) async => saved = session;

  @override
  Future<void> clear() async => saved = null;
}

/// A fake API backend: routes requests by path to the given handlers; anything else is 404.
AuthApi fakeAuthApi(Map<String, Future<http.Response> Function(http.Request request)> routes) => AuthApi(
  baseUrl: 'http://api.test',
  httpClient: MockClient((request) async {
    final handler = routes[request.url.path];
    return handler == null ? http.Response('', 404) : handler(request);
  }),
);

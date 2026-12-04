import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:keepcard_customer/src/cards/cards_api.dart';

CardsApi _api(Future<http.Response> Function(http.Request request) handler) =>
    CardsApi(baseUrl: 'http://api.test', httpClient: MockClient(handler));

void main() {
  test('myCards sends the bearer token and reads the cards', () async {
    http.Request? sent;
    final api = _api((request) async {
      sent = request;
      return http.Response(
        jsonEncode([
          {'id': 'k-2', 'number': 42, 'issuedAt': '2026-12-04T15:00:00Z', 'stampCapacity': 10},
        ]),
        200,
      );
    });

    final cards = await api.myCards('token-Ana');

    expect(sent?.url.toString(), 'http://api.test/api/cards/me');
    expect(sent?.headers['Authorization'], 'Bearer token-Ana');
    expect(cards.single.id, 'k-2');
    expect(cards.single.number, 42);
    expect(cards.single.issuedAt, DateTime.utc(2026, 12, 4, 15));
    expect(cards.single.stampCapacity, 10);
  });

  test('myRewards reads the balance and the rewards', () async {
    http.Request? sent;
    final api = _api((request) async {
      sent = request;
      return http.Response(
        jsonEncode({
          'available': 1100,
          'rewards': [
            {'productId': 'p-2', 'name': 'Picolé', 'cost': 1050, 'missing': 0},
            {'productId': 'p-3', 'name': 'Pote', 'cost': 5000, 'missing': 3900},
          ],
        }),
        200,
      );
    });

    final rewards = await api.myRewards('token-Ana');

    expect(sent?.url.toString(), 'http://api.test/api/rewards/me');
    expect(sent?.headers['Authorization'], 'Bearer token-Ana');
    expect(rewards.available, 1100);
    expect(
      [for (final reward in rewards.rewards) (reward.name, reward.affordable)],
      [('Picolé', true), ('Pote', false)],
    );
    expect(rewards.rewards.last.missing, 3900);
  });

  final failures = <({String name, Future<http.Response> Function(http.Request) handler, bool unauthorized})>[
    (name: 'expired session', handler: (_) async => http.Response('', 401), unauthorized: true),
    (name: 'server error', handler: (_) async => http.Response('', 500), unauthorized: false),
    (name: 'network failure', handler: (_) async => throw http.ClientException('offline'), unauthorized: false),
  ];

  for (final failure in failures) {
    test('myCards and myRewards report a ${failure.name}', () async {
      final matcher = throwsA(
        isA<CardsException>().having((error) => error.unauthorized, 'unauthorized', failure.unauthorized),
      );
      await expectLater(_api(failure.handler).myCards('token-Ana'), matcher);
      await expectLater(_api(failure.handler).myRewards('token-Ana'), matcher);
    });
  }
}

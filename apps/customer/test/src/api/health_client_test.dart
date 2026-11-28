import 'dart:async';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:keepcard_customer/src/api/health_client.dart';

void main() {
  group('HealthClient.fetchStatus', () {
    final cases = <({String name, Future<http.Response> Function() respond, ApiStatus expected})>[
      (
        name: 'up when health is UP',
        respond: () async => http.Response('{"status":"UP"}', 200),
        expected: ApiStatus.up,
      ),
      (
        name: 'down when health is DOWN',
        respond: () async => http.Response('{"status":"DOWN"}', 200),
        expected: ApiStatus.down,
      ),
      (name: 'down on HTTP error', respond: () async => http.Response('', 503), expected: ApiStatus.down),
      (name: 'down on invalid body', respond: () async => http.Response('not json', 200), expected: ApiStatus.down),
      (
        name: 'down when unreachable',
        respond: () async => throw http.ClientException('connection refused'),
        expected: ApiStatus.down,
      ),
    ];

    for (final c in cases) {
      test(c.name, () async {
        final client = HealthClient(baseUrl: 'http://api.test', httpClient: MockClient((_) => c.respond()));

        expect(await client.fetchStatus(), c.expected);
      });
    }

    test('calls the actuator health endpoint', () async {
      Uri? requested;
      final client = HealthClient(
        baseUrl: 'http://api.test',
        httpClient: MockClient((request) async {
          requested = request.url;
          return http.Response('{"status":"UP"}', 200);
        }),
      );

      await client.fetchStatus();

      expect(requested, Uri.parse('http://api.test/actuator/health'));
    });

    testWidgets('down when the API does not answer in time', (tester) async {
      final client = HealthClient(
        baseUrl: 'http://api.test',
        httpClient: MockClient((_) => Completer<http.Response>().future),
      );
      ApiStatus? status;

      unawaited(client.fetchStatus().then((value) => status = value));
      await tester.pump(HealthClient.timeout + const Duration(seconds: 1));

      expect(status, ApiStatus.down);
    });
  });
}

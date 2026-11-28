import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:keepcard_customer/src/api/health_client.dart';
import 'package:keepcard_customer/src/app.dart';
import 'package:keepcard_customer/src/config.dart';

void main() {
  testWidgets('home screen shows the API status', (tester) async {
    final healthClient = HealthClient(
      baseUrl: AppConfig.defaultApiBaseUrl,
      httpClient: MockClient((_) async => http.Response('{"status":"UP"}', 200)),
    );

    await tester.pumpWidget(
      KeepCardApp(
        config: const AppConfig(apiBaseUrl: AppConfig.defaultApiBaseUrl),
        healthClient: healthClient,
      ),
    );
    expect(find.text('Verificando API…'), findsOneWidget);

    await tester.pumpAndSettle();
    expect(find.text('keep·card'), findsOneWidget);
    expect(find.text('API online'), findsOneWidget);
  });
}

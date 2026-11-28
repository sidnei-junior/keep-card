import 'package:flutter_test/flutter_test.dart';
import 'package:integration_test/integration_test.dart';
import 'package:keepcard_customer/src/app.dart';
import 'package:keepcard_customer/src/config.dart';

const _expectOnline = bool.fromEnvironment('E2E_EXPECT_API_ONLINE');

void main() {
  IntegrationTestWidgetsFlutterBinding.ensureInitialized();

  testWidgets('app starts and shows the real API status', (tester) async {
    await tester.pumpWidget(KeepCardApp(config: AppConfig.fromEnvironment()));
    await tester.pumpAndSettle(const Duration(seconds: 5));

    expect(find.text('keep·card'), findsOneWidget);
    expect(find.text(_expectOnline ? 'API online' : 'API offline'), findsOneWidget);
  });
}

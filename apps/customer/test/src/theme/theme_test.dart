import 'package:flutter_test/flutter_test.dart';
import 'package:keepcard_customer/src/config.dart';
import 'package:keepcard_customer/src/theme/theme.dart';
import 'package:keepcard_customer/src/theme/tokens.dart';

void main() {
  test('theme uses the style guide colors and fonts', () {
    final theme = keepCardTheme();

    expect(theme.useMaterial3, isTrue);
    expect(theme.colorScheme.primary, KeepCardColors.accent);
    expect(theme.colorScheme.onPrimary, KeepCardColors.onAccent);
    expect(theme.colorScheme.surface, KeepCardColors.surface);
    expect(theme.scaffoldBackgroundColor, KeepCardColors.cream);
    expect(theme.textTheme.headlineMedium?.fontFamily, KeepCardFonts.display);
    expect(theme.textTheme.bodyLarge?.fontFamily, KeepCardFonts.text);
  });

  test('config defaults to the local API', () {
    expect(AppConfig.fromEnvironment().apiBaseUrl, AppConfig.defaultApiBaseUrl);
  });
}

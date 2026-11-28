import 'package:material_ui/material_ui.dart';

import 'tokens.dart';

TextStyle _display(double size) => TextStyle(
  fontFamily: KeepCardFonts.display,
  fontSize: size,
  fontWeight: FontWeight.w700,
  fontVariations: const [FontVariation.weight(700)],
  color: KeepCardColors.ink,
);

TextStyle _text(double size, FontWeight weight) => TextStyle(
  fontFamily: KeepCardFonts.text,
  fontSize: size,
  fontWeight: weight,
  fontVariations: [FontVariation.weight(weight.value.toDouble())],
  color: KeepCardColors.ink,
);

/// The light Material 3 theme built from the style guide tokens.
ThemeData keepCardTheme() {
  const colorScheme = ColorScheme(
    brightness: Brightness.light,
    primary: KeepCardColors.accent,
    onPrimary: KeepCardColors.onAccent,
    primaryContainer: KeepCardColors.accentSoft,
    onPrimaryContainer: KeepCardColors.accentStrong,
    secondary: KeepCardColors.success,
    onSecondary: KeepCardColors.onAccent,
    error: KeepCardColors.alert,
    onError: KeepCardColors.onAccent,
    surface: KeepCardColors.surface,
    onSurface: KeepCardColors.ink,
    onSurfaceVariant: KeepCardColors.inkMuted,
    outline: KeepCardColors.line,
  );

  return ThemeData(
    useMaterial3: true,
    colorScheme: colorScheme,
    scaffoldBackgroundColor: KeepCardColors.cream,
    fontFamily: KeepCardFonts.text,
    textTheme: TextTheme(
      displaySmall: _display(36),
      headlineMedium: _display(28),
      titleLarge: _display(22),
      titleMedium: _text(16, FontWeight.w800),
      bodyLarge: _text(16, FontWeight.w400),
      bodyMedium: _text(14, FontWeight.w600),
      labelLarge: _text(14, FontWeight.w800),
    ),
    cardTheme: const CardThemeData(
      color: KeepCardColors.surface,
      elevation: 0,
      margin: EdgeInsets.zero,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.all(Radius.circular(18)),
        side: BorderSide(color: KeepCardColors.line),
      ),
    ),
    filledButtonTheme: FilledButtonThemeData(
      style: FilledButton.styleFrom(minimumSize: const Size(44, 44), shape: const StadiumBorder()),
    ),
  );
}

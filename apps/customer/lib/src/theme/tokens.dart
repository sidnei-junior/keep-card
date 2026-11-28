import 'package:material_ui/material_ui.dart';

/// Colors from the style guide (`docs/design/style-guide.md`).
abstract final class KeepCardColors {
  /// Page background.
  static const cream = Color(0xFFF6EFE4);

  /// Cards, panels and navigation bars.
  static const surface = Color(0xFFFFFBF5);

  /// Borders and dividers.
  static const line = Color(0xFFE8D9C4);

  /// Main text.
  static const ink = Color(0xFF3B2418);

  /// Secondary text; the lightest color allowed for text on [cream] or [surface].
  static const inkMuted = Color(0xFF6E5040);

  /// Primary buttons, links and the stamp card.
  static const accent = Color(0xFF8A3E1E);

  /// Pressed or hovered [accent].
  static const accentStrong = Color(0xFF5E2810);

  /// Badges and chips on light surfaces.
  static const accentSoft = Color(0xFFF1DCC8);

  /// Text and icons on [accent].
  static const onAccent = Color(0xFFFFF8EE);

  /// Errors and warnings.
  static const alert = Color(0xFFA3401A);

  /// Success states.
  static const success = Color(0xFF5B6E4A);
}

/// Font families bundled in `assets/fonts`.
abstract final class KeepCardFonts {
  /// Titles and balances.
  static const display = 'Fraunces';

  /// Body text and UI.
  static const text = 'Nunito';
}

# customer

keep-card app for customers, built with [Flutter](https://flutter.dev/) for Android and web (iOS later). See [ADR 0003](../../docs/adr/0003-frontends.md) and the [style guide](../../docs/design/style-guide.md).

## Stack

| What | Choice |
| --- | --- |
| Framework | Flutter 3.50 (stable), Dart 3.14 |
| UI | Material 3 (`material_ui`) with the style guide theme in [`lib/src/theme/`](./lib/src/theme/) |
| Fonts | Fraunces and Nunito, bundled in [`assets/fonts/`](./assets/fonts/) (SIL Open Font License) |
| HTTP | `package:http` |

## Requirements

- Flutter SDK (stable). Windows: clone `https://github.com/flutter/flutter.git` (branch `stable`) and add its `bin` folder to `PATH`; then `flutter doctor`.
- Web: Chrome.
- Android (optional locally): Android Studio with the Android SDK, or a device. CI builds the Android app.

## Running

From this folder (`apps/customer`):

```bash
flutter pub get
flutter run -d chrome
```

Android emulator, pointing at the API on your machine:

```bash
flutter run -d emulator-5554 --dart-define=API_BASE_URL=http://10.0.2.2:8080
```

## Configuration

Values are passed at build time with `--dart-define`.

| Define | Default | Description |
| --- | --- | --- |
| `API_BASE_URL` | `http://localhost:8080` | API base URL (`10.0.2.2` reaches the host from the Android emulator) |

The web app calls the API from the browser, so the API must allow its origin (`CORS_ALLOWED_ORIGIN_PATTERNS` in the [API configuration](../api/README.md#configuration)).

## Commands

| Command | Description |
| --- | --- |
| `flutter analyze` | Static analysis |
| `dart format .` | Format code |
| `flutter test` | Widget and unit tests |
| `flutter build web` | Web build in `build/web` |
| `flutter build apk` | Android build |

## Project layout

```
lib/main.dart          entry point
lib/src/app.dart       MaterialApp with the theme
lib/src/config.dart    --dart-define settings
lib/src/api/           API clients
lib/src/home/          home screen
lib/src/theme/         style guide tokens and ThemeData
```

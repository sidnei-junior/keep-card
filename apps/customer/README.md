# customer

keep-card app for customers, built with [Flutter](https://flutter.dev/) for Android and web (iOS later). See [ADR 0003](../../docs/adr/0003-frontends.md) and the [style guide](../../docs/design/style-guide.md).

## Stack

| What | Choice |
| --- | --- |
| Framework | Flutter 3.50 (stable), Dart 3.14 |
| UI | Material 3 (`material_ui`) with the style guide theme in [`lib/src/theme/`](./lib/src/theme/) |
| Fonts | Fraunces and Nunito, bundled in [`assets/fonts/`](./assets/fonts/) (SIL Open Font License) |
| HTTP | `package:http` |
| Session | JWT from the API kept with `flutter_secure_storage`; restored and checked against `/api/auth/me` at startup |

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
| `GOOGLE_WEB_CLIENT_ID` | empty | Google OAuth web client id; empty hides "Entrar com Google" ([setup](../../docs/google-sign-in.md)) |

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
lib/src/auth/          sign-up, login, Google sign-in, session (AuthController) and their screens
lib/src/home/          home screen
lib/src/theme/         style guide tokens and ThemeData
```

## Quality gates

Rules every change to the customer app must meet.

| Gate | Tool | Rule |
| --- | --- | --- |
| Formatting | `dart format` (page width 120) | No diff |
| Static analysis | `flutter analyze` with `flutter_lints`, strict casts/inference/raw types and extra rules in [`analysis_options.yaml`](./analysis_options.yaml) (including `public_member_api_docs`) | Zero issues, infos included |
| Unit and widget tests | `flutter_test` | Files in `test/`, mirroring `lib/` |
| Coverage | [`tool/check_coverage.dart`](./tool/check_coverage.dart) over `coverage/lcov.info` | **≥ 80%** line coverage over `lib/` |
| Integration (E2E) | `integration_test` on Chrome via `flutter drive` | Files in `integration_test/` |

### Commands

| Command | Description |
| --- | --- |
| `dart format --output=none --set-exit-if-changed .` | Check formatting |
| `flutter analyze` | Static analysis |
| `flutter test` | Unit and widget tests |
| `flutter test --coverage && dart run tool/check_coverage.dart` | Tests with the coverage minimum |
| See below | Integration test on Chrome |

### Integration test (web)

Needs [ChromeDriver](https://developer.chrome.com/docs/chromedriver) matching your Chrome version, e.g. `npx @puppeteer/browsers install chromedriver@stable`. Start it with `chromedriver --port=4444`, then:

```bash
flutter drive --driver=test_driver/integration_test.dart --target=integration_test/app_test.dart \
  -d web-server --browser-name=chrome --headless --dart-define=API_BASE_URL=http://127.0.0.1:1
```

That expects "API offline" on the login screen. To test against the running API, including a real sign-up, use `--web-hostname=localhost --dart-define=API_BASE_URL=http://localhost:8080 --dart-define=E2E_EXPECT_API_ONLINE=true`.

### CI

[`customer.yml`](../../.github/workflows/customer.yml) runs on every pull request and on pushes to `main`, only when `apps/customer/` or the workflow changes. It pins the Flutter version in `FLUTTER_VERSION`.

| Job | Runs |
| --- | --- |
| Format and analyze | `dart format` check and `flutter analyze` |
| Tests and coverage | `flutter test --coverage` and the 80% minimum |
| Integration (Chrome) | `flutter drive` on headless Chrome, expecting "API offline" |
| Build web and Android | `flutter build web` and `flutter build apk --debug` |
| `customer-gate` | Always; the required check in `main` branch protection |
| Build for GitHub Pages / Deploy to GitHub Pages | On pushes to `main` after every other job passes: a release web build with `--base-href /keep-card/`, `API_BASE_URL=https://<API_HOST>` and `GOOGLE_WEB_CLIENT_ID`, published to https://sidnei-junior.github.io/keep-card/. Skipped until the `API_HOST` repository variable exists ([production guide](../../docs/production.md)) |

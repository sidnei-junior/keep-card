# Google sign-in setup

Customers can sign in with Google in the customer app (web and Android). The app gets a Google **ID token** and sends it to `POST /api/auth/google`; the API verifies it and returns its own JWT (see [ADR 0004](./adr/0004-authentication.md)).

Google sign-in stays hidden in the app and answers `503 google-sign-in-disabled` in the API until the client ids below are configured. Everything here is free.

## 1. Create the Google Cloud project

1. Open the [Google Cloud Console](https://console.cloud.google.com/) and create a project, e.g. `keep-card`.
2. Go to **APIs & Services → OAuth consent screen** (Google Auth Platform → Branding):
   - App name `keep·card`, your support email, developer contact email.
   - Audience **External**. While the app is in *Testing*, add your Google account under **Test users**.
   - Scopes: the default `openid`, `email` and `profile` are enough.

## 2. Create the OAuth clients

Go to **APIs & Services → Credentials → Create credentials → OAuth client ID**.

### Web client (required)

- Application type: **Web application**, name `keep-card web`.
- **Authorized JavaScript origins**: `http://localhost`, `http://localhost:5173` (local web app) and, later, the production URL of the customer web app.
- No redirect URIs are needed.
- Copy the **client id** (`…apps.googleusercontent.com`). This is the *web client id*.

### Android client (for the Android app)

- Application type: **Android**, name `keep-card android`.
- Package name: `com.keepcard.keepcard_customer`.
- **SHA-1** of the signing key. For the debug key:

  ```bash
  keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android
  ```

  The release key gets its own Android client later.

The Android app asks Google for ID tokens issued to the **web client id** (`serverClientId`), so the API only needs the web client id. The Android client just has to exist for the package and SHA-1.

## 3. Configure keep-card

| Where | Setting | Value |
| --- | --- | --- |
| API | `GOOGLE_CLIENT_IDS` | The web client id (comma-separate more ids if needed) |
| Customer app | `--dart-define=GOOGLE_WEB_CLIENT_ID=…` | The same web client id |

Run locally:

```bash
# apps/api
GOOGLE_CLIENT_IDS=<web client id> ./gradlew bootRun

# apps/customer (the port must be an authorized origin)
flutter run -d chrome --web-port 5173 --dart-define=GOOGLE_WEB_CLIENT_ID=<web client id>
```

The client id is not a secret; still, keep it in environment configuration rather than in code.

## How accounts are matched

1. An account already linked to the Google account (`google_subject`) signs in.
2. Otherwise, an account with the same email gets the Google account linked; Google verified the email, so it is the same person.
3. Otherwise, a new customer account is created (no password) and `AccountRegistered` creates its customer profile.

Tokens with an unverified email, another audience, another issuer or an invalid signature are rejected with `401 invalid-google-token`.

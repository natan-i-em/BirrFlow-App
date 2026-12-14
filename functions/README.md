# Dinar Express API

This Express API runs on Render's free web-service tier, so Cloud Functions and
the Firebase Blaze plan are not required. Firebase Authentication, App Check,
and Firestore remain in use on the Android app's existing Firebase project.

The API exposes `/v1/cfo/answer` and `/v1/receipt/verify`. Both endpoints require
a valid Firebase ID token and a valid App Check token for the configured Android
Firebase app. Gemini and Links.et credentials are kept in Render environment
variables, never in the Android build.

## Deploy on Render

1. Push this repository to GitHub and connect it to Render.
2. Create a Blueprint deployment from the repository. Render reads `render.yaml`
   and creates a free web service using `functions` as its root directory.
3. In the Render service's Environment settings, set these secret values:
   - `GEMINI_API_KEY`
   - `LINKS_ET_API_KEY`
   - `FIREBASE_SERVICE_ACCOUNT_JSON`
4. Create a dedicated Google Cloud service account for the API, grant it only the
   Firestore permissions needed for the quota documents (for example
   `roles/datastore.user`), and paste its JSON key into
   `FIREBASE_SERVICE_ACCOUNT_JSON`. Do not commit the key or paste it into chat.
   Revoke and replace the key if it is ever exposed.
5. Add the Android app to Firebase App Check with Play Integrity. Add the SHA-256
   certificate for the website-distributed APK. For local debug builds, register
   the App Check debug token shown in Android Studio's log. Do not ship a debug
   build or commit a debug token. Since the app is distributed outside Google
   Play, test App Check on the actual signed sideloaded APK before release.
6. Confirm the Render health check at `/health` is passing. The free instance can
   sleep while idle, so the first request after inactivity may take longer.

`FIREBASE_PROJECT_ID` and `FIREBASE_APP_ID` are public app configuration values
already set in `render.yaml`. The service verifies both the Firebase user token
and that the App Check token belongs to this Android app.

## Build the Android app for the deployed service

Use the HTTPS URL shown by Render; do not include a trailing slash:

```powershell
.\gradlew.bat :app:assembleDebug -PdinarApiBaseUrl=https://your-service.onrender.com
.\gradlew.bat :app:assembleRelease -PdinarApiBaseUrl=https://your-service.onrender.com
```

The release command still requires the existing Android signing environment
variables. Never put signing passwords or provider keys in Gradle properties.

## Firestore and usage limits

The `_serverFunctionQuotas` collection stores daily counters. Update the existing
Firestore security rules so clients cannot read or modify those documents, and
ensure no broad wildcard rule grants access to them. Enable a Firestore TTL policy
on `expiresAt` to remove expired quota documents.

- Gemini: at most 100 requests per authenticated account per UTC day.
- Receipt verification: at most 25 requests per authenticated account per UTC day.
- Request bodies and provider responses are size-bounded; receipt URLs are
  restricted to supported HTTPS banking domains.

Firebase Spark quotas still apply to Auth and Firestore usage. Render's free
service also has usage limits and may sleep when idle.

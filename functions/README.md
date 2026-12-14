# Dinar Express API

This Express API runs on Render's free web-service tier, so Cloud Functions and
the Firebase Blaze plan are not required. The Android app keeps using Firebase
Authentication and App Check, and the API verifies both tokens.

## Test with the free Gemini API tier

1. Push this repository to GitHub and connect it to Render.
2. Create a Blueprint deployment from the repository. Render reads `render.yaml`
   and creates a free web service using `functions` as its root directory.
3. In the Render service's Environment settings, set `GEMINI_API_KEY` to the key
   created in Google AI Studio. Add `LINKS_ET_API_KEY` only if you also want to
   test receipt verification.
4. Confirm the Render health check at `/health` is passing.
5. Use the HTTPS URL shown by Render to build and install a debug APK:

   ```powershell
   .\gradlew.bat :app:assembleDebug -PdinarApiBaseUrl=https://your-service.onrender.com
   ```

Use dummy financial data for free-tier testing. Google may use data submitted to
unpaid Gemini services to improve its products, so don't send real or sensitive
financial information.

The test deployment uses process-local request limits because it has no Cloud
service account. Those limits reset whenever Render restarts or sleeps the
service; they are for testing, not production abuse or cost protection. The
Render free service can also sleep while idle, making the first request slower.

## Optional persistent quotas

To keep quota counters across restarts, create a dedicated Google Cloud service
account, grant only the Firestore permissions needed for quota documents (for
example `roles/datastore.user`), and add its JSON key as the Render secret
`FIREBASE_SERVICE_ACCOUNT_JSON`. Never commit the key or paste it into chat.
When this variable is configured, the API stores quotas in Firestore.

The `_serverFunctionQuotas` collection stores daily counters. Update the existing
Firestore security rules so clients cannot read or modify those documents, and
ensure no broad wildcard rule grants access to them. Enable a Firestore TTL policy
on `expiresAt` to remove expired quota documents.

## App Check and release builds

`FIREBASE_PROJECT_ID` and `FIREBASE_APP_ID` are public app configuration values
already set in `render.yaml`. Register the Android app in Firebase App Check with
Play Integrity and add the SHA-256 certificate for the signed APK. Since the app
is distributed outside Google Play, test App Check on the actual signed
sideloaded APK. For local debug builds, register the App Check debug token shown
in Android Studio's log; never ship a debug build or commit a debug token.

After App Check and the backend are ready, build a release APK with the Render
URL. The release command still requires the existing Android signing environment
variables. Never put signing passwords or provider keys in Gradle properties.

```powershell
.\gradlew.bat :app:assembleRelease -PdinarApiBaseUrl=https://your-service.onrender.com
```

The service allows up to 100 Gemini and 25 receipt-verification requests per
authenticated account per UTC day. Request bodies and provider responses are
size-bounded; receipt URLs are restricted to supported HTTPS banking domains.
Firebase Spark quotas still apply to Auth and Firestore usage.

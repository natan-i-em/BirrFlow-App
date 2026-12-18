# Dinar API on Cloudflare Workers

The Cloudflare Worker provides the same HTTPS routes as the Render API and uses
Cloudflare D1 for persistent daily quotas. The free Workers plan currently
includes 100,000 Worker requests per day; D1 is also subject to its own free
usage limits. Review the current Cloudflare limits before production use.

The Worker validates Firebase Auth ID tokens and Firebase App Check tokens with
Firebase's published signing keys. It then requires the App Check token's app ID
to match Dinar's Android Firebase app. Provider API keys are Worker secrets, not
APK configuration.

## One-time setup

From PowerShell in the repository:

1. Install the Cloudflare CLI dependencies:

   ```powershell
   npm --prefix worker ci
   ```

2. Authenticate with your own Cloudflare account:

   ```powershell
   cd worker
   .\node_modules\.bin\wrangler.cmd login
   .\node_modules\.bin\wrangler.cmd whoami
   ```

3. Create the free D1 database:

   ```powershell
   .\node_modules\.bin\wrangler.cmd d1 create dinar-api-quotas
   ```

   The database ID for this account is already recorded in `wrangler.toml`.
   If you create the database under another Cloudflare account, replace it with
   the UUID returned by Wrangler.

4. Apply the schema and set provider keys as encrypted Worker secrets. Wrangler
   prompts for each secret value; never place them in source or commit them.

   ```powershell
   .\node_modules\.bin\wrangler.cmd d1 migrations apply dinar-api-quotas --remote
   .\node_modules\.bin\wrangler.cmd secret put GEMINI_API_KEY
   .\node_modules\.bin\wrangler.cmd secret put LINKS_ET_API_KEY
   ```

5. Deploy the Worker:

   ```powershell
   .\node_modules\.bin\wrangler.cmd deploy
   ```

The deployment URL for the configured account is
`https://dinar-api.natnaelworkneh34.workers.dev`. The Android app defaults to
this URL. If you deploy under another Cloudflare account, use the URL Wrangler
prints and pass it at Android build time.

## Android build

If you deployed under a different account, pass the URL Wrangler printed:

```powershell
.\gradlew.bat :app:assembleDebug -PdinarApiBaseUrl=https://dinar-api.<your-account-subdomain>.workers.dev
```

In Firebase Console, configure App Check for the Android app and Play Integrity.
Add the certificate SHA-256 for any APK distributed outside Google Play and test
App Check using that signed sideloaded APK. For local debug builds, register the
debug token shown in Android Studio's log. Do not ship a debug build or commit a
debug token.

Use dummy financial data with Gemini's free AI Studio tier. Google may use
unpaid-service prompts and responses to improve its products, and the free tier
is for development/testing, not a public consumer release.

## Routes and limits

- `GET /health`
- `POST /v1/cfo/answer`
- `POST /v1/receipt/verify`
- Both POST routes require a Firebase Auth ID token and a Firebase App Check
  token belonging to this Android app.
- Daily limits: 100 AI calls and 25 receipt calls per authenticated account.
- D1 cleanup runs daily and removes quota rows older than 30 days.

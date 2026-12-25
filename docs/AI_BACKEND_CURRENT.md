# Current AI Backend

Last verified: 2026-12-24, against the code. The consoles and the hosted settings were not checked.

## What it is for

Two Supabase Edge Functions stand between the app and the AI providers. `generate-note` turns a word into a full card. `suggest-words` proposes words for a situation. The app never calls a provider and holds no provider key (ADR 0007). The backend does not store the user's cards; they live only in `HelloDb`.

## Start here

- `supabase/functions/generate-note/index.ts`: one request from start to end. `suggest-words` does the same without the note cache.
- `supabase/functions/_shared/providers.ts`: the providers, their order and their waits.
- `FunctionsReplyMapper.kt`: what each status code becomes in the app.

## Rules

### Who can ask

- A request needs a Supabase session and a Firebase App Check token. The gateway checks the session first (`verify_jwt`), and the function checks both before it reads the body.
- The first AI call creates an anonymous user; the start of the app never does (ADR 0009). When a session cannot be refreshed, the app does not create a new user, because that would lose the old one and its credits.
- Linking Google keeps the same user. If that Google account already belongs to another user, the app signs in to that one, and the credits are the ones of that user (ADR 0006).
- App Check accepts only tokens of this Firebase project. Debug builds use the debug provider, and the token of each install must be registered with `scripts/appcheck-register <serial>`. Release builds use Play Integrity.

### Credits

- One request that the cache does not answer costs one credit. It is taken before the providers are called and never given back, even when the word is refused or every provider fails (ADR 0008).
- The allowance is per user and per UTC day, and both functions share it. It is `DAILY_ALLOWANCE` in the secrets of the project, or 5 when that is missing or not a valid number. The day changes at 00:00 UTC, 19:00 in Lima.
- A credit is added in a single SQL update, only while the user is below the allowance. So requests at the same time cannot go over it.
- **Only the service role can run `consume_generation`.** It takes a user id, so a signed-in user who could call it could spend the credits of someone else.
- The tables have row level security with no policies, and `anon` and `authenticated` have no rights on them.
- `generation_events` is only telemetry. Never count credits with it.

### Note cache

- All users share it. A note from the cache is free, also for a user with no credits left.
- The key is made from the text and the other options of the request, plus `PROMPT_VERSION` and `SCHEMA_VERSION`. Capital letters and extra spaces do not matter. Raising one of the versions leaves every older entry unused.
- A note does not expire. A refused word expires after 24 hours.
- When a note breaks a rule of ours, the app asks once more and sends the broken rules in `previous_issues`. That request does not read the cache, costs another credit, and its answer takes the place of the one in the cache.

### Providers

- They are tried in the order of `PROVIDER_CHAIN`, each one once at most, until one gives a valid answer. Every answer is checked against the schema.
- After a `429`, a provider rests: for the time in a valid `Retry-After`, up to 24 hours, or for its own default. The rest is saved in `provider_state`, so both functions respect it.
- Any other failure moves on to the next provider for this request only.
- The app waits 100 seconds. The timeouts of the three providers add up to 90, so a slower chain needs a longer wait in `SupabaseFunctionsTransport`.

### The contract with the app

- A refused word is a `200` with `success: false`, not an error. Its `error.message` is in Spanish, and its `error.code`, when there is one, is one of `REFUSAL_CODES`.
- `meta` carries the credits left and the time of the reset. Settings shows the last ones the app received (`SETTINGS_CURRENT.md`). `meta` is `null` when the function fails before it knows the credits.

## Failures

The last column is what happens to a card that waits for its note, with three attempts at most. `CAPTURE_CURRENT.md` §Failures says what the user sees.

| Status | `error.code` | Exception in the app | The card |
|---|---|---|---|
| `400` | `invalid_request` | `IllegalArgumentException` | Tried again |
| `401` | `app_check_rejected`, `unauthorized` | `AppCheckRejectedException` | Fails |
| `401` | None, from the gateway | `SessionExpiredException` | Tried again |
| `402` | `credits_exhausted`, with `reset_at` | `GenerationCreditsExhaustedException` | Fails |
| `405` | `invalid_request` | `IOException` | Tried again |
| `500` | `misconfigured`, `internal` | `IOException` | Tried again |
| `503` | `providers_exhausted`, `credits_unavailable`, with `retry_after` | `IOException` | Tried again |

- **The credits cannot be checked**: `503`, and no provider is called.
- **The cache cannot be read**: the request goes on as if the note were not there, and costs a credit.
- **The cache or the telemetry cannot be written**: the user still gets the answer.
- A failed `suggest-words` is not tried again by itself (`SUGGEST_CURRENT.md`).

## Limits

- Clearing the data of the app creates a new anonymous user with a full allowance. Only a linked Google account keeps its count.
- Each new attempt is a new request. When every provider is down, one capture can cost three credits.
- The app ignores `retry_after`. A card waits with WorkManager's own times, from five minutes.
- A `400` is tried again although it fails the same way each time.
- A request refused for lack of credits leaves no row in `generation_events`.

## Not in the code

### Signing certificates

Google Sign-In and Play Integrity depend on the certificate of the installed app. Play replaces the upload signature with its own.

| Certificate | Signs | Read its fingerprint |
|---|---|---|
| Debug | Debug builds | `keytool -list -v` on `~/.android/debug.keystore` |
| Upload | Release builds installed by hand, uploads to Play | `keytool -list -v` on the keystore named in `keystore.properties` |
| Play App Signing | Everything installed from Play | The app signing page in Play Console |

Compare them with the fingerprints registered for the Android app in the Firebase console. To read the certificate of an installed app, pull its `base.apk` and run:

```
apksigner verify --print-certs --min-sdk-version 24 --max-sdk-version 36 base.apk
```

The version range skips a newer signature block that `apksigner` could not read on the Play build.

### Configuration

| Where | What |
|---|---|
| Function secrets | `GROQ_API_KEY`, `GEMINI_API_KEY`, `OPENROUTER_API_KEY`, `FIREBASE_PROJECT_NUMBER`, `DAILY_ALLOWANCE`. Names are in `supabase/functions/.env.example` |
| `supabase/config.toml` | Local stack: token check, anonymous sign-in and its limit of 10 per hour per IP, account linking, Google client ids |
| `local.properties` | `supabase.url` and `supabase.publishableKey`. Debug falls back to the local stack; a release build fails without them |
| GitHub secrets | `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY`, used by the release build and the heartbeat |

`.github/workflows/supabase-heartbeat.yml` runs a small query every day so the free project is not paused for inactivity.

### Run it locally

1. Copy `supabase/functions/.env.example` to `supabase/functions/.env` and fill in the keys. Git ignores that file.
2. Run `supabase start`, then `supabase functions serve --env-file supabase/functions/.env`.
3. Remove `supabase.url` and `supabase.publishableKey` from `local.properties`, or point them at the local stack.
4. Run `adb reverse tcp:54321 tcp:54321` after every emulator boot, then register the App Check token.
5. Capture a word. Capture calls the backend in every build; `Suggest` uses canned data in debug.

Run the checks with `deno task --cwd supabase/functions check`.

### Deploy

No workflow deploys the backend. The owner does it by hand, after testing on the local stack: first `supabase db push` for new migrations, then `supabase functions deploy <name>` for each changed function. A change in `_shared/` needs both functions deployed. Secrets are set with `supabase secrets set`.

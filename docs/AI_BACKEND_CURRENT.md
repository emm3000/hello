# Current AI Backend

| Field | Value |
|---|---|
| Status | Active |
| Role | Factual feature reference |
| Scope | The two Supabase Edge Functions behind AI generation, their database, and how the app calls them |
| Source of Truth | No |
| Read this when | You touch AI generation, the daily allowance, App Check, the anonymous session or `supabase/` |
| Last verified | 2026-12-24, against the code. Console and hosted settings were not checked |

## Summary

Every real AI call goes from the app to a Supabase Edge Function, and from there to an AI provider. The app holds no provider key. `generate-note` turns a captured word into a full card. `suggest-words` proposes words for a situation. The server owns the prompts, the provider chain, a shared note cache and a daily allowance per user.

The backend never stores cards. They live only in `HelloDb` on the device.

## Request flow

1. The app makes sure it has a Supabase session and gets a Firebase App Check token.
2. It posts to the function with both. The Supabase gateway checks the session token (`verify_jwt = true`).
3. The function checks, in order: the method, the session, App Check, the body.
4. `generate-note` looks in the cache. A hit is returned at once and is free.
5. The function takes one credit. With none left it answers `402`.
6. It calls the providers in order until one returns valid output.
7. `generate-note` stores the answer in the cache. Both functions write a telemetry row and respond.

If the note breaks a `:domain` rule, `EnrichCapturedFlashcardUseCase` asks once more and sends the broken rules in `previous_issues`. That request skips the cache read, costs another credit and replaces the cached note.

## Components

Server code is in `supabase/functions/`. The handlers are `generate-note/index.ts` and `suggest-words/index.ts`. They share `_shared/`:

| File | Job |
|---|---|
| `appcheck.ts` | Verifies the App Check token against Firebase's public keys |
| `credits.ts` | Daily allowance, balance and telemetry rows |
| `cache.ts` | Cache key, read and write |
| `providers.ts`, `provider_state.ts` | Provider chain and saved cooldowns |
| `prompt.ts`, `schema.ts` | Prompts, request and response schemas, version numbers |
| `envelope.ts` | Response bodies and status codes |

App code is in `data/src/main/kotlin/com/emm/data/`:

| Class | Job |
|---|---|
| `RemoteFlashcardGenerationRepository` | Calls `generate-note` |
| `RemoteWordSuggestionRepository` | Calls `suggest-words` |
| `SupabaseFunctionsTransport` | Sends the request, with a 100-second timeout |
| `SupabaseSessionInitializer` | Creates or refreshes the session |
| `FunctionsReplyMapper` | Turns a status code into a result or an exception |
| `CreditsMetaReader` | Reads the remaining credits from a reply |

## Session and App Check

**Session.** The first AI call signs in anonymously, never app startup. The session is saved and refreshed when it is about to expire. A failed refresh does not create a new user, because that would lose the user's identity.

**Google account.** Linking keeps the same user id. If the Google account already belongs to another Supabase user, the app signs in to that user instead (`SupabaseAccountRepository`), and the allowance follows it.

**App Check.** The function accepts only a valid token issued for this Firebase project. Debug builds use the debug provider, and each install's token must be registered with `scripts/appcheck-register <serial>`. Release builds use Play Integrity.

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

## Providers

The chain is `PROVIDER_CHAIN` in `providers.ts`:

| Order | Provider | Model | Timeout | Default cooldown after `429` |
|---|---|---|---|---|
| 1 | Groq | `openai/gpt-oss-120b` | 15 s | 1 minute |
| 2 | Gemini | `gemini-3.1-flash-lite` | 30 s | Until midnight in Los Angeles |
| 3 | OpenRouter | `minimax/minimax-m3:free` | 45 s | 1 hour |

- Each provider is tried at most once per request.
- After a `429`, a valid `Retry-After` header replaces the default cooldown, up to 24 hours. The cooldown is saved in `provider_state`, so both functions respect it.
- Any other failure, a missing key or invalid output moves on to the next provider for this request only.
- Gemini gets a strict JSON schema. The other two get the schema inside the prompt. Every answer is validated before it is used.

## Credits and daily allowance

One request that passes the cache costs one credit. It is taken before the provider call and never given back, even if the word is refused or every provider fails.

- The allowance is `DAILY_ALLOWANCE` per user per UTC day, shared by both functions. A missing or invalid value means 5. The hosted value lives in the project's secrets.
- The day changes at 00:00 UTC, which is 19:00 in Lima.
- `consume_generation` adds one only while the count is below the allowance, in a single SQL update. Parallel requests cannot go over it.
- If the credit cannot be checked, the function answers `503` and calls no provider.
- Cached notes are still served with no credits left.

Only the service role can run `consume_generation`. It takes a user id as a parameter, so a signed-in user who could call it could spend someone else's day.

Settings shows the balance from the last reply; see `SETTINGS_CURRENT.md`.

## Data model

The tables are defined in `supabase/migrations/`. Row level security is on with no policies, and `anon` and `authenticated` have no table privileges.

| Table | Holds |
|---|---|
| `note_cache` | Generated notes and refusals, shared by all users |
| `daily_usage` | Credits used, one row per user per UTC day |
| `generation_events` | Telemetry: cache hits, generated answers and provider failures. Never used to count credits |
| `provider_state` | When each provider can be used again |

### Cache key

The key is a SHA-256 of `user_text`, `input_type`, `learning_goal`, `level_band`, `register`, `domain`, `PROMPT_VERSION` and `SCHEMA_VERSION`. The text is trimmed, lowercased and its spaces collapsed. `previous_issues` is not part of the key.

Notes do not expire. Refusals expire after 24 hours. Raising either version number makes every older entry unreachable.

## API contract

Both functions accept only `POST /functions/v1/<name>` with `Authorization: Bearer <session token>`, `X-Firebase-AppCheck: <token>` and a JSON body. The exact limits are in `schema.ts`.

| Function | Request fields | `200` body |
|---|---|---|
| `generate-note` | `input_type`, `user_text` (required); `learning_goal`, `level_band`, `register`, `domain`, `previous_issues` | `success`, `data`, `error`, `meta` |
| `suggest-words` | `recent_words` (required); `excluded_situations`, `excluded_words` | `situation`, `words`, `meta` |

A refused word is a `200` with `success: false`. `error.message` is in Spanish and `error.code`, when present, is one of `REFUSAL_CODES`.

`meta` has `cached`, `provider`, `model`, `credits_remaining`, `reset_at`, `prompt_version` and `schema_version`. It is `null` when the function fails before it knows the balance.

Errors use the `success`, `data`, `error`, `meta` shape in both functions. The last column is what `FlashcardEnrichmentWorker` does, with at most three attempts.

| Status | `error.code` | Exception in the app | Card enrichment |
|---|---|---|---|
| `400` | `invalid_request` | `IllegalArgumentException` | Retries |
| `401` | `app_check_rejected`, `unauthorized` | `AppCheckRejectedException` | Fails |
| `401` | None, from the gateway | `SessionExpiredException` | Retries |
| `402` | `credits_exhausted`, with `reset_at` | `GenerationCreditsExhaustedException` | Fails |
| `405` | `invalid_request` | `IOException` | Retries |
| `500` | `misconfigured`, `internal` | `IOException` | Retries |
| `503` | `providers_exhausted`, `credits_unavailable`, with `retry_after` | `IOException` | Retries |

The app ignores `retry_after`; retries use WorkManager's backoff, starting at five minutes. `suggest-words` is not retried automatically; see `SUGGEST_CURRENT.md`.

## Configuration

| Where | What |
|---|---|
| Function secrets | `GROQ_API_KEY`, `GEMINI_API_KEY`, `OPENROUTER_API_KEY`, `FIREBASE_PROJECT_NUMBER`, `DAILY_ALLOWANCE`. Names are in `supabase/functions/.env.example` |
| `supabase/config.toml` | Local stack: token check, anonymous sign-in and its limit of 10 per hour per IP, account linking, Google client ids |
| `local.properties` | `supabase.url` and `supabase.publishableKey`. Debug falls back to the local stack; a release build fails without them |
| GitHub secrets | `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY`, used by the release build and the heartbeat |

`.github/workflows/supabase-heartbeat.yml` runs a small query every day so the free project is not paused for inactivity.

## Run it locally

1. Copy `supabase/functions/.env.example` to `supabase/functions/.env` and fill in the keys. Git ignores that file.
2. Run `supabase start`, then `supabase functions serve --env-file supabase/functions/.env`.
3. Remove `supabase.url` and `supabase.publishableKey` from `local.properties`, or point them at the local stack.
4. Run `adb reverse tcp:54321 tcp:54321` after every emulator boot, then register the App Check token.
5. Capture a word. Capture calls the backend in every build; `Suggest` uses canned data in debug.

Run the checks with `deno task --cwd supabase/functions check`.

## Deploy

No workflow deploys the backend. The owner does it by hand, after testing on the local stack: first `supabase db push` for new migrations, then `supabase functions deploy <name>` for each changed function. A change in `_shared/` needs both functions deployed. Secrets are set with `supabase secrets set`.

## Known limits

- Clearing the app's data creates a new anonymous user with a full allowance. Only a linked Google account keeps its count.
- A retry is a new request. When every provider is down, one capture can cost three credits.

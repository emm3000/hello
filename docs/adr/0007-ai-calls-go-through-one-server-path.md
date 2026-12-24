# AI calls go through one server path

The app never calls an AI provider. It calls a Supabase Edge Function that owns the prompts, the output schemas, the provider chain, a shared note cache and the daily allowance. With a second path, the cache would miss requests and the allowance could not be enforced.

## Considered options

- **Firebase AI Logic inside the app, or as a fallback.** Used first and removed for the reason above. It also meant shipping an app release to improve a prompt.

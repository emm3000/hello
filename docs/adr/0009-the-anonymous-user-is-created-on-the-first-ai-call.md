# The anonymous user is created on the first AI call

Credits need a stable owner, so the first AI call signs in to Supabase anonymously. App startup never does, which keeps the app usable with no network and no account. Anonymous sign-ups can be scripted, so the function also verifies a Firebase App Check token before it spends anything.

## Consequences

Clearing the app's data creates a new user with a full allowance. Only a linked Google account keeps its count.

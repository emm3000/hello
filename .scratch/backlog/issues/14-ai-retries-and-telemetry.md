# 14: AI backend: retries that waste credits and refusals that leave no trace

Status: needs-triage
Device: none
Blocked by: None
**Branch:** fix/14-ai-retries

Three limits described in `docs/AI_BACKEND_CURRENT.md`. With every provider down, one capture can spend three credits. The app ignores `retry_after` and retries a `400`, which fails the same way each time. A `402` writes no `generation_events` row.

## Acceptance
- [ ] The owner has chosen which of the three to fix
- [ ] Each fix has a test that fails on the current behavior
- [ ] `deno task --cwd supabase/functions check` and `scripts/check` green

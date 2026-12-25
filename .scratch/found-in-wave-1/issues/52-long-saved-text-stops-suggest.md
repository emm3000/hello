# 52: Suggest: a long saved text stops every suggestion

Status: ready-for-agent
Device: emulator
Blocked by: None
**Branch:** fix/52-long-saved-text-stops-suggest

Found in ticket 48. The app sends the last 20 saved words to `suggest-words`, and the server refuses the whole request when one has more than 64 characters (`recent_words` in `supabase/functions/_shared/schema.ts`). Someone who saves a sentence gets no suggestions until 20 newer words push it out. Read in the code, not run.
The app is where it is corrected, so no deploy is needed: a text over the limit says little about the level of the user, so it is left out of the request.
Row 2.

## Acceptance
- [ ] The first comment proves the defect: a test shows the request the app sends today and the server schema refusing it
- [ ] A saved text over the limit is left out, and the shorter ones are still sent
- [ ] The other lists of the request (`excluded_situations`, `excluded_words`) are checked against the server limits in length and count; the comments say what each can reach, and any that can go over is corrected too
- [ ] Words saved in Suggest before one of them fails are enriched at once, not at the next launch
- [ ] The error screen does not blame the connection when the credits ran out; the copy is in both locales
- [ ] No file under `supabase/` changes; `docs/SUGGEST_CURRENT.md` matches; `scripts/check` green

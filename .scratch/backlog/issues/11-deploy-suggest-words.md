# 11: Backend: deploy suggest-words and try it with the real model

Status: ready-for-human
Device: none
Blocked by: None
**Branch:** none

On 2026-12-24 the deployed `suggest-words` dated from 2026-09-10, so the words-and-phrases mix and the exclusion list of 2026-11-02 were not live. Debug builds use canned suggestions, so they never show this. Steps are in `docs/AI_BACKEND_CURRENT.md`, Run it locally and Deploy.

## Acceptance
- [ ] The function works on the local stack
- [ ] After the deploy, a release build shows a situation with words and phrases
- [ ] A second batch repeats nothing from the first

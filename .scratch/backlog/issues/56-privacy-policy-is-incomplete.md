# 56: Privacy policy: say all that Suggest sends and what the daily words do

Status: ready-for-human
Device: none
Blocked by: None
**Branch:** none

`privacy-policy.md` is public, so the owner approves the text before it changes.
- It says that word suggestions send only recent card words. `RefreshSuggestedWordsUseCase` also sends the situations and the words already suggested. They come from the AI, not from the cards.
- It says that the notification permission is used only for the daily study reminder. The daily words notification uses it too, and preparing it can ask `suggest-words` for a new batch.

## Acceptance
- [x] The owner approved the exact text
- [x] The text about suggestions and daily words matches the code
- [ ] The owner compared the Play Data safety form with it
- [ ] It is live before the release that sends this data

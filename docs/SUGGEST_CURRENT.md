# Current Suggest

Last verified: 2026-12-24

## What it is for

The AI proposes an everyday situation with words and phrases for it, and the user picks the ones to save as cards. It opens from Today when nothing is due, from the end of a study session, and from the daily words notification.

A **batch** is one situation with its words.

## Start here

- `SuggestedWordsRefresher.kt`: when the AI is asked, and how a request ends.
- `RefreshSuggestedWordsUseCase.kt`: what is sent, what is dropped and what is stored.
- `SuggestViewModel.kt`: what the screen shows, and what Add does.

## Rules

### When the AI is asked

- One batch is stored, and the screen always shows that one (ADR 0015). Opening the screen asks for a new batch only when no stored word can be added.
- The request goes on if the user leaves the screen, but not if Android closes the app. Requests made while it runs are dropped when it ends, so two taps on "Try again" cost one request.
- Offline, no request is made.
- The daily words notification uses the same batch. A batch the user has not seen is announced again, with no request, while one of its words can still be added. Otherwise the work asks for a new one (`NOTIFICATIONS_CURRENT.md`).
- A batch counts as seen the first time the screen has words to show. Loading, offline, error and empty do not count. The first date is kept.

### What is asked for

- The prompt asks for 3 words and 3 phrases, one step above the level that the user's last 20 cards suggest. The app does not check how many come back.
- The history holds each stored situation and word. It is written with the batch, in one transaction, so a batch counts as shown even if nobody opened it. A new request first deletes what is older than 60 days.
- The request tells the AI to avoid the last 30 situations and 120 words of the history. These are also the most the server accepts (`schema.ts`), so raise them there first.
- A text that the server would refuse is left out: a saved word over 64 characters, a past situation over 200 or a past word over 120. One of them would make the whole request fail. The limits are in `WordSuggestionRequest.kt`.
- **A word of a new batch is dropped** when it is already a card in any deck, is in the history, comes twice, or has no translation. Accents and capital letters do not make a word different.
- When the stored batch is read, only the words that have become cards are left out. It must not be compared with the history: its own words are already there, so every batch would look empty and cause a new paid request.

### Adding words

- The words go to the deck that Capture would use (`CAPTURE_CURRENT.md` §Which deck).
- Each word is saved `PENDING` with its translation, and the AI fills in the rest later, as in Capture.
- A word already in that deck is skipped without a message. If all of them were, the screen says so, clears the selection and stays open.
- The user cannot select more words than the credits left, because each new card can cost one. If the balance is not known, there is no limit. The balance is shown only when the credits left are equal to or fewer than the words offered.

### Debug builds

- Debug builds use fixed batches and never call the server (`USE_CANNED_AI`). When all their situations are among the last 30 of the history, a random ending makes the batch new. After about 30 batches in 60 days, an old situation is used again while its words are still in the history, so the result is empty.

## Failures

- **Offline, or the request fails, with words stored**: the words stay and nothing is said.
- **Offline, with no words**: "You're offline", with "Try again".
- **The request fails, with no words**: "Couldn't find words", with "Try again". The text says to check the connection. When the credits ran out, it says so and shows the hour they come back, when the server sends it. Nothing retries by itself, but opening the screen again asks again. The stored batch is not touched.
- **Every word that came back was dropped**: "Nothing new to add", with "Try again". The credit is spent.
- **There is no deck**: a message asks for one, and nothing is saved.
- **Saving a word fails**: a message asks to try again, and the selection stays. The words saved before the error stay as cards, and the AI is asked for them at once.

## Limits

- While one word can still be added, the user cannot ask for another situation. Only the daily words notification replaces the batch.
- If the user leaves the screen while the words are being saved, the ones already saved wait for the next launch to be enriched.
- A situation can repeat: the AI is asked to avoid it, and the app does not check.
- The user cannot choose the situation, or change a word before adding it.
- The error screen says "Check your connection" for every failure except used up credits, even when the server is the one that failed.
- A past situation or word left out for its length is not in the list the AI is told to avoid, so it can come back. The app still drops a repeated word, but not a repeated situation.
- If the notification's work and the screen ask at the same moment, both requests are made.

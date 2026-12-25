# Current Settings

Last verified: 2026-12-24

## What it is for

The user chooses how many new cards come each day, sets the two notifications, links a Google account, and saves or restores a backup. It also opens the decks, and shows the AI balance and the app's build.

## Start here

- `SettingsViewModel.kt`: what each row does.
- `SettingsRoute.kt`: the file pickers and the permission prompt, which belong to Android.
- `ImportBackupDataSource.kt`: how a backup replaces the data.

## Rules

### Notifications

- Each change to a switch, a time or a day is saved, and the scheduled work is updated with it. The use cases do both, so do not write to the settings repositories directly (`NOTIFICATIONS_CURRENT.md`).
- Turning a switch on needs the notification permission. Without it nothing is saved, and Android's prompt opens. When it closes, the app reads the permission again and ignores the answer of the prompt. If it is granted, only the switch that asked is turned on.
- After the user has denied it more than once, Android stops showing the prompt. The switch then stays off and the row says that notifications are blocked.
- Before Android 13 there is no prompt, so the permission is read again at once.
- Turning a switch off never asks for anything.
- Losing the permission never changes a saved switch. A switch can be on while its row says that notifications are blocked. A tap on that row opens the system settings, and the permission is read again when the user comes back.
- The last selected day of the daily words cannot be removed. While daily words are off, their time and days cannot be changed.

### New cards per day

- The choice is 10, 20 or 30, and 10 at first. Today and Study read it each time they load, so it needs no restart (ADR 0013).

### Google account

- Linking keeps the same user and AI allowance. If the Google account already belongs to another user, the app signs in to that user, and the message names its email, when it has one. The cards stay on the phone in both cases (ADR 0006).
- Once an account is linked, its row does nothing.
- The app waits for the stored session to load before it reads the account. Without that wait, a linked account can look not linked after a cold start.

### AI balance

- The number and the reset time come from the last server reply that had them. They are stored before the app checks if the reply is an error, so a reply with no credits left shows zero.
- The balance is valid until that reset time. The app never works it out from the phone's calendar day. With no valid balance, the row says that it appears after the next card.
- Suggest reads the same balance.

### Backup

- Restoring replaces the decks, cards, examples, tags and reviews. The user must confirm first.
- Nothing is erased until the file has been read and its version accepted. Erasing and writing are one transaction, so a restore that fails leaves the data as it was.
- Versions 1 and 2 are accepted. Version 1 has no FSRS values, so they are worked out with the formula of the migration `1.sqm`. The two must stay equal.

## Failures

| What happened | What the user sees |
|---|---|
| The backup has another version | The message asks to update the app |
| The restore fails for any other reason | "Couldn't restore the backup." |
| The export fails | "Couldn't export the backup". An incomplete file can remain |
| The user closes Google's sheet | Nothing |
| There is no Google account on the phone | "No Google account on this device" |
| Linking fails for any other reason, such as no network | "Couldn't link your Google account" |

The text of the original error is never shown.

## Limits

- **A backup made after deleting a card can be impossible to restore.** The file leaves out deleted cards, including those of a deleted deck, but keeps their examples and reviews, and the database refuses them. The restore fails, and the phone keeps the data it had. On a new phone, that backup is of no use. A deleted card with no examples and no reviews does no harm.
- A backup does not hold the settings, the chosen deck, the AI balance or the suggested words. A `FAILED` card loses its cause.
- The export row says that it creates a ".hello" file. It creates a `.json` file.
- An account cannot be unlinked or changed from the app.
- Until the account has been read, the row says "Not linked".
- If the reset time passes while the screen is open, the old balance stays until a new one arrives or the user leaves Settings and opens it again.
- The minutes of a time go in steps of 5.

## Not in the code

`google-services.json` must declare a web OAuth client (`client_type` 3). The build makes `default_web_client_id` from it, and linking needs that id. The copy for CI is `.github/google-services.dummy.json`.

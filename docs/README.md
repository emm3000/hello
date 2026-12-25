# Docs

Each doc answers one question.

| Question | Where |
|---|---|
| How does it work today? | `*_CURRENT.md` here, plus `ARCHITECTURE.md` and `LOCAL_FIRST.md` at the root |
| Why was it decided? | `adr/`, and `DESIGN_BRIEF.md` for design |
| What is left to do? | Tickets in `.scratch/`, never a doc |

When a doc and the code disagree, the code wins and the doc is fixed in the same change. A plan is deleted once it ships: its behavior moves to a `*_CURRENT.md`, its lasting decisions to an ADR, and git keeps the rest.

## What a `*_CURRENT.md` says

It says what the code cannot. Opening one file already shows its fields, intents, composables, texts, sizes and steps, so the doc leaves them out. Its sections, in this order:

1. **What it is for**: two or three lines.
2. **Start here**: the files to open first, three at most.
3. **Rules**: the ones that span several files, or that a change could break by accident.
4. **Failures**: what can go wrong, what the app does, and what the user sees.
5. **Limits**: what it does not do today.
6. **Not in the code**, only when needed: what a person must follow or declare, such as the steps to deploy the backend or the events in the Play Data safety form.

A decision that turned down another option goes to `adr/`, in 40 lines at most: what was wanted, what was chosen, what was turned down and why. An ADR is not edited when the code changes; a new one replaces it, and the old one gets a single line that names the new one and what it replaces.

## How it works today

| Doc | Covers |
|---|---|
| `TODAY_CURRENT.md` | The home screen |
| `CAPTURE_CURRENT.md` | Adding a word |
| `STUDY_CURRENT.md` | The study session |
| `LIBRARY_CURRENT.md` | All cards, and search |
| `CARD_DETAIL_CURRENT.md` | Viewing and deleting a card |
| `EDIT_FLASHCARD_CURRENT.md` | Editing a card |
| `DECK_CURRENT.md` | Decks, and creating or editing one |
| `STORE_CURRENT.md` | Curated decks |
| `SUGGEST_CURRENT.md` | New words for a situation |
| `ONBOARDING_CURRENT.md` | First run |
| `SETTINGS_CURRENT.md` | Settings, backup, reminders and account |
| `NOTIFICATIONS_CURRENT.md` | The two notifications and how they are scheduled |
| `AI_BACKEND_CURRENT.md` | The Supabase functions behind the AI, and the daily allowance |
| `ANALYTICS_CURRENT.md` | Product events |

## Public pages

GitHub Pages publishes only these three, as listed in `_config.yml`. The Play Store links to them, so their names must not change.

- `index.md`: the app's website
- `privacy-policy.md`
- `delete-account.md`

## Other

- `PLAY_STORE_LISTING.md`: the store listing text
- `agents/`: how the Claude sessions work in this repo

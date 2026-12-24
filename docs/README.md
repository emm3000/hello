# Docs

Each doc answers one question.

| Question | Where |
|---|---|
| How does it work today? | `*_CURRENT.md` here, plus `ARCHITECTURE.md` and `LOCAL_FIRST.md` at the root |
| Why was it decided? | `adr/`, one page at most each, and `DESIGN_BRIEF.md` for design |
| What is left to do? | Tickets in `.scratch/`, never a doc |

When a doc and the code disagree, the code wins and the doc is fixed in the same change. A plan is deleted once it ships: its behavior moves to a `*_CURRENT.md`, its lasting decisions to an ADR, and git keeps the rest.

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

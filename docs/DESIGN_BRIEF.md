# Design Brief

| Field | Value |
|---|---|
| Status | Active |
| Role | Why the app looks and teaches the way it does |
| Source of Truth | Yes for design reasons. `core/theme` wins on exact values, and `*_CURRENT.md` and the code win on behavior |
| Read this when | You design or change a screen, or want to know why a visual decision was made |
| Last verified | 2026-12-24 |

## Product goal

Hello is a personal app for learning English. The user saves words they meet, and the app makes them stick. Every design decision answers one question: does it help the user learn English, or does it only look good?

Design canvas: https://claude.ai/code/artifact/3f674270-631e-41f3-89ea-47233820cfe1. Where the canvas and the shipped app differ, the app wins.

## Look

- **Light page, ink controls, no accent color.** The primary action is an ink fill. One fewer color to get wrong on every screen.
- **Light theme only.** A dark theme is a second palette to maintain, and nobody has asked for it.
- **Off-white and off-black**, never the pure values. Pure black on pure white makes text seem to vibrate, more so for readers with astigmatism.
- **Cards are flat color blocks.** Their hue is identity, not pedagogy: do not justify a color by claiming that it improves focus or memory.
- **Hierarchy comes from family, size, weight and spacing**, not from color. Bricolage Grotesque gives words and answers character; Schibsted Grotesk carries the rest.
- **No mascot and no illustrations.** The app reads as adult, quiet and focused. The launcher icon still shows the old mascot.

## Color rules

### Rule 1: grade buttons carry no semantic color

Neither grade button is red or green. Fill and position tell them apart. The reason is in `docs/adr/0003-grading-is-neutral-and-tapped.md`, and it is the most important rule here.

### Rule 2: ink is the only primary-action marker

It never appears on the back of a study card except on the grade buttons: while the user judges their own memory, nothing else should stand out. The study progress bar is a faint line for the same reason.

### Rule 3: semantic colors are for the system

Success, warning and destructive colors mark load errors, destructive actions and warnings. They never score the user's recall.

## Today

**The hero is the action.** One dominant element says what is due and enters the session in one tap. Two ideas were rejected:

- **A large number as the hero.** It competes with the button, and a broken streak punishes the user at the moment they come back.
- **A preview of the due words.** Seeing the word before trying to recall it spoils the review.

**With nothing due, the app offers new words.** An empty Today is the day the app gets uninstalled. The AI proposes a situation and some words for it, and the user picks:

- Picking matters. A word you chose has a memory hook; a word handed to you does not.
- The situation comes from the user's recent words, so it sits one step above their level. A generic catalog cannot do that.

## Library

Library is the one screen where a dense list is right. It is for browsing and searching, not for focus.

## The study card

**Do not copy Anki's layout.** Anki shows every field at once because it does not know what is on the card. Hello does.

The back has two beats:

1. **The answer**, large and alone. The user judges their recall against it in under a second.
2. **The example sentence**, with the word underlined, and its translation. Seeing the word in use is what builds English.

Part of speech, pronunciation and the English meaning share one small line that is **always visible**. A tap while grading is friction, and what is folded away is never opened.

A finished session is a screen, not a dialog: it is the end of the flow, not an interruption.

## Review direction

| Card | Asks | Trains |
|---|---|---|
| Young | English to Spanish | Recognition |
| Mature | Spanish to English | Production |

Practising production also builds recognition, but not the other way round. Production from day one makes people fail too often and quit. The card decides, not a setting. Related decisions:

- `docs/adr/0002-graduation-to-production-is-one-way.md`
- `docs/adr/0004-recall-is-silent-and-one-review-per-card.md`

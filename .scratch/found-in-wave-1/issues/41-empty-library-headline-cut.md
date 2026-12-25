# 41: Library: the empty headline stops halfway

Status: ready-for-agent
Device: emulator
Blocked by: 29
**Branch:** fix/41-empty-library-headline-cut

An empty Library reads "You have no", in Spanish "Todavía no tienes", and stops. `HEmptyState` underlines `accentWord` inside the headline and never adds it, and `library_empty_headline` lacks the word. Since 2026-08-27 (`8a17035b`), so it is in the released versions. Found by ticket 29. Row 2.

## Acceptance
- [ ] The headline reads "You have no cards yet." and "Todavía no tienes tarjetas.", with "cards yet." and "tarjetas." underlined.
- [ ] A test fails when the accent word of the empty Library is missing from its headline, in either language. The comments quote its red run on the old strings.
- [ ] The comments list every other `accentWord` caller and its strings, or say there is none.
- [ ] `SharedControlsTest#warning_components_expose_warning_semantics` reads the label from resources instead of expecting "Advertencia", and the class passes on `hello-*` with `am instrument`, never with `connectedDebugAndroidTest`, which uninstalls the app.
- [ ] Emulator: the empty Library in English and in Spanish (`cmd locale set-app-locales`), at font scale 1.0 and 1.3, in `.evidence/41-<state>-<shortsha>.png`. An empty Library is reached without wiping the app; the language and the font scale are restored.
- [ ] `docs/LIBRARY_CURRENT.md` or the doc that describes the empty state matches; `scripts/check` green

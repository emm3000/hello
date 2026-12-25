# 41: Library: the empty headline stops halfway

Status: done
Device: emulator
Blocked by: 29
**Branch:** fix/41-empty-library-headline-cut

An empty Library reads "You have no", in Spanish "Todavía no tienes", and stops. `HEmptyState` underlines `accentWord` inside the headline and never adds it, and `library_empty_headline` lacks the word. Since 2026-08-27 (`8a17035b`), so it is in the released versions. Found by ticket 29. Row 2.

## Acceptance
- [x] The headline reads "You have no cards yet." and "Todavía no tienes tarjetas.", with "cards yet." and "tarjetas." underlined.
- [x] A test fails when the accent word of the empty Library is missing from its headline, in either language. The comments quote its red run on the old strings.
- [x] The comments list every other `accentWord` caller and its strings, or say there is none.
- [x] `SharedControlsTest#warning_components_expose_warning_semantics` reads the label from resources instead of expecting "Advertencia", and the class passes on `hello-*` with `am instrument`, never with `connectedDebugAndroidTest`, which uninstalls the app.
- [x] Emulator: the empty Library in English and in Spanish (`cmd locale set-app-locales`), at font scale 1.0 and 1.3, in `.evidence/41-<state>-<shortsha>.png`. An empty Library is reached without wiping the app; the language and the font scale are restored.
- [x] `docs/LIBRARY_CURRENT.md` or the doc that describes the empty state matches; `scripts/check` green

## Comments

`HEmptyState` did not change. `library_empty_headline` now holds the whole sentence in both languages.

**Red run, on the old strings** (`EmptyLibraryHeadlineTest`)
- `the English headline contains the word it underlines`: `expected to contain: cards yet.` / `but was : You have no`
- `the Spanish headline contains the word it underlines`: `expected to contain: tarjetas.` / `but was : Todavía no tienes`

**How the test reads the strings.** No JVM test here could read string resources, and Robolectric would be a new dependency, so it parses the two `strings.xml` files. Gradle did not know about those files: with the test green, putting the old English string back left `testDebugUnitTest` `UP-TO-DATE`, a false pass. `app/build.gradle.kts` now declares them as an input of the unit tests, and the same edit fails the test.

**Other `accentWord` callers:** none in the app. `EmptyLibrary` in `LibraryScreen.kt` is the only screen that passes it. The one other use is `HEmptyStateAccentWordPreview`, with fixed text whose headline contains the word.

**`SharedControlsTest`:** the label is "Warning" in English and "Aviso" in Spanish, so the old "Advertencia" matched neither. With the label read from resources, `am instrument` on `emulator-5624` answers `OK (3 tests)` with the app in English and again in Spanish.

**Emulator, `hello-3`, app code at `6ab96f34`.** In the four captures the headline is complete and only the accent word is underlined. In Spanish it wraps before "tarjetas." at both scales. The headline is the same size at 1.0 and 1.3; the body and the button grow.

The empty Library came from a copy of the database with its 8 cards marked as deleted. The original was put back with a matching SHA-256 (`45ce7b06...`), the font scale is 1.0 again and the app has no language of its own, as before.

- `/Users/emm/AndroidStudioProjects/Hello-headline/.evidence/41-empty-library-en-font1.0-6ab96f34.png`
- `/Users/emm/AndroidStudioProjects/Hello-headline/.evidence/41-empty-library-en-font1.3-6ab96f34.png`
- `/Users/emm/AndroidStudioProjects/Hello-headline/.evidence/41-empty-library-es-font1.0-6ab96f34.png`
- `/Users/emm/AndroidStudioProjects/Hello-headline/.evidence/41-empty-library-es-font1.3-6ab96f34.png`

**Reading order**
1. `app/src/main/res/values/strings.xml` and `app/src/main/res/values-es/strings.xml`: the fix, one line each.
2. `app/src/test/java/com/emm/hello/newfeatures/library/EmptyLibraryHeadlineTest.kt`: checks that each headline contains its accent word.
3. `app/build.gradle.kts`: makes Gradle rerun the unit tests when a string changes.
4. `app/src/androidTest/java/com/emm/hello/core/ui/SharedControlsTest.kt`: the warning label read from resources.
5. `docs/LIBRARY_CURRENT.md`: the empty state's headline.

# BoFiLo interface plan

Use Jetpack Compose and [Material 3](https://developer.android.com/develop/ui/compose/designsystems/material3). The existing platform, migration and storage contracts take precedence. UI behavior below is proposed. Do not copy the old layouts. All visible strings and accessible names belong in localized resources. Support English and German first.

## Material You

Follow the system theme by default. Appearance offers System, Light and Dark as a single-select group. On Android 12 (API 31) and later enable Dynamic colors by default. Use dynamicLightColorScheme or dynamicDarkColorScheme according to effective brightness. On earlier releases hide or disable that switch. Provide paired static Material 3 schemes generated from the launcher green (#3CC700) for fallback and opt-out. Use semantic surface, primary, error and matching on-color roles. Never use raw logo green as body text. Persist choices and recompose immediately without losing navigation, draft input or progress.

Keep the [original launcher assets](https://github.com/Octav14n/BoFiLo/tree/e45f77c09ccc24982d536dde84cf6f260e42a3f8/app/src/main/res) unchanged, including adaptive background, foreground and round variants. No new monochrome layer or recoloring of the original artwork. Material You applies to the app UI.

## Primary journey

Single root destination with filter chips. Queue and history are views of one list. Avoid an additional navigation bar. Use edge-to-edge surfaces with system bar, gesture and keyboard insets. Compact phone example with synthetic data:

```text
 BoFiLo                           Search   Settings
 [All ✓]   [Queue]   [History]
 Needs attention
 Story A                         Continue
 example.org · Browser interaction required
 In progress
 Story B                         More
 example.net · Downloading chapter 3 of 9
 ━━━━━━━━━──────────────────────────
 History
 Story C                         More
 example.org · Saved · 9 chapters

                           + Add story
```

* On clean launch show No downloads yet, a short explanation of Android sharing and Choose folder. Keep Add story available for explicit file updates. Do not open the system picker or request broad permissions unprompted.
* Add story opens a modal bottom sheet with a Story URL field, explicit paste, Download and a separate Update EPUB document action. Do not read the clipboard automatically. Keep invalid text visible with an inline correction. Back closes the sheet. Ordinary valid shares enqueue directly with brief acknowledgement.
* Search filters titles and URLs. Filter chips expose selection. Preserve scroll position, filters and query across recreation. Keep attention items visible in All and Queue. Stable IDs preserve focus during updates. Use indeterminate progress for unknown totals, chapter counts when known and a distinct Saving phase until verified.
* Tap a row for details. Show source URL, actual document location, last result and applicable actions. Offer Open in reader for accessible books, Reconnect for missing access, Resume or Retry for recoverable work and Cancel for active jobs. Put Force update, Remove new markers and Forget in overflow. Confirm bulk clearing and external edits. Forget leaves EPUBs intact. Show a recovery action for missing reader, unavailable folder or concurrent modification.
* During upgrade show import status, retained history, conflicts and reviewable pending jobs. Never show an empty-library prompt while inspection is pending. Preserve external shares until activation.
* A challenge opens the existing session from Continue or a notification. Show origin, cancellation and retry. A stale session offers restart. Respect [session ownership](platform-adapters.md). Keep HTML, credentials and private configuration out of diagnostics.

## Settings and secondary screens

Use a scannable list with current values, grouped by task. Keep Library folder, Appearance, Site rules and FanFicFare version visible on the default phone. Show current folder and access status, refresh and reconnect. Explain when an external book will be changed. Site rules supports Add rule, edit, disable, reset and validation. Each rule offers exactly Standard or Browser. Show the effective route. Appearance uses a labeled switch row with merged semantics. Settings also links to private configuration import, adult confirmation, optional diagnostics and about. Mask sensitive content. Advanced INI editing and author-page selection are follow-ups.

## Adaptation and accessibility

Use [window size classes](https://developer.android.com/develop/ui/compose/layout/adaptive/use-window-size-classes) at runtime. Compact and medium widths show list and details sequentially. Expanded windows use list and detail panes, with a placeholder until selection. Preserve selection when resizing. In compact height use a scrollable full-screen editor instead of a clipped sheet. Back first dismisses overlays, then details, then returns to the previous destination.

Follow [Compose accessibility guidance](https://developer.android.com/develop/ui/compose/accessibility/api-defaults). Use at least 48 dp targets for interactive elements, meaningful labels, selected and checked semantics, headings and progress ranges. Use text plus icons for state. Announce phase changes without reading every chapter tick. Allow wrapping at 200% font size. Test TalkBack traversal, keyboard focus, RTL, contrast and system Back. Use standard Material typography, 16 dp compact horizontal margins and 8 dp spacing increments as starting values.

## RED tests and next gates

UiJourneyTest exercises the launcher through Android UI Automator on a clean English or German phone. Run each flavor on an isolated emulator. The source of truth for labels is the user-facing wording above. Do not add hidden controls just to satisfy selectors.

```sh
./gradlew --continue connectedGeckoDebugAndroidTest connectedWebviewDebugAndroidTest
```

The first eight tests cover empty state, primary target size, add sheet and Back, filter selection, appearance choices, dynamic color switch defaults, routing and settings. The missing launcher blocks each journey initially. After adding it, verify each failure reaches the intended control before implementing that behavior.

Before implementing each subsequent feature, add the following checks with deterministic fixtures. These are pending, not executed coverage.

| Gate | Fixture and required checks |
| --- | --- |
| UI-theme | API 26, 31 and target. Compare effective color roles against system-derived and static schemes in both brightness modes. Change wallpaper, opt out, recreate and verify persistence. Switch state alone cannot prove rendered colors. |
| UI-layout | Compact portrait, landscape with IME, split screen and expanded. Capture fixed-palette screenshots, resize with selection and check 200% text for clipping. |
| UI-queue | Fake progress and a blocked site alongside active work. Verify cancellation, error recovery, accessible progress and absence of premature Saved. |
| UI-books | Exercise existing desktop book, explicit external file, missing grant, no reader and forget. Verify actual file results separately. |
| UI-upgrade | Run [upgrade journeys](upgrade-test.md) with queued share and interrupted import. Assert no transient empty prompt or duplicate rows. |
| UI-browser | Run G1 with and without notification permission. Verify origin, focus, rotation, stale handle and return to the correct job. |

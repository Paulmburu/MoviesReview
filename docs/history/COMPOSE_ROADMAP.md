# Movies Review roadmap

Mark an item complete only after its acceptance check passes. Record device-only results in [the verification log](ANDROID_REVAMP_FOLLOWUPS.md). Later code can be implemented while an earlier gate remains open; the Room migration must not be released until the signed upgrade check passes.

## Next tasks

Work through these on an isolated emulator so test data can be cleared without affecting a personal watchlist. Record the device, API level, steps, and outcome in the verification log before checking a task.

### Ready to run

- [x] **T1 — Empty-cache offline launch:** Clear the test app's data, block its network, launch Browse, and confirm a visible error with a working Retry action. Reconnect and confirm both lists load.
- [x] **T2 — Upcoming offline retry:** Populate Upcoming, block the app's network, refresh until a failure is shown while cached movies remain visible, reconnect, then tap Retry. Confirm the error clears and new results appear. If the request stays busy too long, fix the timeout behavior and repeat the check.
- [x] **T3 — Worker cache update:** Run the opt-in one-time `RefreshDataWorker` device test against live TMDB. Seed distinguishable Popular and Upcoming rows; pass only when the work succeeds and both tables replace them, then restore the prior rows. Keep the periodic scheduling test separate.
- [x] **T4 — Discovery and watchlist persistence:** Exercise title search and each filter online. Save a movie to each watchlist state, restart offline, and confirm both entries, moves, and removal work. Check the Room upgrade path with a saved entry.
- [x] **T5 — Wider-screen pass:** On a foldable or resizable emulator, inspect Browse, Detail, Search, and Watchlist in light and dark mode. Resize with Detail open; confirm navigation, content, and touch targets remain usable. Record the device configuration.

### Requires historical build access

- [ ] **T6 — Signed upgrade:** Obtain either the historical signing key or historical source that can be rebuilt with the current test key. On an isolated emulator, install the old app, cache both categories, upgrade without clearing data, then verify both caches offline. Record the APK versions and certificate fingerprints. Never add a private key to the repository.
- [ ] **T7 — Historical baseline:** If the old app can run, capture its missing error state and run its tests with a compatible toolchain. Record any unavailable check and why in the verification log.

## 1. Verify the current release

- [x] Resolve the existing local UI and test changes and run the unit and device suites.
- [ ] Install the historical APK, populate both cached lists, upgrade in place with a compatible signing key, and confirm both lists remain available offline.
- [x] Check category and scroll restoration across rotation and detail/back navigation.
- [x] Check offline launch, failed refresh with cache, successful retry after reconnecting, and a completed background worker refresh.
- [ ] Record device, API level, steps, and result for each check. Leave unavailable checks open with a reason.

**Gate:** The checks in [ANDROID_REVAMP_FOLLOWUPS.md](ANDROID_REVAMP_FOLLOWUPS.md) are complete or an explicit blocker is recorded. Cache preservation must pass before a Room migration ships.

## 2. Compose architecture and visual foundation

- [x] Replace the Fragment navigation host with a Compose host while preserving back, category, and scroll behavior.
- [x] Migrate injection and worker creation from Dagger Android to Hilt; keep Room, Retrofit, and WorkManager.
- [x] Add stable TMDB IDs through network, domain, and Room models with a non-destructive migration for existing cache rows.
- [x] Move screen state into ViewModels and collect it with lifecycle awareness. Add representative Compose previews.
- [x] Polish browse and detail using poster-led layouts, restrained color and type, consistent spacing, and complete loading, empty, and error states.
- [x] Use labeled icon buttons for Refresh and Back; apply the same treatment to Retry, Search, and watchlist actions where those screens appear.
- [x] Check light and dark mode, large text, narrow width, touch targets, and screen-reader labels.

**Gate:** Existing browse, detail, offline, and background refresh journeys pass after migration; existing caches survive an app upgrade.

## 3. Discovery and watchlist

- [x] Search the TMDB catalog by title with loading, empty, error, and retry states.
- [x] Add genre, release year, and rating filters with visible active choices and one clear action.
- [x] Keep cached browse lists usable without connectivity.
- [x] Store Want to watch and Watched entries locally, including enough movie details to display them offline.
- [x] Support saving, moving between states, and removing entries.
- [x] Test search/filter behavior and watchlist persistence across restart, offline use, and database upgrade.

**Gate:** Discovery works online and saved movies work offline after restart.

## 4. Wider screens and documentation

- [x] Show browse and detail side by side on tablets and unfolded screens, while keeping phone navigation intuitive.
- [x] Check narrow phone, large text, landscape, tablet, and a resizable wide emulator layout in light and dark mode.
- [x] Update README screenshots after the final UI is captured and keep setup, architecture, and test instructions current.

**Gate:** All supported layouts remain readable and navigable, and the README matches the shipped app.

## Progress

- 2026-12-07: Roadmap created. An old APK exists at `app/debug/app-debug.apk` (version 1, Android 4.4 minimum), but its signing certificate and upgrade compatibility still need device verification. Existing local UI and instrumentation changes were left intact.
- 2026-12-07: The old APK uses a different signing certificate from the current debug build, so a real in-place upgrade remains open. A v2-to-v3 Room migration test preserved both cached tables and a saved movie after reopen on the API 37 Small_Phone emulator.
- 2026-12-07: App and Android-test APKs built, unit tests passed, lint passed, and 11 emulator tests passed. Live TMDB title search returned results. Phone dark-mode and simulated 1600×1000 tablet layouts were inspected; broad layout and worker execution checks remain open.
- 2026-12-07: At 540×960, 320 dpi on the API 37 emulator, populated browse, detail, and watchlist remained readable at 1.5× text in light and dark mode after the large-text card fix. Updated README images show the final normal-text dark UI.
- 2026-12-07: Popular and Upcoming kept their selected category and scrolled item after portrait → landscape → portrait. The first rotation run exposed a grid reset; separate saved grid states by orientation fixed it. Opening Dune: Part Three from scrolled Upcoming and returning kept that position; a focused Compose test and the full 11-test device suite passed.
- 2026-12-07: An app-only emulator network block confirmed cached Popular movies remained visible through offline launch and a failed refresh. The reconnect attempt exposed a stale error banner after successful retry; the ViewModel now clears old error and refreshing state, with a focused unit test added. The final build and retry pass remain unverified because automatic approval review reached its usage limit.
- 2026-12-07: The final app and Android-test APKs built; unit tests, lint, and all 11 API 37 emulator tests passed. With app networking blocked, cached Popular movies stayed visible after relaunch and Refresh showed an error. After connectivity returned, Retry completed and cleared the banner. Upcoming refresh also completed after connectivity returned, but did not produce a failure before reconnection. WorkManager recorded one completed period and both cache tables held 20 rows; forced runs were deferred as early, so a worker-specific cache update remains unverified.
- 2026-12-07: T1 passed on the API 37 MoviesReview_Verification_37 emulator: after clearing app data and blocking its network, first launch showed an error and Retry; reconnecting and tapping Retry loaded Popular. This emulator later disconnected, so the remaining checks used Small_Phone. T2 passed on API 37 Small_Phone: a 30-second call timeout replaced the five-minute waits; offline Upcoming refresh showed an error over cached posters, and Retry cleared it after reconnection. T4 passed on Small_Phone: live title, genre, year, and rating filters were exercised; a year-result mismatch was fixed in the repository and covered by a unit test. Want and Watched entries survived an offline restart, and moving and removing entries worked offline; the Room upgrade test preserved a saved entry. Wide Browse/Detail kept the selected movie across phone-to-wide-to-phone resize after lifting selection state above the width branch. Search and Watchlist were inspected at wide width in light mode; the full T5 theme/layout matrix remains open. Final build, unit tests, lint, and all 11 device tests passed.
- 2026-12-07: T5 passed on the API 37 Small_Phone emulator resized from its 720×1280 physical display to 2000×1200 at 320 dpi: Browse/Detail, Search, and Watchlist were inspected in light and dark mode. A selected movie stayed open through phone → wide → phone resize, and Back returned to Browse. The display override was reset afterward. This is a resizable layout check, not a hinge-specific foldable test. The available JDKs are 17 and 26; the pre-revamp Gradle 5.4.1 baseline still lacks a compatible local JDK.
- 2026-12-07: T3 passed on API 37 Small_Phone using the opt-in `LiveRefreshWorkerTest`: one-time WorkManager execution succeeded, both cache tables replaced distinct sentinel rows with live TMDB results, and the original rows were restored. This proves worker execution and writes, while the routine test suite remains network independent. It does not prove a specific periodic scheduling time; the separate scheduling test covers registration.

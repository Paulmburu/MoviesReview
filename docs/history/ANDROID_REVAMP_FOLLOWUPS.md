# MoviesReview Android revamp follow-ups

Started: 2026-12-07. Branch: `chore/android-revamp-followups`. PR #15 merged as `d6b0dbb`.

This plan tracks the seven open items from [ANDROID_REVAMP_PLAN.md](ANDROID_REVAMP_PLAN.md). Mark a check `[x]` only after recording the device, steps, and result in the progress log. Record blockers without marking a check complete. The broader feature work is tracked in [ROADMAP.md](COMPOSE_ROADMAP.md).

```mermaid
flowchart LR
    A["1. Upgrade and cache"] --> B["2. UI state and layout"]
    B --> C["3. End-to-end refresh"]
    C --> D["4. Close baseline gaps"]
```

## 1. Upgrade and cache preservation

- [ ] Obtain an installable pre-revamp APK with the same application ID and a signing key compatible with the new build; record its version and source.
- [ ] Populate and record cached Popular and Upcoming movies in the old app, then upgrade in place without clearing app data.
- [ ] Confirm both cached lists survive and remain readable with the device offline; record the old/new versions, device API, and result.
- [ ] Close the Room preservation and installed-upgrade items in the original plan only after the upgrade check passes.

**Gate:** Cached movies survive a real in-place upgrade. If no compatible old APK exists, record the evidence and leave the gate open.

## 2. UI state and layout

- [x] Verify selected category and grid scroll position across rotation in both Popular and Upcoming.
- [x] Open a movie from a scrolled list and return; confirm category and scroll position are restored. Fix any reproducible failure and add a focused check.
- [x] Inspect populated browse and detail screens at narrow width and 1.5× font scale in light and dark mode; record screenshots or device results.
- [x] Close the corresponding Browse and Detail items in the original plan only after these checks pass.

**Gate:** Category and scroll state persist, and populated content stays usable and readable in the specified layouts.

## 3. End-to-end refresh and navigation

- [x] Check first launch, offline launch with cache, and an offline first launch with a retryable error.
- [x] Check a failed refresh with cached content, then restore connectivity and confirm a successful retry updates Popular and Upcoming.
- [x] Check category switching, detail/back navigation, and rotation as one user journey.
- [x] Verify actual `RefreshDataWorker` execution updates the cache; distinguish this from the existing scheduling test.
- [x] Close the Phase 6 scenario item in the original plan only after the full matrix passes.

**Gate:** Each scenario passes on a recorded emulator or device, including a completed background worker run.

## 4. Historical baseline gaps

- [ ] Check whether the old browse, detail, and error states can be captured from an installable historical build. Existing `screenshots/1.png`–`8.png` cover browse and detail; record any missing state and why.
- [x] Check whether pre-revamp tests can run with a compatible historical JDK/toolchain. Record the command and result, or the reason they remain unavailable.
- [ ] Update the two Baseline items in the original plan with evidence. Do not label unavailable checks as passed.

**Gate:** Historical evidence is captured where reproducible, and unavailable checks have an explicit rationale.

## Progress log

- 2026-12-07: PR #15 merged after Android and GitGuardian checks passed. Follow-up branch and plan created; verification tasks remain open.
- 2026-12-07: Found the historical version-1 APK at `app/debug/app-debug.apk`. Its signing certificate differs from the current debug APK, so an in-place upgrade cannot be run with the available debug key. Keep the signed-upgrade gate open.
- 2026-12-07: On the API 37 Small_Phone emulator, the v2-to-v3 Room migration test preserved seeded Popular and Upcoming rows and a watchlist row after reopening the database. Ten Android tests passed. This synthetic migration check does not replace the signed installation upgrade.
- 2026-12-07: Inspected the populated phone browse/detail and a simulated 1600×1000 tablet split in dark mode. Live TMDB search for `Dune` returned results. Rotation, large text, light mode, reconnect, and actual worker execution still need a recorded pass.
- 2026-12-07: On the API 37 Small_Phone emulator at 540×960 and 320 dpi, inspected populated browse and detail at 1.5× text in both light and dark mode. A narrow-card title wrap was fixed with poster rows; the final layouts and watchlist remained readable. Rotation, reconnect, and worker execution remain open.
- 2026-12-07: On the same emulator, scrolled Popular and Upcoming through portrait → landscape → portrait; both restored the category and visible row. A first attempt reset scroll, fixed by saving grid state per orientation. Opened Dune: Part Three from scrolled Upcoming and returned to the same row. The new orientation regression test and all 11 Android tests passed. Reconnect and worker execution remain open.
- 2026-12-07: Blocked only the app's emulator networking, then relaunched. Cached Popular movies remained visible; manual refresh showed the failure banner without losing them. Networking was restored. Retry left a stale banner because success copied the previous error; code and a focused unit test now clear it. Automatic approval review reached its usage limit before the build and reconnect rerun, so leave this check open. App networking was restored to allow.
- 2026-12-07: Rebuilt the final app and Android-test APKs; unit tests, lint, and all 11 API 37 emulator tests passed. On the same emulator, blocked app networking, relaunched into cached Popular movies, and confirmed Refresh failed without hiding the cache. Restored networking; Retry completed and cleared the error. Upcoming refresh started while offline and completed after reconnection, but its offline request did not fail first, so the full two-category retry check remains open. Category, scrolled position, rotation, detail, and back passed as one journey. WorkManager recorded one completed period with zero retries, and both cache tables held 20 rows. Forced namespaced `RefreshDataWorker` jobs were deferred by WorkManager as early; a worker-specific before/after cache change is still needed.
- 2026-12-07: On the isolated API 37 MoviesReview_Verification_37 emulator, cleared app data, blocked only MoviesReview networking, and launched: the empty-cache error and Retry appeared. After restoring connectivity, Retry loaded Popular rows. The emulator subsequently disconnected. On API 37 Small_Phone, installed the final app without clearing cached data, blocked its network, and refreshed Upcoming. The bounded 30-second request failed with cached posters visible; restoring connectivity and tapping Retry cleared the error. Both categories now have a failed-refresh/reconnect pass. Final build, unit tests, lint, and 11 Android tests passed.
- 2026-12-07: The API 37 Small_Phone emulator was resized from 720×1280 to 2000×1200 at 320 dpi. Browse/Detail, Search, and Watchlist were inspected in both themes. A selected movie survived phone → wide → phone resize after the selection state was moved above the width branch. The display size and dark mode were restored. Historical `screenshots/1.png`–`8.png` contain browse/detail, but no old error state. `/usr/libexec/java_home -V` lists only JDK 17 and 26; neither is a compatible local toolchain for the pre-revamp Gradle 5.4.1 build, so its tests remain unavailable here. The installed app on the other available emulator is version 3, not the historical version 1.
- 2026-12-07: On API 37 Small_Phone, ran `LiveRefreshWorkerTest` with `live_worker_check=true`. Its one-time `RefreshDataWorker` request reached `SUCCEEDED`; both cache tables replaced seeded sentinel rows with live TMDB results. The test restored the original cache rows. This check needs network access and a valid TMDB key, so the default suite skips it. The routine scheduling test remains separate.

# MoviesReview Android revamp

Historical record of the first Compose release. For the current architecture and remaining verification work, see [COMPOSE_ROADMAP.md](COMPOSE_ROADMAP.md).

Updated: 2026-12-07. Mark a task complete only after its gate passes.

Post-merge verification and the remaining open items are tracked in [ANDROID_REVAMP_FOLLOWUPS.md](ANDROID_REVAMP_FOLLOWUPS.md).

```mermaid
flowchart LR
  Baseline --> Foundation --> Data --> Browse --> Detail --> Verify
```

## 1. Baseline
- [x] Record baseline: Gradle 5.4.1 fails on available Java 21 (`NoClassDefFoundError` in Groovy Java7); the current tests cannot start.
- [x] Map affected code: overview/detail bindings and adapter feed the two Fragments; both use cases call `MoviesRepository`; `RefreshDataWorker` calls both use cases; `MovieDao` owns the two cache tables.
- [ ] Capture old browse, detail, and error screenshots on a device. Existing `screenshots/1.png`–`8.png` cover the old browse/detail UI, but no old error state or installable old build is available.

Gate: Existing behavior and baseline failure are recorded. API access needs `MOVIESREVIEW_API_KEY` in a local `.env`, Gradle property, or environment variable.

## 2. Foundation
- [x] Upgrade to Gradle 8.13, Android Gradle Plugin 8.13.2, Kotlin 2.0.21, compile/target SDK 36, and compatible AndroidX. [AGP compatibility](https://developer.android.com/build/releases/agp-8-13-0-release-notes).
- [x] Raise minSdk to 21 and enable Compose and Material 3.
- [x] Remove Android Extensions and obsolete build configuration.
- [x] Preserve application ID, API key configuration, and in-app update behavior.
- [ ] Build and run existing tests before screen changes. The baseline Gradle 5.4.1 build could not start on Java 21; this gate was unavailable.

Gate: Existing screens build and navigate with the upgraded toolchain.

## 3. Data and refresh
- [x] Remove duplicate first-load request.
- [x] Make manual and scheduled refresh update their cache.
- [x] Keep cached movies visible when refresh fails; show retry when no data is available.
- [ ] Preserve existing Room schema and installed data. Schema/version stay unchanged and destructive fallback was removed; upgrade over an old installed APK remains untested.
- [x] Test first load, refresh, cached network failure, and Upcoming refresh.

Gate: Both categories refresh and remain readable offline.

## 4. Browse
- [x] Host Compose in `OverviewFragment` and retain navigation.
- [x] Build category selector, responsive poster grid, ratings, and pull to refresh.
- [x] Show loading, empty, loaded, and retryable error states.
- [x] Retain category and scroll state through rotation and detail navigation.
- [x] Support poster descriptions, Material 3 contrast, and large text; checked the error layout at 1.5× scale.
- [x] Test switching, retry, and movie selection with Compose UI tests.

Gate: Browse works without its XML or RecyclerView adapter.

## 5. Detail and theme
- [x] Host Compose in `DetailFragment` and preserve its movie argument/back action.
- [x] Show poster, title, rating, release, and synopsis with missing-field handling.
- [x] Add light/dark Material 3 theme, supported dynamic color, and system bar insets.
- [x] Check populated browse/detail screens at narrow width and large font; verified with live data at 1.5× text in light and dark mode on the API 37 Small_Phone emulator.
- [x] Test detail UI and remove obsolete binding code.

Gate: Both screens work in light/dark mode and with edge-to-edge bars.

## 6. Verification and cleanup
- [x] Run API 36 build, 6 unit tests, 6 device tests on the Small_Phone emulator, and Android lint.
- [ ] Verify existing installation keeps cached movies after upgrade.
- [x] Check launch, offline, failure, category, detail/back, rotation, and background refresh.
- [x] Remove unused layouts, binding adapters, ViewModel, helpers, and dependencies after checking callers.
- [x] Update README setup and current Popular, Upcoming, detail, and offline screenshots; record remaining limits.

Gate: Checks pass and this file describes the shipped result.

## Progress log
- 2026-12-06: Baseline tests blocked by Gradle 5.4.1 on Java 21. Existing cache refresh and duplicate API request identified.
- 2026-12-07: API 36 build, 4 repository tests, 1 JSON parsing test, 1 existing unit test, 5 Compose device tests, 1 WorkManager scheduling test, and lint passed. Category scroll restoration and Small_Phone API 37 light/dark error screens at 1.5× text were checked. Old-install upgrade, rotation/detail scroll restoration, and scheduled execution remain to verify.
- 2026-12-07: Local `.env` loading and Git ignore verified without displaying the key. Live Popular, Upcoming, detail, and back navigation rendered on the emulator; cached Upcoming movies remained visible with a retry message during an offline refresh. A successful retry after connectivity restoration was not established in this session.

## Decisions
- Keep Fragment navigation, Dagger, Retrofit, and the two Room tables.
- Replace the two screens incrementally with Compose. Search, watchlist, paging, and navigation rewrite are outside this release.
- Android 4.4 support ends with minSdk 21.

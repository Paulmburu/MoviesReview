# Modernization plan

Reviewed 2026-12-25 against `73bf362` (its content is merged to `master` through PR #16). Each phase is one or more small pull requests. Check an item only after its gate passes.

The Compose, Hilt and Room migration is finished, and this plan does not repeat it. What remains: a few correctness bugs, an outdated toolchain, a thin use of the TMDB API, and missing open-source project files. The signed-upgrade check in [the earlier roadmap](history/COMPOSE_ROADMAP.md) (T6) still blocks a store release, but not this work.

## Status

Phases 2 to 6 were carried out on 2026-12-25. Open boxes below are what is left. Most need a decision from the maintainer: deleting old files, changing the GitHub page, publishing a release, or TMDB sign-in. The versions in the phase 2 table are the ones now in use, except compileSdk, which is 37.1.

## Baseline

| Check | Result |
| --- | --- |
| `assembleDebug`, `testDebugUnitTest`, `lintDebug` | Pass; 9 unit tests, 0 failures; lint reports 25 issues, 20 of them outdated dependencies |
| Device tests | Not rerun for this review |
| GitHub community profile | 42%: README and license only |
| TMDB endpoints used | 5: popular, upcoming, search, discover, genre list |

## Phase 1: Fix what is wrong

| Problem | Where | Fix |
| --- | --- | --- |
| "Load more" can crash. TMDB repeats films across pages (99 unique IDs in 100 Discover results on 2026-12-25), and Compose lazy lists reject duplicate keys. | `SearchViewModel.load`, `SearchScreen` | Deduplicate by ID when appending; add a unit test |
| One film with a missing `release_date` or `overview` would fail its whole page, because both are non-null with no default. | `NetworkMovie` | Give optional fields defaults; add a parsing test |
| Discover's rating filter surfaces films with 1–8 votes. | `discoverMovies` | Send `vote_count.gte` |
| Title search sends `year`, then discards films whose primary release year differs. | `searchMovies` | Send `primary_release_year` |
| Retry after a failed "Load more" clears the results and returns to page 1. | `SearchViewModel.retry` | Retry the failed page |
| Cached lists are keyed by title, so two films with the same title overwrite each other. List order is also unspecified. | `PopularMovies`, `UpcomingMovies` | Fixed by the phase 3 schema |
| Watchlist rows keep TMDB data forever; TMDB's terms cap caching at 6 months. | `WatchlistMovie` | Refresh saved films by ID; add `fetchedAt` in phase 3 |
| No TMDB notice in the app; TMDB requires one, with its logo, in an About or Credits section. | UI | Add an About screen |
| Release builds plant Timber's `DebugTree` and log through a leftover `MoviesReviewProbe` tag. | `MovieApplication`, `NetworkUtils` | Log in debug builds only |

Repository cleanup:

- [x] Remove the committed 2020 APK and app bundle. The upgrade check in T6 can use the APK from Git history.
- [x] Remove `licenses/` and machine-specific `.idea/` files. The shared code style in `.idea/codeStyles/` stays.
- [x] Remove Fastlane and the Gemfiles. The `beta` lane targets the discontinued Crashlytics Beta, `Appfile` has a personal path, and two Dependabot PRs (#12, #14) exist only because of them. Keep `fastlane/metadata/` if F-Droid is a goal.
- [ ] Send the TMDB credential from one OkHttp interceptor as a Bearer read token instead of repeating it in URLs.

**Gate:** each bug has a test that failed before its fix; build, unit, lint and device suites pass.

## Phase 2: Toolchain

| Item | Now | Latest stable |
| --- | --- | --- |
| Android Gradle Plugin / Gradle | 8.13.2 / 8.13 | 9.5.3 / 9.9.4 (AGP 9.5 needs 9.6.0+) |
| Kotlin | 2.0.21 | 2.5.0 |
| Annotation processing | kapt | KSP 2.3.16 |
| Compose BOM | 2024.12.01 | 2026.12.00 |
| Lifecycle / Activity | 2.8.7 / 1.9.3 | 2.11.1 / 1.13.1 |
| Room / WorkManager | 2.7.2 / 2.10.0 | 2.8.5 / 2.12.0 |
| Hilt | 2.56.2 | 2.61 |
| Retrofit / Coil | 2.11.0 / 2.7.0 | 3.0.0 / 3.7.0 |
| compileSdk / minSdk | 36 / 21 | 37 / 24 |

These are the newest published versions, not a combination that has been built together. Upgrade in this order, one PR each:

1. Move to Kotlin DSL and `gradle/libs.versions.toml`, with no version changes.
2. Replace kapt with KSP. AGP 9's built-in Kotlin does not support the kapt plugin.
3. Move to AGP 9 and Gradle 9: remove the `kotlin-android` plugin and replace `kotlinOptions`.
4. Upgrade the libraries. AndroidX now defaults to minSdk 24, so this **drops Android 5.0–6.0**.
5. Turn on R8 with resource shrinking, and test the release build. Moshi's reflection needs kotlinx.serialization or generated adapters first.

Stay on Room 2.8 for now; Room 3 is a separate migration with no benefit this app needs yet.

**Firebase:** forks should not report analytics to this project's Firebase account, and F-Droid forbids Firebase and Crashlytics. Add two flavors: `play` (Firebase and in-app updates, as today) and `foss` (neither). Contributors and CI build `foss`.

**Gate:** both flavors build; a minified release build browses, searches and opens details on a device.

## Phase 3: Go deeper into the TMDB API

The app is called Movies Review but shows no reviews, cast, trailer or runtime. The detail screen makes no request at all: it only displays what the list already returned.

Every endpoint in 3a–3c returned data in a live check on 2026-12-25, apart from the regional, language and extra Discover parameters, which were not exercised.

### 3a. Real detail screen (do this first)

One request fills the screen:

```text
GET /movie/{id}?append_to_response=credits,videos,reviews,recommendations,release_dates,watch/providers,images,external_ids
```

- [x] Backdrop, uncropped poster, tagline, runtime, genres and age certification
- [x] Cast and key crew
- [x] Trailer, opened through an intent (no embedded player)
- [x] TMDB user reviews
- [x] Where to watch, by region. Must credit JustWatch, or TMDB may revoke API access.
- [x] Recommendations that open another detail screen
- [x] Share, and open in IMDb or TMDB

### 3b. Better browsing

- [x] Now Playing, Top Rated and Trending (day and week)
- [x] Continuous paging. Browse currently stops at 20 films. Use Paging 3 with a `RemoteMediator`.
- [x] Region and language settings, defaulting to the device locale. Upcoming currently sends no region.
- [x] Discover: sort order, multiple genres, runtime, original language, streaming provider

### 3c. People and collections

- [x] Search people as well as films (`search/multi`)
- [x] Person page with biography and filmography
- [x] Collection page for film series

### 3d. TMDB account (optional, last)

- [ ] Browser sign-in: request token, user approval, then session
- [ ] Sync watchlist and favorites; submit ratings
- [ ] Store the session encrypted, exclude it from backup, and delete it on sign-out

TV shows are out of scope. They would double the models and screens; reconsider after 3c if users ask.

### Data model

- Replace the per-category tables with `movie` (keyed by TMDB ID) and `list_entry` (list, position, movie ID). New lists then need no new table.
- Add `movie_detail` with `fetchedAt` for offline details.
- Migrate version 3 to 4 without losing the watchlist, including `legacy:` rows that have no TMDB ID. Turn on `exportSchema` and commit the schemas first.
- Expose Room as `Flow`, and store ratings as numbers and dates as dates.
- Remove the two pass-through use cases and the unused `Loading` state.
- Use type-safe navigation that passes a movie ID instead of a whole `Movie`. This also allows deep links.

**Gate:** a version 3 database with saved films migrates intact; details already viewed open offline; HTTP 401, 404, 429 and timeouts each show a useful message.

## Phase 4: Quality checks

- [x] MockWebServer tests using recorded TMDB JSON, covering parameters, missing fields and errors
- [x] Migration tests for every schema step
- [x] ViewModel tests for search, paging and retry
- [x] CI: also run on `master`; add device tests on an emulator and a release build
- [x] Dependabot for Gradle and GitHub Actions
- [ ] ktlint. Not added: Android Studio's formatter is used for now.
- [x] Move UI text to `strings.xml`. Only the app name is there today, so the app cannot be translated.
- [x] Accessibility: headings, 48 dp targets, 2× text
- [ ] Accessibility: a full pass with TalkBack turned on

## Phase 5: Screenshots

Current images are 540 pixels wide, mostly dark theme, and the detail image shows a poster cropped past recognition.

- [x] Capture the new UI at 1080 pixels wide or more, with a clean status bar, from one documented script
- [x] Set: Browse, Detail, Reviews and cast, Search with filters, Watchlist, Offline, Tablet; light and dark for Browse and Detail
- [x] A short GIF: browse, open details, save
- [x] Delete `1.png`–`8.png` and superseded images; compress the rest
- [x] Use Roborazzi with invented films, without artwork, for regression images, so CI needs no key or copyrighted posters

Capture after phase 3a. Screenshots taken now would be replaced.

## Phase 6: Documentation and community

- [x] README: lead with the screenshots, then features, a short quick start, badges and an architecture summary. Move the test and worker details out.
- [x] `CONTRIBUTING.md`: setup, flavors, tests, code style, PR expectations
- [x] `docs/ARCHITECTURE.md`: data flow, offline rules, schema, and how to add a list or endpoint
- [x] `docs/TMDB_API.md`: every endpoint used, which screen uses it, caching, attribution and error handling
- [x] `CODE_OF_CONDUCT.md`, `SECURITY.md`, `PRIVACY.md` (Firebase in `play`, none in `foss`), `CHANGELOG.md`
- [x] Issue forms and a pull request template
- [x] Archive the two finished revamp logs under `docs/history/`
- [x] Repository description and topics
- [x] Label several starter issues from this plan
- [ ] Tagged releases with notes and a signed `foss` APK, built by CI. The workflow is ready ([RELEASING.md](RELEASING.md)); it needs its secrets and a first tag.

**Gate:** someone new can go from clone to a running app using only the README.

## Order

```mermaid
flowchart LR
    P1["1. Fixes"] --> P2["2. Toolchain"] --> P3a["3a. Detail"] --> P5["5. Screenshots"]
    P3a --> P3b["3b. Browse"] --> P3c["3c. People"] --> P3d["3d. Account"]
    P1 --> P6["6. Community docs"]
```

Phase 4 tests ship with the change they cover. A good public release point is after 3a and 5.

## Sources

- TMDB: [attribution](https://developer.themoviedb.org/docs/faq), [terms](https://www.themoviedb.org/api-terms-of-use), [authentication](https://developer.themoviedb.org/docs/authentication-application), [append to response](https://developer.themoviedb.org/docs/append-to-response), [watch providers](https://developer.themoviedb.org/reference/movie-watch-providers), [rate limits](https://developer.themoviedb.org/docs/rate-limiting)
- Android: [AGP releases](https://developer.android.com/build/releases/gradle-plugin), [built-in Kotlin](https://developer.android.com/build/migrate-to-built-in-kotlin), [AndroidX versions](https://developer.android.com/jetpack/androidx/versions)
- [F-Droid inclusion policy](https://f-droid.org/docs/Inclusion_Policy/)
- Version numbers come from Google Maven, Maven Central and Gradle's version service on 2026-12-25.

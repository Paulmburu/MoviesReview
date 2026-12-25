# Movies Review

Movies Review is an open-source Android app for discovering films and keeping a local watchlist. Browse Popular and Upcoming titles from [TMDB](https://www.themoviedb.org/), search and filter the catalog, and save films as **Want to watch** or **Watched**. Cached browse lists and saved films remain available offline. On wide screens, Browse and Detail sit side by side.

The app is also a compact example of Compose navigation, ViewModel state, a Room-backed repository, Hilt, Retrofit, and WorkManager. There are no accounts or cloud watchlist sync.

> **Release status:** The current code builds and its device checks pass, but an in-place upgrade from the historical APK still needs a compatible signing key. See the [roadmap](docs/ROADMAP.md) before publishing a release.

## Screenshots

Captured from the current Compose app on an Android emulator:

| Popular | Upcoming | Detail |
| --- | --- | --- |
| ![Popular movies](screenshots/compose-browse.png) | ![Upcoming movies](screenshots/compose-upcoming.png) | ![Movie detail](screenshots/compose-detail.png) |

| Search | Watchlist | Offline refresh |
| --- | --- | --- |
| ![Search and filters](screenshots/compose-search.png) | ![Saved movies](screenshots/compose-watchlist.png) | ![Cached movies and retry](screenshots/compose-offline.png) |

![Browse and detail side by side on a wide screen](screenshots/compose-wide-detail.png)

Older View-based screenshots remain in [`screenshots/`](screenshots/) for comparison.

## Get started

You need Android Studio or an Android SDK installation with **platform 36**, **JDK 17**, and a [TMDB v3 API key](https://www.themoviedb.org/settings/api). The app supports Android 5.0 (API 21) and newer.

1. Clone the repository and open it in Android Studio, or use the included Gradle wrapper.
2. Create `.env` in the repository root (it is Git ignored):

   ```properties
   MOVIESREVIEW_API_KEY=your_v3_key_here
   ```

3. Build and install on an emulator or connected device:

   ```sh
   ./gradlew :app:assembleDebug :app:installDebug
   ```

The API key can also come from a Gradle property or environment variable named `MOVIESREVIEW_API_KEY`; those take precedence over `.env`. Do not commit a real key. The key is compiled into the APK, so a local file prevents an accidental Git commit but cannot hide it from someone inspecting the built app.

The repository includes Android Google Services configuration for its existing Firebase project. A fork that changes the application ID should use its own Firebase project and matching `app/google-services.json`. The app integrates Firebase Analytics and Crashlytics and Google Play in-app updates.

## How it works

- **Browse:** Popular and Upcoming lists are read from Room. A refresh replaces the relevant cached list; if it fails, the saved list stays visible with a Retry action.
- **Search:** TMDB title search and discovery support genre, release year, and rating filters. Search needs a connection. Genre and rating filters narrow each loaded title-search page, so a page can have fewer visible results than TMDB reports.
- **Watchlist:** Want to watch and Watched are stored on the device. Saving, moving, opening, and removing entries work offline.
- **Background refresh:** WorkManager schedules a daily refresh of both lists and saved films when the device has a connection and the battery is not low. Android chooses the actual run time.
- **Adaptive UI:** Compose shows a single route on phones and a Browse/Detail split at wide widths. Selection survives resizing between those layouts.

```mermaid
flowchart LR
    UI["Compose screens and navigation"] --> VM["ViewModels and UI state"]
    VM --> Repo["MoviesRepository"]
    Repo --> Room["Room cache and watchlist"]
    Repo --> API["TMDB via Retrofit and Moshi"]
    Worker["WorkManager refresh"] --> Repo
    Hilt["Hilt"] --> VM
    Hilt --> Repo
```

The main code is under [`app/src/main/java/tk/paulmburu/moviesreview/`](app/src/main/java/tk/paulmburu/moviesreview/): `ui/` holds Compose screens and ViewModels, `repository/` coordinates local and network data, `database/` owns Room entities and migration, `network/` defines TMDB calls, and `work/` contains refresh work.

## Test

Run the build, unit tests, and lint:

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

With an emulator or device attached, run the normal instrumentation suite:

```sh
./gradlew :app:connectedDebugAndroidTest
```

The live worker cache check is opt-in because it calls TMDB. After building and installing both the app and Android-test APKs, run this with one device connected:

```sh
adb shell am instrument -w -e class tk.paulmburu.moviesreview.LiveRefreshWorkerTest -e live_worker_check true tk.paulmburu.moviesreview.test/tk.paulmburu.moviesreview.LegacyCacheInstrumentation
```

It seeds temporary cache rows, verifies a one-time worker replaces both lists, and restores the previous rows. The normal suite skips the live request. Device checks and release blockers are recorded in the [verification log](docs/ANDROID_REVAMP_FOLLOWUPS.md).

## Contribute

Issues and focused pull requests are welcome. Check the [roadmap](docs/ROADMAP.md) for work in progress, or open an issue to discuss a larger change before coding. Keep changes small enough to review, add a useful test for behavior changes, and include before/after screenshots for UI changes. If you change Room tables, include a migration and a data-preservation check. Run the relevant tests and lint before opening a pull request.

Never include API keys, signing keys, local `.env` files, or personal device data in a commit or issue. The project is licensed under [Apache 2.0](LICENSE). Movie data and poster images come from TMDB; this project is not affiliated with TMDB.

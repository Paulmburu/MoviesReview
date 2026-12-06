# Movies Review

Browse popular and upcoming movies from [TMDB](https://www.themoviedb.org/), read movie details, and revisit cached lists offline.

The app uses Material 3 Compose screens inside its existing Fragment navigation graph. Retrofit and Moshi fetch movies, Room stores the two lists, WorkManager refreshes them, and Dagger provides dependencies.

## Build

Use JDK 17 or newer and Android SDK 36. Put your TMDB **v3 API key** in a local `.env` file at the repository root:

```properties
MOVIESREVIEW_API_KEY=your_key_here
```

The build reads this file without committing it. A Gradle property or environment variable with the same name takes precedence for CI or one-off builds. Keep the value unquoted.

The key is compiled into the Android app, so `.env` keeps it out of Git but does not hide it from someone inspecting the APK.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

To compile the Compose device tests:

```sh
./gradlew :app:compileDebugAndroidTestKotlin
```

Run `./gradlew :app:connectedDebugAndroidTest` with an emulator or device attached.

## Screenshots

Current Compose screens captured on the Small_Phone emulator:

| Popular | Upcoming | Detail |
| --- | --- | --- |
| ![Popular movies](screenshots/compose-browse.png) | ![Upcoming movies](screenshots/compose-upcoming.png) | ![Movie detail](screenshots/compose-detail.png) |

The [offline cache screen](screenshots/compose-offline.png) shows saved movies with a retry message. [Light](screenshots/compose-error.png) and [dark](screenshots/compose-error-dark.png) error-state captures are also available. Older View screenshots remain in [`screenshots/`](screenshots/) for comparison.

The current screen layout is:

```mermaid
flowchart LR
    Browse["Popular / Upcoming poster grid"] --> Detail["Movie poster, rating, date, overview"]
    Detail --> Browse
```

## Progress

Implementation phases and their verification gates are tracked in [`docs/ANDROID_REVAMP_PLAN.md`](docs/ANDROID_REVAMP_PLAN.md).

Licensed under [Apache 2.0](LICENSE).

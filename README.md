<div align="center">

<img src="app/src/main/ic_launcher-web.png" alt="" width="112">

# Movies Review

Find films, see where to watch them and keep a watchlist, even offline.

[![Android](https://github.com/Paulmburu/MoviesReview/actions/workflows/android.yml/badge.svg)](https://github.com/Paulmburu/MoviesReview/actions/workflows/android.yml)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue)](LICENSE)
![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3ddc84)

[Features](#features) | [Getting started](#getting-started) | [Tech stack](#tech-stack) | [Architecture](#architecture) | [Contributing](#contributing)

</div>

| Browse | Film | Demo |
| --- | --- | --- |
| <img src="screenshots/browse-light.jpg" alt="Trending films in a carousel above a grid of popular films" width="260"> | <img src="screenshots/film-dark.jpg" alt="A film page in the colours of its poster" width="260"> | <img src="screenshots/demo.gif" alt="Opening a film, saving it and going back" width="260"> |

Movies Review is an open-source Android app built with Kotlin, Jetpack Compose and Material 3 Expressive. Film data comes from [TMDB](https://www.themoviedb.org/).

> [!NOTE]
> Version 2.0.0, described here, has not been released yet. To try it, [build it from source](#getting-started).

## Features

- **Browse** trending, popular and top rated films, plus what is in cinemas or coming soon in your country.
- **Film pages** with trailers, cast, reviews, age ratings and where to stream, rent or buy.
- **Search** for films and people, or filter by genre, year, rating, length, language and streaming service.
- **Watchlist** of films to watch and films you have watched, stored on your device with no account.
- **Offline reading** of the watchlist and of lists and pages you have already opened.
- **Made for your device:** light and dark themes, wallpaper colours, large text and a side-by-side layout on large screens.

<details>
<summary>More screenshots</summary>

| Browse, dark | Film, light | Cast and crew |
| --- | --- | --- |
| ![Browse in dark theme](screenshots/browse-dark.jpg) | ![Film page in light theme](screenshots/film-light.jpg) | ![Cast and crew](screenshots/cast.jpg) |

| Filters | Search | Watchlist | Offline |
| --- | --- | --- | --- |
| ![Search filters](screenshots/filters.jpg) | ![Search results](screenshots/search.jpg) | ![Saved films](screenshots/watchlist.jpg) | ![Offline message with a Try again button](screenshots/offline.jpg) |

![Browse and a film side by side on a tablet](screenshots/tablet.jpg)

</details>

## Getting started

You need:

- JDK 21 or newer
- The Android SDK with platform 37.1, or an Android Studio version that supports Android Gradle Plugin 9.5
- A free [TMDB API key](https://www.themoviedb.org/settings/api): the v3 key, not the read access token

1. Clone the repository:

   ```sh
   git clone https://github.com/Paulmburu/MoviesReview.git
   cd MoviesReview
   ```

2. Create a file named `.env` in that folder with your key. Git ignores this file.

   ```properties
   MOVIESREVIEW_API_KEY=your_v3_key
   ```

3. Start an emulator or connect a device with Android 7.0 or newer, then install the app:

   ```sh
   ./gradlew :app:installFossDebug
   ```

To run the unit tests, which need neither a key nor a device:

```sh
./gradlew :app:testFossDebugUnitTest
```

> [!WARNING]
> Your key is compiled into the app. Anyone who has an APK you built can read it, so never commit an APK or your `.env` file.

### Common problems

| Message | Fix |
| --- | --- |
| "TMDB did not accept this app's API key" | Check that `.env` is in the root folder and holds the v3 key, then install the app again. A Gradle property or environment variable named `MOVIESREVIEW_API_KEY` is used instead of `.env` if you have one. |
| "SDK location not found" | Open the project in Android Studio once, or set `ANDROID_HOME` to your Android SDK folder. |

## Tech stack

| Area | Libraries |
| --- | --- |
| Interface | Jetpack Compose, Material 3 Expressive, Navigation Compose, Coil |
| Data | Room, Paging 3, DataStore, WorkManager |
| Network | Retrofit, OkHttp, Kotlin serialization |
| Structure | Coroutines and Flow, ViewModel, Hilt |
| Tests | JUnit, Robolectric, Roborazzi screenshot tests, Compose UI tests |

Versions are in [libs.versions.toml](gradle/libs.versions.toml).

## Architecture

```mermaid
flowchart LR
    UI["Compose screens"] --> VM["ViewModels"] --> Repo["MoviesRepository"]
    Repo --> Room["Room: lists, pages, watchlist"]
    Repo --> API["TMDB through Retrofit"]
    Worker["Daily WorkManager refresh"] --> Repo
```

The app is one module. The repository saves TMDB's lists and pages in a Room database and the screens read them from there, which is why they work offline.

There are two flavors: `foss`, the default, has no Google services, and `play` adds Firebase and in-app updates.

| Document | Covers |
| --- | --- |
| [Architecture](docs/ARCHITECTURE.md) | Data flow, offline rules, database, and how to add a list or an endpoint |
| [TMDB API](docs/TMDB_API.md) | Every request the app makes and why |
| [Modernization plan](docs/MODERNIZATION_PLAN.md) | What is done and what is open |
| [Changelog](CHANGELOG.md) | Changes in each version |
| [Privacy](PRIVACY.md) | What the app stores and sends |

## Contributing

Issues and pull requests are welcome. Start with [CONTRIBUTING.md](CONTRIBUTING.md), which covers setup, tests and what a pull request needs, and please follow the [code of conduct](CODE_OF_CONDUCT.md).

Found a security problem? Follow the [security policy](SECURITY.md) instead of describing it in a public issue.

## License and credits

The code is licensed under [Apache 2.0](LICENSE).

This application uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB. Where-to-watch data comes from JustWatch. Posters and photos in the screenshots belong to their owners and are not covered by the license.

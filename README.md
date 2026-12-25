# Movies Review

[![Android](https://github.com/Paulmburu/MoviesReview/actions/workflows/android.yml/badge.svg)](https://github.com/Paulmburu/MoviesReview/actions/workflows/android.yml)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue)](LICENSE)
![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3ddc84)

An open-source Android app for finding films and keeping a watchlist. It is built with Jetpack Compose and Material 3 Expressive, uses [TMDB](https://www.themoviedb.org/) for film data, and keeps working offline.

| Browse | Film | Demo |
| --- | --- | --- |
| ![Trending films in a carousel above a grid of popular films](screenshots/browse-light.jpg) | ![A film page in the colours of its poster](screenshots/film-dark.jpg) | ![Opening a film, saving it and going back](screenshots/demo.gif) |

## Features

- **Browse** what is trending, popular, in cinemas, top rated or coming soon in your country.
- **Film pages** with trailer, cast and crew, age rating, reviews, similar films and where to stream, rent or buy. Each page takes its colours from the poster.
- **People and collections:** open an actor's films, or every film in a series.
- **Search** films and people, or filter by genre, year, rating, length, language and streaming service.
- **Watchlist** of films to watch and films you have watched. It is stored on your device; there is no account.
- **Offline:** lists and pages you have opened stay readable, and so does the watchlist.
- **Large screens:** the list and the film sit side by side.
- Light and dark themes, wallpaper colours, predictive back and large text.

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

## Quick start

You need JDK 17 or newer, the Android SDK with platform 37.1, and a free [TMDB API key](https://www.themoviedb.org/settings/api) (the v3 key, not the read access token). An Android Studio version that supports Android Gradle Plugin 9.5 includes the first two or offers to install them.

1. Clone the repository.
2. Create a file named `.env` in its root. Git ignores it.

   ```properties
   MOVIESREVIEW_API_KEY=your_v3_key
   ```

3. Start an emulator or connect a device with Android 7.0 or newer, then run:

   ```sh
   ./gradlew :app:installFossDebug
   ```

The key can also come from a Gradle property or an environment variable with the same name. It is compiled into the APK, so anyone who has an APK you built can read your key.

## How it is built

```mermaid
flowchart LR
    UI["Compose screens"] --> VM["ViewModels"] --> Repo["MoviesRepository"]
    Repo --> Room["Room: lists, pages, watchlist"]
    Repo --> API["TMDB through Retrofit"]
    Worker["Daily WorkManager refresh"] --> Repo
```

One module, one repository class, and a database that every list and page is read from. There are two flavors: `foss` has no Google services and is the default, and `play` adds Firebase and in-app updates.

- [Architecture](docs/ARCHITECTURE.md): data flow, offline rules, schema, and how to add a list or an endpoint
- [TMDB API](docs/TMDB_API.md): every request the app makes and why
- [Modernization plan](docs/MODERNIZATION_PLAN.md): what is done and what is open
- [Changelog](CHANGELOG.md) and [privacy](PRIVACY.md)

## Contributing

Issues and pull requests are welcome. [CONTRIBUTING.md](CONTRIBUTING.md) covers setup, tests and what a pull request needs.

## Release status

Version 2.0.0 has not been released. Installing it over the 2020 release still needs a check with the original signing key; see T6 in the [earlier roadmap](docs/history/COMPOSE_ROADMAP.md).

## Credits and licence

The code is licensed under [Apache 2.0](LICENSE).

This application uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB. Where-to-watch data comes from JustWatch. Posters and photos in the screenshots belong to their owners and are not covered by the licence.

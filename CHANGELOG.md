# Changelog

Versions follow [semantic versioning](https://semver.org/).

## 2.0.0 (not released)

### Added

- Film pages with trailer, cast and crew, age rating, reviews, similar films and where to watch
- Pages for people and collections
- Trending, in cinemas and top rated lists, with endless scrolling
- Search for people, and filters for genre, year, rating, length, language and streaming service
- Watchlist with films to watch and watched films; swipe to remove, with undo
- Settings for theme, wallpaper colours and country, and the TMDB notice
- Side-by-side layout on large screens
- A `foss` build without Google services

### Changed

- New design with Jetpack Compose and Material 3 Expressive; film pages use their poster's colours
- Opened films, people and collections can be read offline
- Release builds are minified

### Fixed

- Two films with the same title no longer replace each other in the stored lists
- Loading more search results no longer crashes when TMDB repeats a film
- Retrying after a failed page keeps the results already shown
- Films without a release date or description no longer make a whole page fail
- Offline and server errors say what went wrong

### Removed

- Support for Android 4.4 to 6.0. Android 7.0 is now the oldest supported version.

## 1.0.1 and earlier

See the [tags on GitHub](https://github.com/Paulmburu/MoviesReview/tags).

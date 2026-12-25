# Architecture

One Gradle module. Screens observe the database; the repository fills the database from TMDB.

```mermaid
flowchart LR
    Screens["ui: screens"] --> VM["ui: ViewModels"]
    VM --> Repo["data: MoviesRepository"]
    Worker["work: RefreshDataWorker"] --> Repo
    Repo --> DAO["database: MovieDao"]
    Repo --> API["network: TmdbApi"]
    VM --> Settings["data: SettingsRepository"]
    Repo --> Settings
```

## Packages

All under `app/src/main/java/tk/paulmburu/moviesreview/`.

| Package | Holds |
| --- | --- |
| `model` | What the UI shows: `Movie`, `MovieDetail`, `PersonDetail`, `Filters`, `MovieList` and so on. No Android or network types. |
| `network` | `TmdbApi` and the classes TMDB's JSON is parsed into. Only `data` uses them. |
| `database` | Room entities, `MovieDao` and the migrations. |
| `data` | `MoviesRepository`, paging, `SettingsRepository`, and `Mapping.kt`, which turns network and database types into models. |
| `ui` | One folder per area, each with its screens and ViewModel. `MoviesApp.kt` holds navigation and `Routes.kt` its typed routes. Shared pieces are in `common`, colours and type in `theme`. |
| `work` | The daily background refresh. |
| `di` | Hilt modules for the network and storage. |

`app/src/foss` and `app/src/play` each have their own `InAppUpdate`: the first does nothing, the second uses Google Play.

## Data flow

**Lists** (trending, popular, in cinemas, top rated, upcoming) go through Paging. `ListMediator` downloads a page, stores it, and the UI reads the stored rows. Paging asks for the next page as you scroll.

**Films, people and collections** are stored as the JSON TMDB sent, in `cached_response`. A page observes its row and asks the repository to refresh it. Because the JSON is parsed again on every read, showing one more field needs no migration; older rows simply lack it, so new fields need a default value.

**Search** is the exception: results are not stored and need a connection.

**The watchlist** keeps its own copy of the title, poster, rating and description, so it never depends on the cache.

## Offline rules

| Data | Downloaded again when it is older than |
| --- | --- |
| Lists | 6 hours, or when the language or country changes |
| Films, people, collections | 1 day |
| Genres and streaming services | 7 days |

- Stored data is always shown first. If a refresh fails, it stays on screen with a message.
- A page that was never opened shows the error and a **Try again** button.
- `RefreshDataWorker` runs about once a day when there is a connection and the battery is not low. It refreshes the first page of each list and every saved film, and deletes stored pages older than 150 days. TMDB's terms allow caching for at most six months.
- If TMDB deletes a saved film, the saved copy stays.

## Database

Version 4. The exported schemas are in `app/schemas`.

| Table | Key | Purpose |
| --- | --- | --- |
| `movie` | TMDB ID | A film as lists show it, stored once however many lists it is in |
| `list_entry` | list, film | Which films a list has, in which order |
| `list_state` | list | Next page, time and locale of the last download |
| `cached_response` | request, such as `movie/550/en-US` | JSON for films, people, collections, genres and services |
| `saved_movie` | `tmdb:<id>`, or `legacy:…` | The watchlist. Films saved by an older version without a TMDB ID keep a `legacy:` key |

`MigrationTest` opens databases from versions 2 and 3 and checks that nothing saved is lost.

## Adding a list

1. Add a value to `MovieList` in `model/Models.kt`.
2. Say which request loads it in `MoviesRepository.loadList`. The compiler points here if you forget.
3. Add its name to `strings.xml` and to the chips in `BrowseScreen.kt`.

Storage, paging, offline use and the daily refresh then work without further changes.

## Adding an endpoint

1. Add the call to `TmdbApi` and its answer to `TmdbModels.kt`. Give every optional field a default; TMDB leaves fields out.
2. If it belongs to a film page, add it to `append_to_response` on `movie()` instead of making a second request.
3. Map it to a model in `Mapping.kt`.
4. To store it, use `cached` and `refresh` in `MoviesRepository` with a key that contains everything the answer depends on, such as language and country.
5. Add a test to `MoviesRepositoryTest` that checks the request and an incomplete answer.
6. Add a row to [TMDB_API.md](TMDB_API.md).

## Colour and motion

- `Theme.kt` picks the app theme from Settings. A film page builds its own colour scheme from the poster's main colour; `ColorSchemeTest` checks that text stays readable.
- A poster grows into the film page through a shared element, whose key is `Film.sharedKey`. Two posters of the same film on one screen need different keys.
- Android's "Remove animations" setting is respected by Compose itself.

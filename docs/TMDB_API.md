# TMDB API

The app uses [TMDB's v3 API](https://developer.themoviedb.org/reference/intro/getting-started) at `https://api.themoviedb.org/3/`. All calls are in `network/TmdbApi.kt`.

## Requests

| Endpoint | Used for | Stored |
| --- | --- | --- |
| `trending/movie/{day or week}` | Carousel on Browse | 6 hours |
| `movie/popular`, `movie/top_rated` | Film grid on Browse | 6 hours |
| `movie/now_playing`, `movie/upcoming` | Film grid on Browse, for the chosen country | 6 hours |
| `movie/{id}` with `append_to_response` | Film page | 1 day |
| `person/{id}` with `movie_credits` | Person page | 1 day |
| `collection/{id}` | Collection page | 1 day |
| `search/multi` | Search with text | No |
| `discover/movie` | Search without text, by filters | No |
| `genre/movie/list` | Genre filter | 7 days |
| `watch/providers/movie` | Streaming service filter | 7 days |

A film page is one request. `append_to_response` adds `credits`, `videos`, `reviews`, `recommendations`, `release_dates`, `watch/providers` and `external_ids`.

## Parameters

- **Language:** the device language, such as `sw-KE`. Trailers are requested in that language, in English and without a language, because `videos` is otherwise limited to one.
- **Country:** the device's, unless changed in Settings. It selects cinema listings, the age rating and where to watch. For countries without cinema listings the app asks again without a country and shows the worldwide list.
- **Adult films** are excluded from search and filters.
- **Pages** stop at 500, the highest TMDB accepts.

## Search and filters

TMDB cannot filter a text search. With text, the app applies genre, year and rating itself to each page of results, so a page may show fewer results than TMDB returned. The other filters and sorting work only without text, through `discover/movie`, and the filter sheet says so.

- A rating filter also asks for at least 50 votes, and sorting by rating for 300. Without that, films with one or two votes come first.
- A length filter leaves out films whose length TMDB does not know, which it stores as 0.
- `search/multi` also returns TV shows, which the app skips.
- The same film can appear on two pages; repeats are dropped.

## Key

`ApiKeyInterceptor` adds `api_key` to every request. TMDB also accepts a read access token in a header, but that is a different credential, so the app would need it as well as or instead of the key.

The key is compiled into the APK and can be read from it. It is never written to the log, because error messages can contain the address of a request.

## Errors

| Problem | Message |
| --- | --- |
| No connection | You're offline. |
| No answer within 30 seconds | TMDB took too long to answer. |
| 401 | TMDB did not accept this app's API key. |
| 404 | TMDB no longer has this page. |
| 429 | Too many requests. Wait a few seconds. |
| Anything else | TMDB sent an answer this app could not use. |

Nothing is retried automatically while you wait; **Try again** does it. The background refresh is retried later by WorkManager.

## Attribution

TMDB's [terms](https://www.themoviedb.org/api-terms-of-use) and [FAQ](https://developer.themoviedb.org/docs/faq) require its logo and a notice, which are in Settings under About. Where-to-watch data must credit JustWatch, which the film page does. Data may be cached for at most six months; the app deletes pages after 150 days.

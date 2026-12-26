# Contributing

Bug reports, ideas and pull requests are welcome. For a larger change, open an issue first so we can agree on the approach before you spend time on it. Everyone taking part is expected to follow the [code of conduct](CODE_OF_CONDUCT.md).

## Setup

Follow the [getting started steps](README.md#getting-started). You need your own TMDB key to run the app, but not to build it or run the tests.

| Flavor | For | Contains |
| --- | --- | --- |
| `foss` (default) | Contributors, CI, F-Droid style builds | No Google services |
| `play` | Google Play | Firebase Analytics, Crashlytics and in-app updates |

Work in `foss`. If you publish your own `play` build, use your own application ID and replace `app/src/play/google-services.json` with one from your own Firebase project.

## Checks

```sh
./gradlew :app:testFossDebugUnitTest :app:verifyRoborazziFossDebug
./gradlew :app:lintFossDebug
```

With an emulator or device connected:

```sh
./gradlew :app:connectedFossDebugAndroidTest
```

Gradle uninstalls the app when that command ends, which deletes its watchlist. Use an emulator you do not mind clearing.

| Tests | Cover |
| --- | --- |
| `app/src/test/.../data` | Requests, parsing, errors and caching against a local web server; database migrations |
| `app/src/test/.../ui` | Search state, colour contrast and screen images |
| `app/src/androidTest` | Screens, navigation and refresh scheduling on a device |

### Screen images

`ScreenshotTest` compares screens with the images in `app/src/test/screenshots`. It uses invented films without posters, so no key or copyrighted artwork is needed. If you change a screen on purpose, record the images again, look at each one and commit them:

```sh
./gradlew :app:recordRoborazziFossDebug
```

The README pictures come from a real device. `python3 screenshots/capture.py` takes them again; its header says what it needs.

## Code

- Kotlin official style, as Android Studio formats it.
- Look for an existing composable or helper before writing a new one, and explain any new dependency in the pull request.
- Put visible text in `strings.xml`, and give icons that act as buttons a content description.
- Changing a Room table needs a new version, a migration, the exported schema in `app/schemas` and a test in `MigrationTest`. A watchlist must never be lost.
- [ARCHITECTURE.md](docs/ARCHITECTURE.md) shows where things go.

## Pull requests

- One change per pull request, small enough to review in one sitting.
- Add a test when behaviour changes; for a bug, one that fails without the fix.
- Attach before and after screenshots for UI changes, in light and dark.
- Never commit an API key, a signing key, `.env` or personal data.

Maintainers: see [RELEASING.md](docs/RELEASING.md) for how to publish a version.

Contributions are accepted under the project's [Apache 2.0 licence](LICENSE).

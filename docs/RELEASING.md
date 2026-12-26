# Releasing

Pushing a version tag runs [release.yml](../.github/workflows/release.yml). It runs the unit tests, builds the `foss` APK, signs it and attaches it to a **draft** release with the notes from the changelog. Nobody can see the draft until a maintainer publishes it.

## Set up once

Add these under **Settings > Secrets and variables > Actions**:

| Secret | Value |
| --- | --- |
| `MOVIESREVIEW_API_KEY` | A TMDB v3 key. Anyone can read it from the APK, so do not use one you need to keep private. |
| `SIGNING_KEYSTORE_BASE64` | The keystore file as base64 text |
| `SIGNING_KEY_ALIAS` | The name of the key in the keystore |
| `SIGNING_STORE_PASSWORD` | The keystore password |
| `SIGNING_KEY_PASSWORD` | Only if the key has a different password from the keystore |

If you do not have a keystore, create one outside the project folder. The command asks for a password.

```sh
keytool -genkeypair -keystore movies-review.keystore -alias movies-review -keyalg RSA -keysize 4096 -validity 10000
```

To copy it as base64 on macOS (on Linux, use `base64 -w0 movies-review.keystore`):

```sh
base64 -i movies-review.keystore | pbcopy
```

> [!IMPORTANT]
> Keep a backup of the keystore and its password. Android only installs an update signed with the same key, so without them nobody can update the app; they have to uninstall it and lose their watchlist.

## Make a release

1. In `app/build.gradle.kts`, raise `versionCode` and set `versionName`.
2. In `CHANGELOG.md`, give the version its own heading, such as `## 2.0.0 (2027-01-15)`. The text below it becomes the release notes.
3. Merge that to `master` and wait for its checks to pass.
4. Tag the merged commit:

   ```sh
   git switch master && git pull
   git tag v2.0.0
   git push origin v2.0.0
   ```

5. When the workflow ends, download the APK from the draft release and try it on a device. If an earlier release is installed, install over it and check that the watchlist is still there.
6. Publish the draft.

If the workflow fails, it says what is missing. Delete any draft it made before you run it again.

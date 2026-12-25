# Privacy

Movies Review has no accounts and shows no ads. This page describes what the code in this repository does.

## On your device

Your watchlist, settings and copies of lists and pages you opened are stored in the app's private storage. If device backup is turned on, Android may include them in your backup. Uninstalling the app deletes them from the device.

## Sent to others

- **TMDB** (`api.themoviedb.org` and `image.tmdb.org`) receives your searches and filters, the pages you open, your language and country, and your IP address, as with any website. Saved films are also requested once a day to keep them current. See [TMDB's privacy policy](https://www.themoviedb.org/privacy-policy).
- **Links** to trailers, reviews, TMDB and IMDb open in another app, under that site's own policy.

## The two versions

| | `foss` | `play` |
| --- | --- | --- |
| Firebase Analytics (usage statistics) | No | Yes |
| Firebase Crashlytics (crash reports) | No | Yes |
| Google Play in-app updates | No | Yes |

In the `play` version, Firebase sends usage and crash data to Google. See [Firebase's privacy information](https://firebase.google.com/support/privacy).

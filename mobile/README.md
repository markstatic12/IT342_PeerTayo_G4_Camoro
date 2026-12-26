# PeerTayo for Android

The PeerTayo app in Kotlin. It has the same look, wording and rules as the website, and uses the same backend.

## What it does

- Welcome page, sign in, sign up, Google sign-in
- **Home**: what's due, your average, comments, forms you're running
- **To rate**: who to rate next, soonest deadline first. Unfinished ratings are kept on the phone.
- **My results**: all forms together or one at a time, with search and sorting
- **Submitted**: the marks you gave
- **Forms**: make, edit, extend, archive or delete a form, see class results, save them as CSV, release results
- Notifications, settings, and a short guide on each screen (the **?** button)

## Make an APK to share

```
gradlew assembleRelease
```

The file is `app/build/outputs/apk/release/app-release.apk`. It uses the live site at `peertayo.onrender.com`, so it works on any phone with internet. Raise `versionCode` in `app/build.gradle.kts` before sharing an update.

Build it on the same computer each time. The APK is signed with that computer's debug key, and phones refuse an update signed with a different one.

The live server sleeps when nobody uses it, so the first screen can take a minute or two.

## Run it with a backend on your computer

Start the backend on port 8080, then say where it is:

```
gradlew installDebug -Ppeertayo.host=10.0.2.2        # virtual phone
gradlew installDebug -Ppeertayo.host=192.168.1.20    # real phone on the same Wi-Fi
```

Without `peertayo.host`, the app uses the live site and its real data.

## Google sign-in

Google Cloud needs an Android client in the same project as the website's, with the package `com.example.peertayo_mobile` and the signing key's SHA-1 (`gradlew signingReport`).

## Tests

```
gradlew testDebugUnitTest
```

## Where things are

Everything is in `app/src/main/java/com/example/peertayo_mobile/`.

| Folder | What's in it |
|---|---|
| `data` | Calls to the backend, the saved session, unfinished drafts |
| `shared` | The ten criteria, dates and wording, sorting forms |
| `ui` | Reusable pieces: buttons, cards, charts, rating circles, menus |
| `landing`, `auth` | Welcome, sign in, sign up |
| `dashboard` | The five tabs |
| `evaluation` | Rating, making a form, class results, one person's results |
| `notification`, `settings`, `guide` | The rest |

Each screen is an Activity or Fragment with a ViewModel. Colours, text and button styles are in `res/values`.

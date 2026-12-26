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

## Run it

1. Start the backend on port 8080.
2. Open the `mobile/` folder in Android Studio and press Run.

The build finds this computer's address on the network by itself, so the virtual phone and a real phone on the same Wi-Fi both work. If it picks the wrong one:

```
gradlew assembleDebug -Ppeertayo.host=192.168.1.20
```

If the computer's address changes, build again. Windows may ask to let Java through the firewall for a real phone.

Google sign-in needs the project's own Google client ID and signing key.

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

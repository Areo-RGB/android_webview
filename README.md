# Minimal Android WebView

A tiny **Java-only** Android WebView shell. No Kotlin, AndroidX, Compose, Capacitor, Flutter, or .NET runtime.

## Set your website

Edit `app/build.gradle` and replace `https://example.com` in the `buildConfigField 'String', 'WEB_URL', ...` line with your HTTPS site URL.

## Build

Open the repository in Android Studio (JDK 17, Android SDK 35) and build the app, or run with installed Gradle 8.9:

```bash
gradle :app:assembleDebug
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`

GitHub Actions also builds a downloadable debug APK for every push to `main`.

## Notes

- JavaScript and DOM storage are enabled.
- Android system WebView provides the browser engine.
- Cleartext HTTP is disabled; use an HTTPS URL.
- Back navigates WebView history.
- The example URL is a placeholder, not your actual app.
- Debug APKs are for testing; sign a release APK with your own key for distribution.
- Web content still determines most runtime performance.

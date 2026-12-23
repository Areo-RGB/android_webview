# Android WebView Lite

The lightest possible Android WebView app: one Java `Activity`, no Gradle,
no AndroidX/Kotlin, no resources. The system WebView provides the browser
engine, so the APK is ~17 KB.

Hardcoded URL (`START_URL` in `src/com/example/webviewlite/MainActivity.java`):

```
https://aistudio.google.com/apps?source=user&tag=recently-viewed
```

## Build

Requires JDK 17 and Android SDK 35 (`build-tools;35.0.0`). No Gradle needed —
`build.sh` runs `aapt2` (manifest only) + `javac` + `d8` + `zipalign` +
`apksigner` directly:

```bash
./build.sh        # outputs WebViewLite.apk, signed with the debug key
```

A prebuilt signed `WebViewLite.apk` is committed in this repo, and GitHub
Actions builds/uploads one on every push to `main`.

## Install

```bash
adb install -r WebViewLite.apk
```

## Notes

- JavaScript and DOM storage are enabled; all navigation stays in the WebView.
- Tabs: tap `+` in the tab bar to open a new tab (loads the hardcoded URL),
  tap a tab title to switch, tap `×` to close it. Closing the last tab exits.
- Pinned tabs: long-press a tab title to pin it (📌 marker). Only pinned
  tabs (URL + title) are saved and restored on launch; unpinned tabs are
  in-memory only. Closing or unpinning a tab removes it from the saved list.
  If no tabs are pinned, launch opens one fresh tab at the hardcoded URL.
- Back navigates the current tab's WebView history.
- minSdk 23, targetSdk 35. Cleartext (`usesCleartextTraffic`) is allowed.
- To load a different site, edit `START_URL` and rebuild.

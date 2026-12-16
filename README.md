# Axion Next 3.0.2

Axion Next is Mazhar Ansari's agentic Android app (Kotlin / Jetpack Compose).

| Path | What it is |
|---|---|
| `source/` | Full Android source (Kotlin/Jetpack Compose, Gradle KTS), plus the backend broker in `source/backend/`. |
| `build.sh` | One-command build. Downloads the sherpa-onnx AAR if missing; builds a signed release APK only if a local `signing/` folder exists, otherwise a debug APK. |
| `MANIFEST.json` | Machine-readable version of this table. |
| `ANALYSIS-REPORT.md` | Earlier analysis of the app. |
| `DEFAULT-SKILLS.md` | Default skills pack notes. |

## App facts
- applicationId: `com.mazharansari.axion.next`
- versionName: `3.0.2`, versionCode: `102`
- compileSdk 36, JDK 17, Android Gradle Plugin via Gradle wrapper.
- This is a separate app from the older Axion (`com.mazharansari.lumi`); it installs alongside it and does not update over it.

## Build
Requirements: JDK 17, Android SDK (platform 36 + build-tools), `ANDROID_HOME` set.
```
bash build.sh
```
The 41 MB `sherpa-onnx-2.0.4.aar` is not stored in this repository; `build.sh` downloads it automatically.

Without a local signing keystore this produces a debug APK. The release signing key is **not** in this repository and must never be committed.

For each new version: bump `versionCode` and `versionName` in `source/app/build.gradle.kts`.

## Security
No signing keys, keystore passwords, API keys or tokens are stored in this public repository. Connector OAuth secrets belong in the backend worker's secret store, never in source or chat.

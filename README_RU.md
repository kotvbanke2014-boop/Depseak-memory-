# DeepSeek Memory (Android)

Android project for locally collecting text that the Android Accessibility framework exposes from the DeepSeek app.

## Build
The GitHub Actions workflow `.github/workflows/build-apk.yml` builds a debug APK on pushes to `main` and on manual workflow dispatch. Download the `DeepSeekMemory-debug` artifact from the Actions run.

## Important limitations
- This is an experimental starter project, not a tested release.
- It stores visible/accessibility-exposed text locally on the device.
- It does not read hidden server-side chat history.
- It does not automatically extract durable facts or inject memory into a new DeepSeek conversation.
- Android package filtering currently checks whether the package name contains `deepseek`; verify this on the target device before relying on it.
- Accessibility access is powerful. Enable the service only if you understand what it can read, and disable it when not in use.

## Enable
1. Install the debug APK on Android.
2. Open DeepSeek Memory.
3. Tap "Включить службу доступности".
4. Find and enable DeepSeek Memory in Android Accessibility settings.
5. Return to the app and check the captured text.

The app includes buttons to refresh, copy, and clear locally stored text.

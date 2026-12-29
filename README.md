# ICAD Reader

Android CAD file reader for AutoCAD drawing formats.

## Target platform
- Android 17 runtime compatibility (API 37 device)
- Compiles/targets stable Android API 36 until API 37 platform packages are available in the SDK repository
- Kotlin + Jetpack Compose + Material 3
- Application ID: `com.i1co.icadreader`

## Current implementation
- CAD library screen with recent files and search.
- SAF file picker (no broad storage permission).
- Receives a single file from other apps using `ACTION_VIEW` and `ACTION_SEND`, and first item from `ACTION_SEND_MULTIPLE`.
- Copies imported documents into app-private storage so a source app's temporary content URI does not break reopening.
- SQLite history, most-recent ordering, up to 100 stored drawings, and clear-history action.
- Read-only viewer shell with an explicit message when the native renderer is not installed.
- CAD engine adapter boundary and API 37 GitHub Actions build workflow.

## Supported file extensions in the library
- Required: `.dwg`, `.dwf`
- Also accepted by the import workflow: `.dxf`, `.dwfx`

Acceptance by the picker is not proof of rendering support. A real CAD engine is required to decode and render each format.

## Important: native CAD renderer is still a required integration
The repository currently does **not** include a DWG/DWF rendering engine, and it does not yet produce a functional CAD-viewing APK. ICAD Reader needs a licensed ODA Android SDK package and its native libraries, or another engine with equivalent verified DWG and DWF support.

ODA confirms that its Android `OdaAndroidApp` sample reads and renders DWG, DXF, JPG, DAE and DWF:
- https://www.opendesign.com/faq/android-and-ios
- https://docs.opendesign.com/td/td_sample_OdaAndroidApp.html

ODA membership and redistribution terms must be checked before distributing the app:
- https://www.opendesign.com/oda-membership

Do not commit proprietary ODA SDK archives or native binaries to this public repository unless the applicable license expressly allows it. Integrate them in a private module and implement `CadDocumentEngine` / JNI rendering adapter.

## Build
Open in Android Studio with Android SDK Platform 37 installed and sync Gradle, then run:

```bash
gradle :app:assembleDebug
```

A GitHub Actions workflow is included at `.github/workflows/android.yml`.

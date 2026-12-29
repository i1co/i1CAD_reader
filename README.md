# ICAD Reader

Android application for viewing CAD drawings, initially targeting Android 17 (API 37) and Android 17-compatible UI.

## Product scope
- Read-only viewer: no editing or authoring tools.
- Initial formats: DWG and DWF, with a format-adapter architecture for future CAD formats.
- Library-first workflow inspired by the established IPDF Reader experience: open/import files, recent files, reading history, and resume last viewed drawing/page.
- Android Storage Access Framework for opening files shared from other apps and browsing local storage with user-granted access.

## Important format-engine note
DWG and DWF require a compatible CAD rendering SDK/engine. This repository starts with a clean viewer shell and adapter boundary; it does not claim native DWG/DWF rendering until a licensed/compatible engine is integrated. Keep the engine behind `CadDocumentEngine` so the UI and file library remain independent of the vendor.

## Target platform
- Android API 37 (Android 17)
- Kotlin
- Jetpack Compose
- Material 3

## Build
Open the project in a recent Android Studio with Android SDK Platform 37 installed, then sync Gradle and run the `app` configuration.

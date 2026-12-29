# ICAD Reader

A read-only Android DWG drawing viewer, with a library and interaction style based on the user's successful IPDF Reader workflow.

## Target
- Android 17 device compatibility; compile/target SDK 36 while API 37 platform packages are not available in the SDK repository used by CI.
- Kotlin + Jetpack Compose.
- Native C/C++ bridge through JNI.
- Application ID: `com.i1co.icadreader`.

## DWG rendering engine (free/open source)
ICAD Reader uses LibreDWG, a GNU GPL-3.0-or-later C library, as a Git submodule at `app/src/main/cpp/libredwg`. The DWG serializer, JNI bridge, Kotlin drawing model/decoder, and Canvas renderer are adapted from the GPL-3.0 CleanCAD Viewer project:
https://github.com/june690602-blip/opendwg

The submodule is pinned to a known LibreDWG commit. Clone/build with submodules initialized:
```bash
git clone --recurse-submodules https://github.com/i1co/i1CAD_reader.git
```
For an existing clone:
```bash
git submodule update --init --recursive
```

## Implemented app workflow
- DWG-only import using Android Storage Access Framework.
- Receives DWG from other apps through Android VIEW/SEND intents.
- Copies incoming documents to app-private storage for reliable reopening.
- SQLite recent-file history (latest 100), search, and clear-history.
- Native DWG parsing through LibreDWG/JNI.
- 2D Canvas renderer with pinch zoom, drag/pan, double-tap fit and fit-to-screen action.
- Read-only viewing; no save/edit operation is exposed.

## Supported content and limitations
This is a practical open-source DWG reader, not a full AutoCAD clone. DWG versions and advanced objects vary in coverage. LibreDWG documents that some advanced R2010+ objects can be skipped when unsupported. Test with representative drawings from the user's workflow before relying on it for production.
- Primary target: 2D DWG drawings.
- Complex proxy/custom objects, some dynamic blocks, external references, font substitutions, raster underlays, 3D solids and some advanced dimensions may not render completely.
- Large drawings may require memory/performance tuning.

## Build
Requirements:
- Android Studio / JDK 17
- Android SDK Platform 36 and Build Tools 36.0.0
- Android NDK 30.0.14904198
- CMake 4.1.2
- Git submodules initialized

Build:
```bash
gradle :app:assembleDebug
```

GitHub Actions builds the debug APK and uploads it as a workflow artifact after the build succeeds.

## License obligations
LibreDWG and the adapted CleanCAD implementation are GPL-3.0. ICAD Reader must remain GPL-3.0 compatible when distributed with these components. Preserve source notices, provide the corresponding source and license to recipients, and review GPLv3 obligations before publishing or distributing APKs. See `LICENSE` and `THIRD_PARTY_NOTICES.md`.

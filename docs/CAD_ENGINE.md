# CAD rendering engine decision

## Required behavior
ICAD Reader is a read-only CAD viewer. The file picker and library UI must not be mistaken for a renderer: DWG/DWF/DXF data must be decoded by a real CAD engine before geometry can be displayed.

## Recommended evaluation candidate: ODA Drawings SDK
Open Design Alliance documents an Android sample named `OdaAndroidApp` that reads and renders DWG, DXF, JPG, DAE and DWF. This directly matches the first-release requirement better than attempting to parse DWG in Kotlin. ODA also documents Drawings SDK support for DWG/DWF visualization on mobile.

References:
- https://www.opendesign.com/faq/android-and-ios
- https://www.opendesign.com/products/drawings
- https://docs.opendesign.com/td/td_sample_OdaAndroidApp.html

## Integration plan
1. Obtain the ODA SDK package and confirm commercial/development licensing, Android ABI coverage (arm64-v8a for current phones), and supported DWG/DWF versions.
2. Import the vendor Android sample and its native C++/JNI libraries into a dedicated `cadengine-oda` module. Do not copy proprietary SDK binaries into this public repository unless the license explicitly permits it.
3. Implement `CadDocumentEngine` with a read-only adapter. Expose open, close, pan, zoom, fit-to-screen, rotate, layout selection and layer visibility only as required by the viewer.
4. Render in a dedicated viewer screen using the SDK's Android view/surface. Keep Compose responsible for app navigation and chrome.
5. Test representative DWG/DWF files: 2D plans, layouts, external references, SHX fonts, raster references, large drawings, and corrupt/unsupported files.

## First release formats
- Must-have: DWG, DWF
- Next: DXF, DWFX (confirm direct support or conversion path in the selected SDK)
- Additional extensions such as DWT/DWS should be added only after verifying that the SDK can meaningfully display them. A template/standards file is not necessarily a conventional drawing.

## Current repository status
The current branch contains the Android Compose application shell, document picker and engine interface only. It does **not** yet render CAD geometry. A licensed ODA SDK package and its integration are required for real DWG/DWF viewing.

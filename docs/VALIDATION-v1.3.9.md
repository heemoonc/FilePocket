# v1.3.9 / build61 validation

## Build and automated checks

On 2026-12-07 the prepared JDK 17, Android SDK 35 and project Gradle wrapper completed `:app:testDebugUnitTest :app:assembleRelease :app:lintDebug` successfully. All **238 JVM tests passed**, with zero failures/errors/skips. Lint reported **0 errors, 35 warnings and 4 informational findings**. These are JVM/static checks, not Android device emulation.

APK metadata: `com.filepocket.app`, versionName `1.3.9`, versionCode `61`. The release certificate was verified against the official SHA-256 fingerprint:

```text
4b2a60d7973990e8c4f9d7440d265e55e758d0a6fda8e6f763910426fd73a946
```

The APK is 7,478,740 bytes. The Android Downloads export matches the built artifact:

```text
9062552d557ee12936c62037876646053e754d5d7b1883022c1968e580c06bd2  FilePocket-v1.3.9-build61.apk
```

Tests added since build50 cover Android collection mapping, native storage traversal/permission checks, file icon classification and palette contrast, refresh coalescing/cancellation/stale results, persisted pane display/layout preferences, SVG classification/source bounds/XML rejection and thumbnail geometry.

## Current-device checks

On the connected Android tablet, Settings → Updates reported **1.3.9 · build61**. Public sample files were used for:

- English UI switching and restoration to Korean.
- Expanded navigation, grouped sections, compact navigation in a real narrow floating window, and switching between full tablet and narrow-window layouts.
- Two panes showing a local file list and a grid of three SVG thumbnails: landscape, portrait with transparency, and intrinsic dimensions without a viewBox. Files added to the visible folder appeared through automatic refresh.
- Markdown rendering of headings, lists, a table and code.
- ZIP contents showing a folder, a README file and the extraction button (extraction was not executed in this session).
- Light/dark appearance switching and restoration to Light.

Five current screenshots are linked in the READMEs. The portrait capture is a cropped **990 × 1767** real tablet app window, not a physical-phone test. These observations confirm those UI paths only. There were two saved favorites during capture; capacity for three at normal text size was calculated from 48 dp rows and the current section spacing, not claimed as a three-favorite device test.

## Remaining coverage

This session did not re-run the complete file copy/move/delete/USB matrix, actual APK icon parsing, every raster/SVG edge case, background/process-loss persistence, WebDAV streaming/player compatibility or all permission/provider failures. Physical phones, other Android/OEM versions, reduced motion and maximum system text size were not validated. Lint warnings remain recorded rather than described as a clean lint run.

SVG thumbnails apply to local and SAF files. No automatic WebDAV image downloading or ZIP thumbnail extraction was added. Static SVG filters/animation are not supported; malformed/oversized sources fall back to category icons.

# FilePocket v1.3.14 / build66

## Change
- Grid checkbox and item menu overlay the upper left/right corners of the 112dp thumbnail region.
- Removed the separate 48dp control row, saving 48dp per grid card.
- Both controls retain independent 48dp touch targets and native accessible labels/states. Theme-colored opaque backplates preserve contrast on photographs in light/dark themes.
- Existing grid column policy, thumbnails, extension badge, filenames, selection and item menu logic are retained. List and Details layouts are unchanged.

## Validation
- Release build passed; 257 JVM tests passed; Android lint: 0 errors, 39 warnings, 4 informational findings. APK version 1.3.14 / build66 and official signing certificate verified. Downloads copy SHA-256: e781927779810bf27d34259ef4b01d1bac1e1224d7a896dbc1c56afc306847fd.
- Original device verification checklist (results below): verify two-column phone/narrow pane; checkbox toggles selection without opening file; item menu opens without opening file; thumbnail opens as before; extension badge remains bottom-right; controls stay inside the image region; inspect light and dark themes.
- Physical-phone/OEM coverage and accessibility-service execution are not yet verified for this change.

## Current-device results (2026-12-07)
- About screen confirms 1.3.14 / build66.
- Actual tablet narrow two-column and wide six-column grid inspected: controls overlay the image region, with no separate button row; bottom-right extension badges remain visible.
- Checkbox selects/deselects without opening the file. Item menu opens Open/Copy/Move/Rename/Delete/Details without opening the file.
- Light and dark themes visually inspected; opaque theme backplates keep controls visible on both light and dark images.
- Original light theme and single-pane layout restored after testing.
- Physical phone, largest font, screen-reader execution and thumbnail external-open flow were not re-tested in this pass.

## Artifact

- Package `com.filepocket.app`; versionName `1.3.14`; versionCode `66`.
- `FilePocket-v1.3.14-build66.apk`: 7,495,136 bytes.
- SHA-256: `e781927779810bf27d34259ef4b01d1bac1e1224d7a896dbc1c56afc306847fd`
- Official signing certificate SHA-256: `4b2a60d7973990e8c4f9d7440d265e55e758d0a6fda8e6f763910426fd73a946`.
- Existing README captures are from build61 and predate this layout change.

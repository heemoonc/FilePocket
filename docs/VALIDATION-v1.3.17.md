# FilePocket v1.3.17 / build69 — Thumbnail corner controls

## Changes
- Checkbox visual reduced from 18 to 16 dp; menu dots from 16 to 14 dp high.
- Both visuals sit 4 dp from the thumbnail's top and corresponding side edge instead of being centered within their 48 dp targets. Independent touch targets, selection semantics and menu behavior remain.
- Removed persistent Android indexing explanations in collection views at all widths. Breadcrumbs remain unchanged.

## Build and static checks
- Final release assembly and JVM tests passed: 261 tests, zero failures, errors or skips.
- Android lint: 0 errors, 39 warnings, 4 informational findings.
- Package, version, official signing certificate and matching Downloads export hash verified.

## Current-device results (2026-12-07)
- User approved Android installation; About confirmed 1.3.17 / build69.
- Wide tablet image grid and actual narrow portrait floating window inspected in the light theme. Narrow window retained three columns.
- Visible corner checkbox taps selected and deselected without opening the file. Corner menu taps opened the item menu independently.
- Android indexing explanation absent; folder breadcrumbs preserved.
- Temporary selection cleared; original full-screen tablet layout and collapsed pane restored; returned to the initiating conversation.
- This was a real tablet narrow-window test, not a physical phone test. Physical phones, other Android/OEM versions, screen-reader interaction and a separate dark-theme pass were not tested for build69.

## Artifact
- Package: `com.filepocket.app`; versionName: `1.3.17`; versionCode: `69`.
- `FilePocket-v1.3.17-build69.apk`: 7,511,520 bytes.
- SHA-256: `10687b4ab37ee655a3e500dd4bd77ddfdba05113f8d1d377a40f67ed19bada20`.
- Official signing certificate SHA-256: `4b2a60d7973990e8c4f9d7440d265e55e758d0a6fda8e6f763910426fd73a946`.
- README screenshots remain explicitly labeled build61 captures; they precede the recent layout changes.

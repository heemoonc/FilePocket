# FilePocket v1.3.16 / build68 — Phone gallery layout (C)

## Changes
- Windows below 600dp use a navigation drawer instead of a permanent rail. Storage, Network, Favorites, Settings and pane 1/2 switching remain in the drawer. Local and WebDAV toolbars expose the navigation button.
- Local phone toolbar: navigation menu, current folder/title, search/refresh when space allows, right-aligned overflow. Back/forward/up remain in overflow and Android Back retains navigation history; drawer Back closes the drawer first.
- Compact phone folder tools: count plus icon controls for filter, sort/direction, current view and selection. Persistent Android index explanation is omitted in the phone layout.
- Phone grid: up to three columns with 6dp gaps, square cropped raster previews, one-line filename and file size, no per-item date. SVG previews retain full-image fit. Original files unchanged.
- Existing 18dp checkbox/16dp menu visuals and independent 48dp targets retained; narrower windows reduce column count to prevent target overlap.
- Window-width policy leaves tablet rail, dual panes and existing tablet grid unchanged. Large text still scales and filename truncates visually while item menu provides details.

## Checks
- Build successful; 261 JVM tests passed (0 failures/errors/skips). Android lint: {'Warning': 39, 'Information': 4}. Official certificate and version 1.3.16 / build68 verified. Downloads export SHA-256 matches: 8071e8cdc76645104f29b58666dbd29c46f50a79250d1c7e547b3e5666cb9ec2.
- Pure-policy tests: 320/360/384/412dp phones have three columns, small-window fallbacks fit 96dp minimum cells, 600dp window breakpoint, no lost navigation actions and toolbar width budgets.

## Install and current-device checklist
- Open APK via FilePocket and leave Android installation confirmation to user; wait for user completion before app validation.
- Verify About 1.3.16 / build68.
- Actual narrow window: no persistent rail; drawer opens/closes, background tap/Back closes it, destinations and pane 1/2 remain accessible, Settings/WebDAV accessible.
- Check three-column raster crop, single-line metadata, checkbox/menu independent taps, view cycle, filter/sort and overflow navigation.
- Resize narrow to wide: tablet rail/dual panes remain, selections/history not reset, no layout crash.
- Physical-phone, largest-font and other Android/OEM execution are separate from JVM policy checks.

## Current-device results (2026-12-07)
- User-approved installation completed; About confirms 1.3.16 / build68.
- Actual narrow floating portrait tablet window shows full content width, no persistent rail, three cropped square thumbnail columns and single-line filename/size. This is a real tablet narrow window, not a physical phone test.
- Drawer opens from local toolbar; Android Back closes drawer while preserving image collection. Pane 1 → 2 → 1 switching preserves the original collection.
- Checkbox selects/deselects without opening file; item menu opens independently; Grid → Details → List → Grid cycle works.
- Settings accessible from drawer; dark/light phone-layout display inspected. Network + opens WebDAV connection form with its navigation menu; return to Images via drawer works. No server connection/account change was performed.
- Resizing back to full tablet restores rail and two independent panes without crash. Original light theme and single-pane collapse restored, temporary selection cleared.
- Physical phone, largest font, screen-reader interaction, filter/sort dialog selection and file-operation regression matrix were not re-tested in this pass.

## Artifact

- Package `com.filepocket.app`; versionName `1.3.16`; versionCode `68`.
- `FilePocket-v1.3.16-build68.apk`: 7,511,520 bytes.
- SHA-256: `8071e8cdc76645104f29b58666dbd29c46f50a79250d1c7e547b3e5666cb9ec2`
- Official signing certificate SHA-256: `4b2a60d7973990e8c4f9d7440d265e55e758d0a6fda8e6f763910426fd73a946`.
- Existing README screenshots are build61 captures, preceding this new phone layout.

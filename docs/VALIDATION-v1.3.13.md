# FilePocket v1.3.13 / build65

## Changes
- Grid uses actual pane content width: two columns from 212dp, more on wider panes. The previous 144dp adaptive minimum produced one column on phones.
- Two 48dp controls plus card padding still fit each grid cell. Windows narrower than 212dp use one column to avoid overlapping controls.
- View button depicts the current mode. Tap still cycles List → Grid → Details → List. Long-press tooltip describes current mode and the next action; accessibility exposes the current state.
- Local top overflow menu aligns to the right; navigation retains the existing single-row width budget.

## Automated verification
- build65: 257 JVM unit tests passed; Android lint completed; signed release assembly passed. Official certificate and APK version 65 / 1.3.13 verified. Downloads copy SHA-256 matches.
- Grid tests cover 320/360/384/412dp app widths after rail/gutters, exact two-column boundary, touch-control fit, monotonic column counts and tablet columns.

## Device verification after installation
- Phone: enter Images and cycle all three views. Grid should display two cards side by side; List/Details should remain rows.
- Verify current-mode glyph matches the content and the tooltip names the next mode.
- Check selection, item menu, thumbnail, two-line filename and scrolling in the two-column layout.
- Tablet: compare single/dual panes, collapsed sidebar and restored pane; columns should adapt to each pane.
- Verify overflow stays right-aligned and no toolbar wraps.
- Restart app and verify each pane restores its view mode.

## Current-device results
- Installed app About screen verified: version 1.3.13 / build65.
- Actual Android tablet: narrow left pane shows two grid columns; wide single pane shows six columns. Native node bounds confirm same-row selection controls in separate columns.
- List → Grid → Details → List cycle verified; screenshot confirms grid glyph in grid mode. Top overflow is right-aligned.
- Physical phone execution, minimum-width split-window, dark theme and restart persistence were not re-verified in this pass. Phone-width policy is covered by JVM boundary tests.
- Android lint: 0 errors, 39 warnings, 4 informational issues. JVM tests are not device GUI tests.

## Artifact

- Package: `com.filepocket.app`; versionName `1.3.13`; versionCode `65`.
- APK: `FilePocket-v1.3.13-build65.apk`; 7,495,136 bytes.
- SHA-256: `fe6d4df6f4cfd350f9929454fc51146169809390f35216c637e56c289ce690bc`
- Official signing certificate SHA-256: `4b2a60d7973990e8c4f9d7440d265e55e758d0a6fda8e6f763910426fd73a946`.
- Build, JVM tests and lint completed on 2026-12-07. Other Android/OEM versions were not verified. Existing README screenshots remain build61 and do not represent build65 validation.

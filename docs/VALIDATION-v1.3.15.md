# FilePocket v1.3.15 / build67 — Minimal thumbnail controls

## Changes
- Applied selected C / Minimal concept to grid cards only.
- Checkbox: 18dp visual, no outer background, filled white interior when unchecked and theme primary fill/checkmark when checked, fine slate outline.
- Menu: 16dp visual, no tile/pill/border background. White dots with fine dark keyline preserve visibility over both bright and dark image areas.
- Independent 48dp touch targets retained; checkbox role, checked state, enabled state, labels and native ripple retained through toggleable/IconButton.
- 112dp thumbnail region, two-column policy, filename and extension badge remain unchanged. Existing list/details controls unchanged.

## Automated checks
- Release build passed; 257 JVM tests passed (0 failures/errors). Lint: 0 errors, 39 warnings, 4 informational findings. Version 1.3.15 / build67 and official signing certificate verified. Downloads export hash matches: 04e678f7a2f01a058abb290e82dc185a6330abfc77589dff6de66dcd9b1f5631.

## Device verification checklist (results below)
- Confirm About 1.3.15 / build67 after installation.
- Inspect checkbox and menu over light and dark thumbnails in both themes, two-column and wide grid.
- Toggle checkbox without opening file; open item menu without opening file.
- Verify no outer backgrounds, stable bounds and no new control row; extension badge remains visible.
- Physical phone and screen-reader execution are separate from tablet observations and JVM tests.

## Current-device results (2026-12-07)
- Installed About screen: version 1.3.15 / build67 confirmed.
- Wide six-column and narrow two-column grids inspected on Android tablet. Checkbox/menu visual backgrounds removed, filled checkbox interior and tiny outlined menu dots visible over bright and dark images; bottom-right extension badges retained.
- Checkbox selects/deselects without opening file. Item menu opens Open/Copy/Move/Rename/Delete/Details without opening file.
- Both controls expose 132px × 132px native bounds at 2.75 density (48dp). Checked state reported correctly by native accessibility nodes; no screen-reader interaction test was performed.
- Dark theme checked/unchecked and light theme unchecked appearance inspected. Original light theme and single-pane layout restored, temporary selection cleared.
- Physical phone, largest font, keyboard navigation and thumbnail external-open flow were not re-tested in this pass.

## Artifact

- Package `com.filepocket.app`; versionName `1.3.15`; versionCode `67`.
- `FilePocket-v1.3.15-build67.apk`: 7,495,136 bytes.
- SHA-256: `04e678f7a2f01a058abb290e82dc185a6330abfc77589dff6de66dcd9b1f5631`
- Official signing certificate SHA-256: `4b2a60d7973990e8c4f9d7440d265e55e758d0a6fda8e6f763910426fd73a946`.
- README screenshots remain actual build61 captures and predate the minimal controls.

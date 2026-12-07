# FilePocket v1.3.18 / build70 validation

- Expanded drawer/sidebar: Pane 1 and Pane 2 share one row, equally weighted, 8dp gap, minimum 48dp touch height.
- Compact rail: numeric buttons remain vertical.
- Localized Korean/English labels, selected semantics and Tab role; existing pane activation/restore behavior retained.
- Release build successful; 261 JVM tests passed with zero failures/errors/skips.
- Lint: 0 errors, 39 warnings, 4 informational findings.
- Official signing certificate and version 1.3.18 / build70 verified; exported Downloads APK hash matches.
- APK SHA-256: f02ea6a742606822199228ba3bc3bf86f78ae13a1fff40df1baab02bac2ac601

## Current-device results (2026-12-08)
- User-approved installation completed; About confirmed 1.3.18 / build70.
- Real tablet narrow floating portrait window: Pane 1 / Pane 2 share the same y bounds, each approximately 96dp wide and 48dp high with an 8dp gap. Labels are not clipped.
- Switching 1 → 2 → 1 moves the active highlight and leaves the drawer open for choosing a destination.
- Independently inspected light and dark appearances; no overlapping buttons or displaced labels.
- Full-screen tablet resize restored dual panes without a crash. Original light theme, active first pane and collapsed second pane restored.
- Korean labels checked on device; English labels and placeholders checked by source review and existing translation tests.
- Physical phones, other Android/OEM versions, screen-reader interaction, largest system font and reduced-motion settings were not separately tested. The compact rail's vertical layout was reviewed in source, not exercised in this device pass.


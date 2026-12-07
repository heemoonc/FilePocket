# FilePocket v1.3.19 / build71 — Adaptive view modes

- Windows below 600dp: List ↔ Grid. Wider windows: List → Grid → Details → List.
- Saved Details displays as List in a narrow window without overwriting the saved choice. Returning to a wide window restores Details unless the user explicitly changes the view.
- Displayed icon, next-action label, detail header and file rows use the same effective view.

## Validation (2026-12-08)
- Signed release build successful; 262 JVM tests passed, zero failures/errors/skips.
- Lint: 0 errors, 39 warnings and 4 informational findings.
- Official signing certificate retained; version 1.3.19 / build71 and matching Downloads export hash verified.
- User-approved installation completed. About confirms 1.3.19 / build71.
- Real tablet: select Details in wide view, narrow to actual floating portrait window and observe List, widen again and observe restored Details columns.
- Narrow window: List → Grid → List → Grid verified. Button labels match the current and next modes; grid retains three columns.
- Original wide layout restored with Grid selected. This pass used the light theme; physical phones, other Android versions, largest text, screen-reader interaction and separate dark appearance were not re-tested.
- APK: FilePocket-v1.3.19-build71.apk
- SHA-256: 2aa6e54f75834caf4c440b37407d8e7f8167f6ec3cfbdc423410c9fc6d33ec91

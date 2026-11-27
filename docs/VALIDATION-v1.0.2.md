# FilePocket v1.0.2 / build36 device language validation

Date: 2026-11-28 (Korea). Current Android tablet, 3200 × 2136 screen. Installed version was read from Settings → About. These are real-device observations, separate from the previously passing 138 unit tests.

| Check | Result | Evidence |
|---|---|---|
| Installed version | Pass | About shows 1.0.2 · build36. |
| Automatic Korean on initial launch | Pass | Korean home/sidebar/settings; Use device language visibly selected. |
| English override | Pass | Settings, sidebar, storage labels and accessibility labels switch to English. |
| English after activity exit/relaunch | Pass | Exited using Android Back, reopened FilePocket and observed English. |
| Explicit Korean choice | Pass | English → 한국어 restores Korean settings. |
| Return to automatic selection | Pass | English → Use device language restores Korean on this Korean-language tablet. |
| Automatic mode after activity exit/relaunch | Pass | Reopened app still uses Korean. |
| Korean user-guide link | Pass | About → User guide opens USER_GUIDE.ko.md on GitHub; rendered heading 파일포켓 사용 설명서 is visible. |
| End state | Restored | Device-language mode retained; returned to the initiating FilePocket/main session in Mobile Codex. |

No language-selection defect was observed in this batch. The Korean language-settings popup was visually inspected; the three radio options were visible and usable.

## Limits

- Non-Korean device-language fallback is covered by unit tests. The tablet's OS language was not changed.
- Relaunch checks recreate the activity; they do not prove process-death or reboot persistence.
- Storage permission is currently not granted. This batch does not retest local file operations, retention of an open document across language changes, or saved WebDAV transfers.
- This is one tablet, not validation across other Android/OEM versions or narrow window sizes.

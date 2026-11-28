# FilePocket v1.1.1

**Version name:** 1.1.1 · **versionCode:** 48 · **Package:** com.filepocket.app

- A valid cross-pane drop now opens **Confirm copy** instead of immediately transferring files. This applies to local copies, WebDAV uploads and WebDAV downloads, including drops on a specific folder.
- Show the item count, up to three filenames, original location, destination and that originals are kept. Only **Copy** starts the transfer. Cancel, Back or dismissing the dialog performs no transfer and leaves the shared copy queue untouched.
- Capture destination pane identity, parent folder and server session. Revalidate on confirmation; a changed destination cannot silently redirect a pending drop. Screen recreation discards an unconfirmed proposal.
- Consume each proposal before executing it, preventing duplicate clicks and stale dialog callbacks from repeating a copy or acting on a newer proposal.

Release build succeeded; 181 unit tests passed, including 7 new confirmation/label tests; lint reported 0 errors, 33 warnings and 5 informational findings. New tests cover proposal/cancel, exact-destination single execution, rejected stale destinations, superseded dialogs and reentrant duplicate confirmation. These checks are separate from real-device validation; installation is required to check drag → dialog → Copy and cancellation in the actual UI.

[English user guide](USER_GUIDE.md) · [한국어 사용 설명서](USER_GUIDE.ko.md)

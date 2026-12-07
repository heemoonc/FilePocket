# FilePocket v1.4.0 / build73 — Network protocol expansion

## Implemented
- Shared network client contract preserving the existing HTTPS WebDAV behavior and adding SMB 2/3, FTP, explicit/implicit FTPS and password-authenticated SFTP.
- Shared listing, per-file upload/download, new folder, TXT/Markdown/ZIP readers, media range reads and existing transfer/drop paths.
- Protocol selector, default ports, SMB domain field, SSH host-key approval, encrypted saved profiles/options and v1 WebDAV profile migration.
- FTPS uses system certificate trust and hostname verification with protected data channels. SFTP verifies host keys before passwords; changed pins are rejected. SSHJ uses platform JCA selection and supported modern algorithms without replacing Android Keystore/global providers.
- Cloud buttons use official-app Android document providers only when available. They verify returned URI provider ownership, retain existing SAF behavior and place connected folders under Network. Direct Google/OneDrive/Dropbox OAuth login and API adapters are NOT implemented: owner reported no registered developer apps. English/Korean registration instructions are included.

## Build and automated verification (2026-12-08)
- Final release build succeeded; 270 JVM tests passed, zero failures/errors/skips.
- Lint: 0 errors, 42 warnings and 4 informational findings. Three additional warnings identify trust-manager helper classes in bundled Commons Net/Bouncy Castle jars; the app does not use trust-all TLS. FTPS explicitly uses the system validating trust manager and rejects an untrusted server before credentials in a socket integration test. Warnings were not suppressed.
- FTP socket integration: passive listing with Unicode names, upload/download, range seek, conflict refusal, folder creation and temporary-name cleanup.
- SFTP embedded-server integration: unknown/changed host-key refusal, no password before verification, pinned listing/read/write/seek/new folders and exclusive-create conflict refusal.
- SMB socket test: SMB2+ negotiation and signing-required flag before authentication. No actual NAS authentication or SMB file-transfer round trip was available for this pass.
- Profile tests cover legacy migration, protocol/default/override ports, encoded paths and traversal/credential rejection.
- Runtime license asset catalog matches 70 resolved runtime artifacts, including notices and non-Apache full license bodies.

## Current-device verification
- User-approved installation completed; About confirms version 1.4.0 / build73 on the Android tablet.
- Existing saved WebDAV connection remained readable after update. Controlled test connection was not saved.
- Real device SFTP: first host-key dialog matched the separately derived server SHA-256 public fingerprint; after trust and explicit reconnect, listing succeeded and FilePocket-network-test.txt opened in the internal viewer with the expected controlled-test content.
- The earlier forced-BC/X25519 Android incompatibility is fixed in this final build and did not recur in the device connection/read test.
- Google Drive document-provider entries appeared in Android's picker. Picker cancelled without selecting an account or granting a folder. Dropbox-provider absence showed the explicit unavailable-provider message. No actual cloud-account end-to-end file access was tested.
- Narrow floating-window accessibility bounds inspected: protocol/address/port and three service buttons fit the window. Password-visible form screenshots were unavailable under phone-control privacy rules; no bypass attempted.
- Original full-screen tablet layout restored, temporary SFTP draft cleared through New connection, returned to local Home and the initiating Mobile Codex conversation. Controlled loopback test server stopped.

## Limits
- Real NAS/FTP/FTPS server variants, physical phones, other Android/OEM versions, a separate dark-theme pass, largest fonts and screen-reader interaction remain unverified for this expansion.
- No folder transfer, remote rename/move/delete, SSH private-key authentication or SMB share discovery. FTP's final check/rename cannot prevent every concurrent same-name race. Native media reads reconnect per block; high-latency performance needs more qualification.
- Cloud folder support depends on a provider offering tree grants; installing a service app alone is not sufficient. Native cloud OAuth remains outstanding pending developer registration, implementation and real-account validation.

## Artifact
- Package: com.filepocket.app; versionName: 1.4.0; versionCode: 73.
- FilePocket-v1.4.0-build73.apk: 11,085,636 bytes.
- APK SHA-256: 759b9c3db9c65a90ffa28f0368d50de8dc0a041d352780b31dc52d33bf920134.
- Official signing certificate SHA-256: 4b2a60d7973990e8c4f9d7440d265e55e758d0a6fda8e6f763910426fd73a946.
- Downloads export hash verified. Superseded build72 test APK was removed from Downloads after build73 export verification.

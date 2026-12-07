# Network connections

## Server protocols

The connection form supports WebDAV over HTTPS, SMB 2/3, FTP, explicit FTPS, implicit FTPS and SFTP. Choose the type, enter a connection name, full server address and credentials, then use Test or Save and connect. Passwords are optional to retain; saved profiles and options use the existing Android Keystore encrypted store. Existing WebDAV profiles migrate without deleting them.

| Type | Example | Default port | Notes |
|---|---|---|---|
| WebDAV | `https://host/dav/` | 443 | Existing WebDAV behavior |
| SMB 2/3 | `smb://host/share/folder/` | 445 | Share name required; optional domain/workgroup; signing required; no SMB1 |
| FTP | `ftp://host/folder/` | 21 | Passive mode, UTF-8 names; credentials/data are not encrypted |
| Explicit FTPS | `ftps://host/folder/` | 21 | AUTH TLS; encrypted control/data; system trust and hostname validation |
| Implicit FTPS | `ftpsi://host/folder/` | 990 | TLS from connection start; encrypted control/data; system trust and hostname validation |
| SFTP | `sftp://host/folder/` | 22 | Password authentication; platform-supported modern SSH algorithms (no SHA-1 key-exchange/host-signature fallback); compare and approve the first SHA-256 host-key fingerprint before connecting again; changed trusted keys are rejected |

Server connections share file listing, per-file upload/download, new folders, text/Markdown and ZIP previews, copy/drop confirmation and seekable media reads. Folder transfers and remote rename/move/delete remain outside this version. SFTP/SMB create new files exclusively. FTP stages a random temporary file and checks the destination again before rename; FTP servers may still replace a destination created by another client in the final check/rename race. Cancelled or failed transfers can leave partial files. FTP/SFTP/SMB range reads establish bounded connections per block, so high-latency streaming needs further performance testing.

SSH private-key authentication, SMB share discovery, SMB guest servers requiring unsigned sessions, legacy FTP encodings and server-specific FTPS data-session reuse have not been implemented or qualified in this pass.

## Google Drive, OneDrive and Dropbox

**Current implementation uses Android document providers, not FilePocket OAuth login.** Install and sign in to the official service app, choose the service in the network connection screen, and select a folder in Android. The service must expose an Android document provider that supports folder grants. Availability is provider/device dependent; installing an app does not guarantee this. If no provider is found, FilePocket explains the limitation instead of showing a fake successful connection.

Only a folder returned by the chosen service's package is accepted. URI permissions are retained by Android; cloud passwords and OAuth tokens are not requested by FilePocket. Connected folders appear under Network and use the existing provider-backed browser/file-operation capabilities. The provider controls supported writes, streaming, offline behavior and availability.

## Direct cloud login — registration prerequisite, not yet implemented

The owner reported no registered developer apps. Native OAuth account login and direct service API adapters are therefore not included in this build. Register apps first; do not put client secrets or user tokens in an APK, source repository or chat.

- **Google Drive:** create a Google Cloud project, enable Drive API, configure OAuth audience/consent, and register Android package `com.filepocket.app` with the release signing SHA-1 below. Use Google's Android authorization SDK for authorization; custom-scheme desktop OAuth must not be reused on Android. Full-drive browsing may require restricted-scope verification. [Android authorization](https://developers.google.com/identity/authorization/android), [Drive scopes](https://developers.google.com/workspace/drive/api/guides/api-specific-auth).
- **OneDrive:** register a Microsoft Entra public/native application with the account types needed. Configure an Android redirect for this package/signing certificate and delegated file permissions. Use authorization code with PKCE/MSAL, with no embedded client secret. [Android app registration](https://learn.microsoft.com/en-us/entra/identity-platform/quickstart-register-app), [MSAL Android configuration](https://learn.microsoft.com/en-us/entra/msal/android/msal-configuration).
- **Dropbox:** create a scoped API app; choose Full Dropbox if arbitrary existing-file browsing is required rather than only App folder. Configure the eventual native redirect and minimal account/file scopes. Use PKCE and refresh-token support. [OAuth guide](https://developers.dropbox.com/oauth-guide), [App console](https://www.dropbox.com/developers/apps).

Release package: `com.filepocket.app`.
Release certificate SHA-1: `04:0F:8C:AE:E5:0E:E5:BD:6F:71:29:53:27:F7:E6:B5:C7:7E:4C:72`.
Release certificate SHA-256: `4B:2A:60:D7:97:39:90:E8:C4:F9:D7:44:0D:26:5E:55:E7:58:D0:A6:FD:A8:E6:F7:63:91:04:26:FD:73:A9:46`.

Public client IDs/app keys and allowed redirect details are needed before implementing the native flows. Service account sign-in, consent, publishing/verification and real-account end-to-end tests require the account owner's action.

Android SSH compatibility: SSHJ uses normal JCA provider selection instead of forcing the platform’s older provider named BC. Unsupported X25519/Ed25519 algorithms are omitted from negotiation; modern supported ECDH/DH-SHA2 alternatives remain. Android Keystore/global provider order is unchanged.

MSAL Android signature hash (Base64 SHA-1): `BA+MruUO5b1vcSlTJ/fmtcd+THI=`.

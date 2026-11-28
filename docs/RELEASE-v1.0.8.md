# FilePocket v1.0.8

**Version name:** 1.0.8 · **versionCode:** 42 · **Package:** com.filepocket.app

- Fix remote rows that did nothing when tapping formats other than TXT/MD/ZIP. All idle file rows now have an open action.
- Keep the built-in text/Markdown and ZIP viewers. Other formats download a temporary copy and launch an installed app using a read-only content URI.
- Add **Open in another app** to every remote file menu, including files with built-in previews.
- Show download progress, cancellation, errors and a clear message when no compatible app exists. Handle PDF, Office, HWP/HWPX, media and platform MIME types; unknown formats use the binary fallback.
- Share only a completed cached copy. No server credentials or server URLs are sent to the viewer. There is no automatic write-back to WebDAV.
- Bound external-opening copies to 256 MiB per file and 512 MiB total. Prune copies older than 24 hours on subsequent opens. Failed/cancelled copies are cleaned up; larger files can be downloaded to normal storage instead.

This opens a complete downloaded copy, not a media stream. Device viewers and supported codecs determine whether a file can actually be displayed. Official signing and existing server-file operations remain unchanged.

Release build, unit tests and lint are checked before publishing. Tests cover MIME routing, bounded cache writes, metadata/stream failures, cancellation cleanup, filename safety, collisions, quota and expiry. Actual Android app handoff, no-handler UX and authenticated real-server behavior require build42 installation and device verification.

[English user guide](USER_GUIDE.md) · [한국어 사용 설명서](USER_GUIDE.ko.md)

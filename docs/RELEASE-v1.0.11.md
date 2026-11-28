# FilePocket v1.0.11

**Version name:** 1.0.11 · **versionCode:** 45 · **Package:** com.filepocket.app

- Keep WebDAV checkbox checked/unchecked colors stable while a PDF or other remote file is downloading or another server operation temporarily locks selection.
- Explicitly use the same themed colors for enabled and temporarily disabled states. This removes the default disabled-gray transition without making the checkbox interactive while busy.
- Retain selection state, the existing 48 dp checkbox footprint, progress/cancellation and file-opening behavior.

Release build, existing unit tests and lint are checked before publishing. This is a visual change; unit tests do not verify pixel stability. Build45 installation is required to compare the checkbox appearance before/during/after PDF loading, cancellation and return from an external viewer, in both light/dark themes and for checked/unchecked items. Android’s external app transitions remain unchanged.

A subsequent [real-device check](VALIDATION-v1.0.11.md) found stable checkbox appearance for checked/unchecked PDF downloads on the current tablet in light theme. Dark theme, cancellation and external-reader rendering remain unverified in that session.

[English user guide](USER_GUIDE.md) · [한국어 사용 설명서](USER_GUIDE.ko.md)

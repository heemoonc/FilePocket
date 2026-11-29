# v1.2.0 / build50 validation

## Build and automated checks

The signed release APK was built with the prepared Android SDK, JDK and project Gradle wrapper. All 207 release JVM unit tests passed, with zero failures, errors or skipped tests. Android lint reported zero errors, 33 warnings and 5 informational findings. APK metadata reports `com.filepocket.app`, versionName `1.2.0`, versionCode `50`; the official release certificate was verified. The Android Downloads export was compared to the built artifact using SHA-256.

Eleven new MockWebServer tests exercise streaming HTTP reads: a virtual 5 GiB file opened with a one-byte probe, an exact seek above 2 GiB, EOF, servers ignoring ranges, malformed/compressed/overflowing range headers and incorrect lengths, changed ETags/totals, redirect and foreign-origin rejection, authentication and precondition failures, probe-discovered validators, bounded sequential-read caching, cache integrity after a failed seek and invalid read bounds.

Five new registry tests exercise opaque tokens, expiration of inactive sessions, preservation of active descriptors, the eight-descriptor cap, idempotent lease release, bounded session eviction and revocation after launch failure. One new MIME test covers common video/audio formats without relying on Android MIME mappings.

These are JVM HTTP/state tests. The virtual multi-gigabyte file is not an actual media file and does not establish real player or device compatibility.

## Current-device and other Android versions

Build50 has not yet been installed and tested on the tablet. Real external-player launch, audio/video decoding, seeking via Android's proxy file descriptor, background behavior and live-server interoperability remain pending. No other Android version or OEM has been validated for this change. Compilation against API 35 and a minimum API of 26 do not substitute for those checks.

An owned eight-second silent WAV and a batch device checklist are available in Android Downloads. Use an isolated remote test folder and test-owned media. Verify the connection-name breadcrumb and its root navigation, playback, forward/back seeking, media above the former 256 MiB limit, simultaneous browsing, unsupported-range/connection failures, process loss and non-media viewer regressions. No private server path or media name is included in this report.

The server must return valid HTTP byte ranges and the chosen player must support the codec. Non-media temporary opening still has the prior cache limits. Streaming session data is process-only and must be recreated after process loss.

# v1.3.11 / build63 validation

## Build and automated checks

On 2026-12-07, `:app:testDebugUnitTest :app:assembleRelease :app:lintDebug` completed successfully using the prepared JDK/SDK and project Gradle wrapper. **253 JVM tests passed**, with zero failures, errors or skipped tests. Lint reported **0 errors, 39 warnings, 4 informational findings**. New URI-conversion style suggestions are warnings; this is not described as a warning-free lint run.

APK metadata was read from the APK itself with aapt2: `com.filepocket.app`, versionName `1.3.11`, versionCode `63`. DEX contents include the new update client and public API endpoint. The official release signing certificate was verified:

```text
4b2a60d7973990e8c4f9d7440d265e55e758d0a6fda8e6f763910426fd73a946
```

The 7,478,752-byte APK matches the Android Downloads export:

```text
aeac09d75fb18308922d64d3e96965790330be4df44926217ba340bbbda80758  FilePocket-v1.3.11-build63.apk
```

## New test coverage

Five toolbar tests exercise the reported phone-width budget, smaller panes, each integer width from 48–800 dp, folder/home variants, no lost or duplicate actions, and pane-restore control reservation. They assert that visible buttons plus overflow fit the available width at full 48 dp targets.

Ten release-update tests exercise newer/equal/ahead build comparison, 64-bit build codes, draft/prerelease rejection, matching tags/assets, missing/duplicate/unuploaded APKs, invalid links, anonymous request headers, no release, rate limiting, server errors, malformed/oversized chunked metadata, redirect rejection and cancellation of an in-flight request. HTTP tests use MockWebServer; these are JVM tests, not an Android GUI simulation.

The added org.json dependency is test-only and is not a new bundled runtime library.

## Public API and device status

A separate anonymous host-side request to GitHub's public latest-release endpoint returned HTTP 200 and identified v1.3.9 / build61 before this release was published. That validates host reachability and the release asset naming contract, not Android-device network behavior. The current release's code uses Long build codes from an exactly matching official uploaded APK filename and restricts links to this repository.

Build63 has not been installed/operated in this agent verification session. Phone portrait toolbar placement, menu navigation actions, narrow settings rendering, check status announcements, offline/retry, and a future newer-release download/install flow require device checks. Publishing build63 changes the latest public metadata; an installed build63 should report up to date after a successful check.

Current README screenshots remain actual build61 tablet and narrow-window captures. They predate both fixes and are not physical-phone or build63 verification. Prior current-device observations remain in [build61 notes](VALIDATION-v1.3.9.md). Other Android/OEM versions and the complete file/network/player/permission matrix were not re-tested in this change.

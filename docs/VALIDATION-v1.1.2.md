# v1.1.2 / build49 validation

## Automated and package checks

Release build, release JVM unit tests and Android lint were run with the project's Gradle wrapper and the prepared Android toolchain. The unit suite contains 190 tests, including 9 new name-conflict tests. No tests failed or were skipped. Android lint reports 0 errors, 33 warnings and 5 informational findings.

The new tests cover extension preservation, the first unused positive suffix, case-insensitive collisions, hidden files, dotted folder names, existing numbered names, a transfer waiting for an explicit answer, edited names, duplicate callbacks, destination changes while awaiting an answer, invalid names, dismissal and coroutine cancellation cleanup. These are JVM tests, not Android UI or filesystem-provider integration tests.

The release APK's package/version metadata and official signing certificate are checked before export. The exported Android Downloads APK is compared byte-for-byte by SHA-256 with the built artifact.

## Current-device and compatibility status

Build49 has not yet been installed and exercised on the current tablet. Dialog layout, keyboard interaction, real local copy/move/paste and live WebDAV conflict transfers remain pending installation. Prior build48 device checks do not establish that build49's conflict dialog works on-device. No other Android version or device has been validated for this change.

An isolated fixture folder and a batch validation checklist were saved in Android Downloads. Planned cases include numbered names, edited and invalid names, cancellation, partial-batch cancellation, folder collisions, moves, cross-pane drag confirmation, live uploads/downloads, English/Korean, light/dark themes and narrow windows. Only test-owned files should be used.

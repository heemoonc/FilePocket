# FilePocket v1.0.11 device validation

Date: 2026-11-29. Release: v1.0.11, versionCode 45.

The user reported installing build45. Checks used the current Android tablet in landscape (3200 × 2136), Korean UI and light theme. This is a limited real-device check, not validation of all devices or themes.

| Check | Result |
| --- | --- |
| Connect an existing saved WebDAV profile and navigate folders | Passed |
| Open a small PDF and cancel Android’s app chooser | Passed; returned to FilePocket |
| Open an approximately 8 MiB PDF with its checkbox selected | Selected state and checkbox bounds retained after returning |
| Download an approximately 19 MiB PDF with checkbox unselected | Captured during actual transfer; outline appearance and size stayed stable |
| Download the same PDF with checkbox selected | Captured during actual transfer; purple fill and check mark stayed stable |
| Sidebar brightness during the captured transfers | No dimming observed |
| List viewport and checkbox bounds across loading | Unchanged in the sampled before/during/after snapshots |
| Return from Android’s app chooser | Selection and scroll position retained |
| Cleanup | Test selection cleared; both panes returned to Home; initiating conversation reopened |

The large-PDF checkbox bounds remained [1957, 1340, 2089, 1472] physical pixels, a 132-pixel footprint corresponding to the existing 48 dp control. In the unselected case the list viewport remained [1957, 497, 3134, 2092]. Appearance was assessed visually from screenshots; this was not a frame-by-frame video or numerical color comparison. No checkbox flicker was reproduced in these sampled conditions.

The checks did not modify source files on the server, select a default PDF app, or open PDF content in an external reader. Only the app’s normal temporary download cache was used. Private filenames, server addresses and screenshots are omitted.

## Not covered by this session

Dark theme, split-screen/phone layouts, other Android versions, accessibility/font-scale settings, actual external-reader rendering, download cancellation/failure, and USB attach/detach were not validated in this session.

## Build checks (separate from device checks)

Before release publication: release APK built successfully; 167 unit tests passed; lint reported 0 errors, 33 warnings and 5 informational findings. These checks do not establish visual stability.

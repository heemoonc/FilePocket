# FilePocket v1.0.12 / build46 device validation

Date: 2026-11-29. Settings → About visibly showed `1.0.12 · build46`.
Environment: current Android tablet, Korean UI, landscape 3200 × 2136.

| Check | Result |
| --- | --- |
| Lower (second-pane) collapse control during a roughly 19 MiB WebDAV PDF open, light theme | No tint, size or position change observed in before/busy snapshots |
| Same operation, dark theme | No tint, size or position change observed in before/busy snapshots |
| Busy semantics | Lower control disabled during the second-pane operation; upper control stayed enabled |
| Return from Android app chooser in both themes | Both collapse controls enabled again with unchanged bounds |
| Collapse second pane, then restore | Passed; restore action appears at the right of the remaining pane toolbar; remote list position retained |
| Collapse first pane, then restore | Passed; restore action appears at the left of the remaining pane toolbar; both panes returned |
| End state | Original explicit light theme restored; both panes Home; no selected files; initiating conversation reopened |

Upper control bounds were [1826, 948, 1958, 1080]; lower control bounds were [1826, 1102, 1958, 1234], in physical pixels. These bounds were the same before/busy/after the sampled operations. Appearance was assessed visually from screenshots, not with frame-by-frame video or numerical color measurement. The reported lower-button disabled-gray flash was not reproduced under these conditions.

No server files were changed, no default handler was selected, and no PDF content was opened in an external reader. Only ordinary temporary download cache was used. Private filenames, server addresses and screenshots are omitted.

## Limits

The busy transition sampled here was a second-pane WebDAV PDF open. Busy first-pane/local operations, cancel/error paths, split-screen/phone layouts, other Android versions, accessibility and larger font settings were not retested. This is not a complete GUI regression test.

## Separate build checks

Release build succeeded before publication; 167 unit tests passed; lint had 0 errors, 33 warnings and 5 informational findings. Documentation-only device results do not require a new APK.

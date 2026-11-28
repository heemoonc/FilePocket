# FilePocket v1.1.0

**Version name:** 1.1.0 · **versionCode:** 47 · **Package:** com.filepocket.app

## Shared copy/move queue

Copying in one local pane now makes the same batch available in the other pane. Both show the count and first filename, with Cancel and Paste here. Cancelling clears the shared batch; only one paste may claim it, and an active batch cannot be replaced. Copy instructions no longer open a blocking dialog. The queue survives activity recreation through the pane ViewModels, but is not persisted after process death.

## Drag into a folder

Hold a file/folder, then drag to the opposite pane. A folder row or thumbnail is a specific destination: the drop copies inside that folder without opening it. Dropping on the list background or a normal file copies into the current folder. The destination is highlighted and named. Edge scrolling helps reach folders outside the visible list. Toolbars, sidebar and outside-list drops are rejected.

Dragging a selected item copies the selected group; an unselected item copies only itself. A stationary long press opens item actions; checkbox selection and ordinary file opening remain available. Drag always copies and preserves originals. Explicit Move and the shared queue remain the way to move.

Local-to-local supports files/folders and accessible USB locations. Local-to-WebDAV and WebDAV-to-local support files and visible child-folder destinations. Remote folder transfer and remote-to-remote transfer remain unsupported. The shared queue itself is for local items pasted into local folders; remote transfers use drag or upload/download controls. Duplicate-name, writable-folder and self/descendant-copy checks remain in place.

## Validation

Release build succeeded; 174 unit tests passed (including 7 new shared-queue tests); lint reported 0 errors, 33 warnings and 5 informational findings. New queue tests cover shared immutable snapshots, move intent, duplicate claims, busy replacement/cancel protection, stale completion, cancellation and empty capture. Actual touch drag, folder hit testing, auto-scroll, narrow windows and provider operations still require installation and a real-device batch; no device success is claimed here. See the [validation plan](VALIDATION-PLAN-v1.1.0.md).

[English user guide](USER_GUIDE.md) · [한국어 사용 설명서](USER_GUIDE.ko.md)

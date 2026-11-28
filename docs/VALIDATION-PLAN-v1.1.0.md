# FilePocket v1.1.0 / build47 validation plan

This is a planned device batch, not completed device validation. Use only isolated test files, not existing user data.

- Shared local copy/move queue in both directions; queue replacement, cross-pane cancellation and double-paste protection.
- Copy/move file contents and nested folders; verify hashes and source retention/deletion semantics.
- Stationary long press opens actions; ordinary tap opens and checkbox selects. Vertical scrolling remains usable.
- Cross-pane drag into a folder row/card versus current-folder list background; verify exact destination and unchanged navigation.
- Selected group versus unselected item drag; invalid toolbar/sidebar/outside drops do nothing.
- Destination-edge scrolling, then drop into the intended folder after scrolling; verify no stale folder target.
- Duplicate-name and self/descendant-folder rejection; no overwriting of existing fixture contents.
- Local-to-WebDAV file upload into a visible remote child folder without replacing the current pane's listing with that child's contents.
- WebDAV-to-local download into a visible local child folder; unsupported remote folder and remote-to-remote drops rejected.
- Light/dark themes, list/thumbnail modes, pane collapse/restore and narrow-window shared queue.

Build and unit checks are reported separately. No current-device drag success is claimed before installation and a continuous hold-and-drag test. Other Android/OEM devices are outside this batch.

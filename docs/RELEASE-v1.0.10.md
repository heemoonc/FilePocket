# FilePocket v1.0.10

**Version name:** 1.0.10 · **versionCode:** 44 · **Package:** com.filepocket.app

- Keep sidebar destination text and icon colors stable while a local/WebDAV operation temporarily locks navigation. Previously, unselected destinations changed to 38% opacity and back as each operation started and finished, creating a sidebar flash.
- Keep existing disabled interaction and accessibility semantics during the lock; announce that navigation becomes available after completion. The pane’s existing progress feedback indicates the operation.
- Keep selected destination colors, sidebar geometry, collapse behavior and operation guards unchanged. This also covers the sidebar shown in a narrow-window navigation dialog.

This fixes an app-owned sidebar opacity change. Android’s external-app chooser and task/window transitions are unchanged. On the current installed version, image clicks reached the Android chooser, but rapid operations were too short for the sampled accessibility snapshots to capture an intermediate visual state. Build44 needs installation for actual before/during/after pixel verification; automated tests and source inspection do not prove the visual issue is fully resolved.

Release build, existing unit tests and Android lint are checked before publishing. Full theme/window/accessibility coverage remains a device validation task.

[English user guide](USER_GUIDE.md) · [한국어 사용 설명서](USER_GUIDE.ko.md)

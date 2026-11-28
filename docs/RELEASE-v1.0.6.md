# FilePocket v1.0.6

**Version name:** 1.0.6 · **versionCode:** 40 · **Package:** com.filepocket.app

- Listen for Android media mount/unmount, eject, removal and related state broadcasts while the app is open. Coalesce event bursts and recheck after mount metadata settles.
- Refresh both local panes, sidebar/Home storage destinations and open local/remote ZIP destination pickers without manually leaving the app.
- Hide unavailable external-storage SAF destinations while retaining their stored permissions for reconnection.
- Return an idle pane viewing a removed volume to Home and clear its stale selection/history. In-progress tasks retain their existing error/cleanup handling and reconcile storage when finished.
- Clear a clipboard whose source volume disappears. Return an open destination picker to its storage overview if its destination is removed; keep unrelated local folders and WebDAV connections unchanged.

Release build, unit tests and lint are checked before publishing. New unit tests cover stale SAF mount IDs, native volume removal, destination-picker removal and insertion. These simulate state changes and do not verify physical USB events. Actual attachment/detachment, background return, transfers and OEM broadcast behavior require installation and device testing.

[English user guide](USER_GUIDE.md) · [한국어 사용 설명서](USER_GUIDE.ko.md)

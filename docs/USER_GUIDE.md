# FilePocket user guide

[Back to README](../README.md) · [한국어](USER_GUIDE.ko.md)

[Screenshots and quick start](../README.md#screenshots). The captures use sample files on build48; this guide also describes the newer build50 streaming feature.

## 1. Install and update

Download the APK from [GitHub Releases](https://github.com/heemoonc/FilePocket/releases/latest), open it, and confirm installation in Android. Allow installation from your download app when Android asks. Official v1.0.0 and newer APKs share a signing key. Earlier development APKs use a different key; they cannot be updated in place with official releases.

To check a downloaded update from FilePocket, open **Settings → Updates → Choose update APK**. The app checks the package ID, signing certificate and newer version before handing installation to Android. Updates are manual. Installation permission and final approval belong to the Android system.

When a USB storage device is attached, Android can offer FilePocket as an app to open. Choose it and, if desired, select **Always open** in the system dialog. If a different app already opens automatically, clear that app’s USB/default launch preference in Android settings first; exact wording varies by device. FilePocket opens Home with available storage destinations and does not change defaults itself. USB launch permission is separate from filesystem access.

USB/external-storage mount changes automatically refresh the storage list while the app is open. An idle pane viewing a removed volume returns to Home; saved permissions and favorites are retained for reconnection. Unplugging during writes can cause failures or incomplete data—finish operations before removing a drive.

## 2. Choose language and appearance

By default, first launch uses Korean if the primary device language is Korean, and English otherwise. Use the gear at the bottom of the sidebar, then **Language / 한국어** to select **Use device language**, **English** or **한국어**. An explicit choice overrides the device setting and persists. Select Use device language to return to automatic selection. Switching language preserves open files and pane locations; filenames and content stay unchanged.

In **Settings → Appearance**, choose Light, Dark or System default. Appearance applies immediately and is saved independently of language.

## 3. Access storage

Select **Home** or **Storage**, then **Internal storage**. If access is missing, choose **Allow all files access** and confirm on the Android settings screen. On older Android versions, allow the requested storage permissions.

Alternatively, choose **Connect additional storage** and select a folder in Android's document picker. This grants access to that folder and its children without broad storage access. Extra document providers may be available here. Manage grants in **Settings → Permissions**. Revoking a grant does not delete files.

All files access covers shared storage, not other apps' private data or every protected Android directory. An unavailable location may require a new grant or a connected storage device.

## 4. Navigate and use panes

**Home** is the first sidebar destination in both expanded and icon-only layouts. A pane at Home is titled **Home** and groups **Storage**, **WebDAV** and **Favorites**, separated by section dividers. Tap a destination to open it in that same pane. Storage includes available internal and USB/external locations; WebDAV includes saved profiles and an unsaved current connection when available. Empty groups show a short hint. Folder access and new WebDAV connection actions are placed within their related groups.

Tap a folder to open it. The toolbar provides Back, Forward, Parent folder and Search. Breadcrumbs let you jump to an ancestor; an overflow entry exposes ancestors that do not fit.

At a window width of at least 900 dp, two panes are visible. Tap within either pane to activate it; sidebar navigation targets the active pane. The active pane has an accent border when both panes are visible. A single visible pane has no accent border.

Use the divider controls to collapse a pane. Restore it using the toolbar button on the corresponding side. On narrower, split-screen or floating windows, use the pane-switch controls to reach the other pane. Widening the window restores the two-pane layout when space permits.

The sidebar can shrink to icons; shortcuts remain available. Favorites are shortcuts, not separate copies of files. The sidebar × asks for confirmation before removing a favorite; Cancel, Back or dismissing the dialog keeps it. Removing a favorite does not delete its files or folder. Choose **Bookmark current folder** from the file menu to add one. Saved WebDAV profiles store server connection details rather than local-folder permissions.

## 5. Search, filter and sort

- **Search** searches names in the current folder; it is not a recursive whole-storage search.
- **Filter** limits the current list to photos, videos, music, documents, APKs or other files.
- **Sort** chooses Name, Modified or Size, then Ascending or Descending. Folders stay first in both directions.
- **View mode** switches between List and Large icons / Thumbnails. Unsupported or damaged images show a file icon.
- **Settings → File display** controls dot-prefixed hidden items. Existing selections remain selected when hidden.

Each pane keeps its own navigation, query and sorting state.

### Shared copy queue and drag-and-drop

Both local panes share one copy/move queue. Copy or Move from a selection or a file menu, open the destination in either pane, then choose **Paste here**. The queue shows the count and first filename in both panes. Cancel in either pane clears it. Capturing a batch no longer opens a blocking instruction dialog. An active paste cannot be claimed by the second pane or replaced by another batch.

With both panes visible, **hold a file/folder, then drag it into the opposite pane**. Drop onto a **folder row or folder thumbnail** to copy inside that folder without opening it. Drop onto the list background or a regular file to propose copying into the currently open folder. The destination folder is outlined and named; the opposite pane also displays the item count and whether the drop is allowed. Hold near the destination list's top/bottom edge to scroll it. Toolbar and sidebar areas do not accept drops.

After a valid drop, **Confirm copy** shows the item count, up to three filenames, source location and exact destination. Only **Copy** starts the local copy, upload or download. **Cancel**, Back or dismissing the dialog performs no transfer and leaves the shared copy queue unchanged. If the destination pane, folder or server session changes before confirmation, Copy is disabled; check the panes and drag again. Recreating the app screen dismisses an unconfirmed drop instead of starting it automatically.

Dragging an already selected item copies the selected group; dragging an unselected item copies just that item. Dropping outside the destination list cancels the drag. A stationary long press opens the item's action menu; checkboxes remain the explicit selection control. Dragging always **copies**, preserving originals. Use Move and the shared queue or **Move to other pane** for an explicit move.

Local-to-local drag supports files and folders, including accessible USB storage. Local-to-WebDAV uploads files; WebDAV-to-local downloads files. Both directions can target a visible folder. WebDAV folder transfers and WebDAV-to-WebDAV transfers are unsupported. The shared copy/move queue currently contains local items and pastes into local folders; WebDAV transfers use drag or the upload/download buttons. Duplicate-name and self/descendant-folder safeguards still apply. Two panes must be visible for cross-pane drag; the shared queue also works when switching panes in a narrow window.

## 6. Manage files

Use the checkbox to the left of an item or long-press to select it. Use **Select all** or **Clear selection** as needed. The item's overflow menu exposes relevant actions and Properties.

Choose **Copy** or **Move**, navigate to the destination and choose **Paste here**. With two local panes, use **Copy to other pane** or **Move to other pane**. Move requires permission to delete the source. The destination must support creating items. If the destination already contains the name, **Save with a different name?** proposes the first available `name(n).extension` (for example, `report(1).txt`). Edit the suggested name if needed, then choose **Save**. This applies to local copy/move/paste and WebDAV uploads/downloads. Existing items are kept. Cancel, Back or dismissing the dialog stops the remaining batch; previously completed items remain. The destination is checked again after confirmation.

Use the file menu for **New folder** and **Bookmark current folder**. Rename and delete are available when the storage provider permits them. Deletion requires confirmation and does not use a trash folder. Properties shows provider capabilities; some providers do not support every operation.

Keep the app open during file transfers. If an operation partly completes, read the result and check both source and destination before retrying.

## 7. Connect to WebDAV

1. Select **New WebDAV connection** on Home or **New connection** in the WebDAV pane menu. The sidebar lists existing connections without an add button.
2. Enter a connection name and final **HTTPS address**, including the desired start path. Use your server's real address; query strings and fragments are unsupported.
3. Enter a port when needed. A separate port overrides the port in the address. If blank, the address port or HTTPS default 443 is used.
4. Enter username and password in their own fields. Leave username blank for anonymous access.
5. Optionally enable **Save connection** and **Save password on this device**.
6. **Test connection** reports success or failure without navigating or saving. Choose **Save and connect** or **Connect** to open the folder.

Use **Saved connections** to open, edit or remove a profile. Removing a profile does not remove server files. If the password was not saved, enter it again when connecting.

The app verifies HTTPS certificates and does not provide a bypass for untrusted certificates. Authentication, authorization, missing paths, timeouts and server errors are shown separately.

Tap any remote file to open it. TXT/MD and ZIP use the built-in viewers. Audio and video stream to an installed compatible player through a read-only seekable URI; other formats download a temporary copy and use an installed viewer. The file menu also offers **Open in another app** for every remote file. A compatible app is required; the app reports when no handler exists. The other app receives a read-only file URI, not the WebDAV address or credentials. Editing that copy does not upload changes to the server.

Audio/video streaming requests only the needed byte ranges over the authenticated HTTPS connection. It does not download the entire file to disk and has no 256 MiB file limit. The player can seek forward/backward; common WMV, AVI, MP4, MKV, MP3 and FLAC types are recognized. Codec support depends on the chosen player. The WebDAV server must support HTTP byte ranges with a valid total length. If it cannot, download the file to ordinary storage and open that copy. Streaming requires the network and the FilePocket process; after force-stop or process loss, reopen the file. No WebDAV URL or credentials are sent to the player. Up to eight open read descriptors use one 256 KiB block each; inactive session links expire after one hour. These resource bounds are not file-size limits.

Non-media external opening retains the 256 MiB per-file limit, a shared 512 MiB temporary-cache budget and pruning of copies older than 24 hours on the next open. Failed/cancelled copies are removed. Larger non-media files or a full temporary cache require downloading to normal storage first.

The first WebDAV breadcrumb shows the saved connection name (for example, `Work files > Music > Album`) instead of “Start location”. An unnamed temporary connection uses its server host.

## 8. Transfer WebDAV files

Open a destination local folder in the other pane. Select remote files and choose **Download selected files to other pane**, or Download from a file's menu. To upload, select local files with a connected WebDAV pane on the other side and choose **Upload selected files to WebDAV**.

Folder transfers and remote rename, move and delete are not supported. Creating a remote folder is supported. Cancelling an upload may leave a partial server file; refresh and inspect the remote destination. Concurrent uploads with the same name depend on server support even though existing names are checked first.

## 9. Read TXT and Markdown

Tap a `.txt`, `.md` or `.markdown` file to open the built-in reader. Markdown files offer **Text** and **Markdown** modes. The former shows the original source; the latter renders supported headings, lists, quotes, code, links and tables.

Use **Text − / Text +** for font size and the encoding menu for Auto, UTF-8, EUC-KR, UTF-16LE or UTF-16BE. **Open with another app** is available for local documents. The built-in reader is read-only and supports files up to 2 MiB. HTML is not executed and remote images are not fetched automatically.

## 10. Browse and extract ZIP

Tap a `.zip` file to see a popup listing its contents. Tap folders to browse and use the parent control to go up. Choose **Extract**, then **Extract here** for the offered local destination, or **Choose another location** to open FilePocket’s internal folder picker. Browse available storage and existing folder grants, then press **Select this folder**. Read-only folders cannot be selected; cancelling does not extract files. Only **Connect additional storage** requests new access through Android’s system screen. For remote ZIPs, first open a local destination in the other pane or choose another location.

The entire archive is extracted into a newly created folder. An existing folder name receives a number; existing files are not overwritten. A progress dialog offers cancellation. Failed/cancelled extraction cleans up its new incomplete folder when possible; read the reported folder name if cleanup fails.

Limits: archive 256 MiB; 20,000 entries including intermediate directories; each extracted file 512 MiB; total extracted content 1 GiB, plus path and metadata limits. Unsafe paths, path collisions, unsupported compression and damaged entries are rejected. Encrypted ZIP, selected extraction, opening files inside ZIP, 7z and RAR are not supported.

## 11. Settings and troubleshooting

**Settings** also includes storage/connection summaries, permission management, update verification, offline third-party license texts and app information. Open this guide from **About → User guide**; the link opens the Korean manual when the app uses Korean.

- Missing access: open Permissions and confirm the relevant Android grant.
- WebDAV test fails: verify the final HTTPS URL, path, port, account and certificate.
- Text looks wrong: change encoding. A binary file cannot be made readable by translation.
- Cannot update: ensure the APK is newer and uses the same signing certificate.
- Operation partly completed: inspect the reported destination before retrying.

Validation details and remaining device-testing limits are listed in the [README](../README.md) and release notes.

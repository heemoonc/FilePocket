# FilePocket user guide

[Back to README](../README.md) · [한국어](USER_GUIDE.ko.md)

[Screenshots and quick start](../README.md#screenshots). The captures show installed v1.3.9 / build61 with public sample files; the narrow portrait capture is a tablet window, not a physical-phone test.

## 1. Install and update

Download the APK from [GitHub Releases](https://github.com/heemoonc/FilePocket/releases/latest), open it, and confirm installation in Android. Official v1.0.0 and newer APKs share a signing key. Earlier development APKs use a different key and cannot be updated in place with official releases. Uninstalling removes app data.

Open **Settings → Updates → Check for updates** to compare the installed build code with the latest public release. The result distinguishes **An update is available**, **You are up to date**, and **This build is newer than the public release**. Network errors, request limits and invalid release files are shown separately with **Check again**. The app queries GitHub only when you tap the button; it does not automatically download or install updates.

For a newer public build, choose **Download update**, download in the browser, then choose **Install downloaded APK**. FilePocket verifies the package ID, official signing certificate and newer build code before handing the APK to Android for your confirmation. **What's new** opens the checked release; **All releases** opens the release list. Installation permission and final approval remain in the Android system screen.

## 2. Choose language and appearance

By default, first launch uses Korean if the primary device language is Korean, and English otherwise. Use the gear at the bottom of the sidebar, then **Language / 한국어** to select **Use device language**, **English** or **한국어**. An explicit choice overrides the device setting and persists. Select Use device language to return to automatic selection. Switching language preserves open files and pane locations; filenames and content stay unchanged.

In **Settings → Appearance**, choose Light, Dark or System default. Appearance applies immediately and is saved independently of language.

## 3. Access storage

Select **Home** or **Storage**, then **Internal storage**. If access is missing, choose **Allow all files access** and confirm on the Android settings screen. On older Android versions, allow the requested storage permissions.

Alternatively, tap **+** beside the **Storage** heading and select a folder in Android's document picker. This grants access to that folder and its children without broad storage access. Extra document providers may be available here. Manage grants in **Settings → Permissions**. Revoking a grant does not delete files.

All files access covers shared storage, not other apps' private data or every protected Android directory. An unavailable location may require a new grant or a connected storage device.

## 4. Navigate and use panes

**Home** is the first sidebar destination in both expanded and icon-only layouts. A pane at Home is titled **Home** and groups **Storage**, **Network** and **Favorites**, separated by section dividers. Tap a destination to open it in that same pane. Storage includes available internal and USB/external locations; Network currently includes saved WebDAV profiles and an unsaved current connection when available. Empty groups show a short hint. Folder access and new WebDAV connection actions are placed within their related groups.

**Storage** also includes **Images**, **Videos** and **New files** collections using Android's shared-storage index. New files includes files added to the index within the last 7 days; the list initially sorts by modification time, newest first. These collections require all files access and may omit files Android has not indexed. They are virtual lists, so create folders and paste into a real storage folder instead. File actions use the original file; **Open containing folder** takes you to its real location. FTP and other network protocols are not implemented yet.

Tap a folder to open it. Folder navigation uses a small toolbar progress line only if loading takes longer than 180 ms; it does not open a modal progress dialog. Copy, move and delete keep their operation progress UI. The toolbar provides Back, Forward, Parent folder and Search. Breadcrumbs let you jump to an ancestor; an overflow entry exposes ancestors that do not fit.

At a window width of at least 900 dp, two panes are visible. Tap within either pane to activate it; sidebar navigation targets the active pane. The active pane has an accent border when both panes are visible. A single visible pane has no accent border.

Use the divider controls to collapse a pane. Restore it using the toolbar button on the corresponding side. On narrower, split-screen or floating windows, use the pane-switch controls to reach the other pane. Widening the window restores the two-pane layout when space permits.

The sidebar can shrink to icons; shortcuts remain available. Tap the expanded logo/app title or collapse icon to shrink it, and tap the compact logo to expand. The logo position is shared between both states. Expanded menu gaps and the settings footer are compact while keeping 48 dp touch targets. Favorites are shortcuts, not separate copies of files. The sidebar × asks for confirmation before removing a favorite; Cancel, Back or dismissing the dialog keeps it. Removing a favorite does not delete its files or folder. Choose **Bookmark current folder** from the file menu to add one. Saved WebDAV profiles store server connection details rather than local-folder permissions.

## 5. Search, filter and sort

- **Search** searches names in the current folder; it is not a recursive whole-storage search.
- **Filter** limits the current list to photos, videos, music, documents, APKs or other files.
- **Sort** chooses Name, Modified or Size, then Ascending or Descending. Folders stay first in both directions.
- **View mode** advances with each tap: List → Large icons / Thumbnails → Details → List. Details aligns name, size and modification time in columns in wide panes, and wraps metadata below the name in narrow panes. The button icon and tooltip describe the next view. Unsupported or damaged images show a file icon.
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

1. Tap **+** beside **Network** on Home or in the sidebar, or choose **New connection** in the WebDAV pane menu. In the compact sidebar, open **Network** and choose **New network connection**.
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


## File type icons

File icons combine a muted category drawing with the actual extension (for example XLSX, PPTX, PDF, JPG or MP4). List and Details views use 40dp icons; Grid uses a larger fallback icon. Photo previews retain their original colors and show an extension badge. Local APKs show their own icon when Android can read it; otherwise an Android symbol is displayed. WebDAV and ZIP entries use the category fallback without downloading or extracting APKs just to obtain an icon.


## Automatic and manual refresh

Each pane has a Refresh icon in its top toolbar. Refresh preserves the current folder, search, filter, sort, surviving selections and scroll state. Local folders listen for filesystem and Android index changes while the app is visible; a lightweight directory timestamp check runs every 2 seconds with a full fallback every 30 seconds. SAF folders and indexed collections also recheck every 10 seconds because provider notifications may be missing. WebDAV rechecks every 30 seconds while the app is visible. Returning to the app refreshes the current lists. Changes received during a file operation are processed afterward. Automatic failures retain the existing list; manual refresh reports errors.


## Remembered layout and sort

Each pane remembers its view mode (List, Grid or Details), sort field and sort direction across app restarts. The active pane and manually collapsed pane are restored as well. Without saved preferences, sorting defaults to modified date, newest first; folders still appear first. An explicit saved sort choice takes priority over the default. Adaptive hiding caused by a narrow window does not overwrite the manually saved pane layout.


## SVG and small image previews

Local and SAF image files now show thumbnails in List and Details as well as Grid. SVG is rendered natively with AndroidSVG 1.4; scripts and external image/font/CSS resources are not loaded. Transparent images have a checkerboard backdrop, and an extension badge identifies the format. Previews retain the aspect ratio and are decoded in the background with a bounded memory cache. Unreadable or overly complex previews fall back to the category icon. SVG filters and animation are outside the static renderer’s supported feature set; see the [AndroidSVG feature reference](https://bigbadaboom.github.io/androidsvg/).

### View button and narrow grids

The view button depicts the **current** view. On phones and windows narrower than 600 dp, tap to switch List ↔ Large icons / Thumbnails. Wider windows cycle List → Large icons / Thumbnails → Details → List. A saved Details choice displays as List in a narrow window and returns to Details when widened, unless you explicitly change the view. Long-press for the current view and next action. Grid shows two columns from 212 dp of available pane content (after sidebar and gutters); unusually narrow windows retain one column so selection and menu controls do not overlap. Wider panes add columns. The top file menu stays at the right of the navigation row.

In grid view, the checkbox and item menu overlay the upper-left and upper-right corners of the thumbnail area. The checkbox has a 16 dp visual with a filled interior and no outer background; the 14 dp menu dots have no background tile. A fine dark outline preserves visibility on bright photos. Both visuals sit 4 dp from the top and side edges. Each retains an independent 48 dp touch target; the extension badge stays at the bottom right. Selecting an item or opening its menu does not open the file.

### Phone gallery layout (v1.3.16)

For windows narrower than 600 dp, tap the top-left navigation menu to open Storage, Network, Favorites, Settings and pane **1 / 2** switching. Tap outside the drawer or use Android Back to close it. The current folder title and right-aligned file menu remain at the top; navigation actions that do not fit are available in that menu.

The compact count/tools row has filter, sort/direction, current-view and select-all controls. Grid uses up to three columns with square raster previews cropped to fill; this changes the preview only. Open a file to see its original content. SVG previews keep their complete aspect ratio. Filename and size appear on one line each; use the item menu for detailed metadata. Extremely narrow windows reduce columns to retain independent 48 dp controls. Wider tablet windows retain the sidebar and dual-pane layout.

### Pane switching (v1.3.18)

Expanded navigation shows Pane 1 and Pane 2 side by side. Tap a button to choose the destination pane; the drawer stays open so you can choose a storage location next. The active pane is highlighted and exposed as selected to accessibility services. Each button has a minimum 48 dp touch height. The compact rail keeps vertical numeric buttons.

### Network protocols and cloud-provider folders

The new connection form includes SMB 2/3, FTP, explicit/implicit FTPS and SFTP alongside HTTPS WebDAV. Google Drive, OneDrive and Dropbox folders can be connected through an installed Android document provider when available; direct FilePocket OAuth login is not implemented yet. See [connection types, limitations and cloud app registration](NETWORK-CONNECTIONS.md).

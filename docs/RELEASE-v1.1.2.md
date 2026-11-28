# FilePocket v1.1.2

**Version name:** 1.1.2 · **versionCode:** 49 · **Package:** com.filepocket.app

When a copy, move, paste, WebDAV upload or WebDAV download finds an existing name, **Save with a different name?** offers an editable name such as `report(1).txt`. It chooses the first free positive number, preserves the extension, treats names case-insensitively and handles folder names without splitting at a dot. Already numbered names do not accumulate suffixes.

Only **Save** resumes the waiting transfer. Invalid or already occupied names show an inline error. Cancel, Back or dismissal stops the remaining transfer batch; existing destination items, originals of uncompleted transfers and previously completed items are kept. Local folders are copied into a separate numbered folder rather than merged into an existing folder.

The destination is read again after confirmation. If another item took the proposed name while the dialog was open, another name is proposed. Existing local creation checks and conditional WebDAV writes remain in place; a concurrent server-side conflict can still stop the transfer rather than overwrite an existing file. This does not add remote rename, remote move or WebDAV folder transfer.

English and Korean interface text and user guides are updated. Build, automated checks and current-device verification are recorded separately in [validation notes](VALIDATION-v1.1.2.md).

[English user guide](USER_GUIDE.md) · [한국어 사용 설명서](USER_GUIDE.ko.md)

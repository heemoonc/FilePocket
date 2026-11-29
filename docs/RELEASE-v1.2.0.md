# FilePocket v1.2.0

**Version name:** 1.2.0 · **versionCode:** 50 · **Package:** com.filepocket.app

WebDAV video and audio now open as **seekable streams in an installed compatible player**. Instead of fully downloading the media to the temporary cache, FilePocket serves the requested byte ranges through Android's read-only proxy file descriptor API. Media streaming has no 256 MiB file-size limit. Common WMV, AVI, MP4, MKV, MP3, M4A, FLAC and other media types are recognized independently of platform MIME mappings.

The player receives an opaque, temporary content URI, MIME type, display name and length. The HTTPS address, username and password remain inside FilePocket. Requests stay within the connected WebDAV root and redirects are not followed. Byte ranges, total length and available validators are checked before returning data; an invalid/changed response fails rather than mixing file versions. Each open descriptor caches at most one 256 KiB block. Up to eight descriptors and sixteen memory-only sessions are allowed; unused session links expire after an hour. An already open descriptor is retained while being read.

Streaming requires server byte-range support with a known total length, network availability and a player supporting the media codec. If the server cannot provide ranges, download the file to regular storage and open the downloaded copy. Non-media external opening and built-in TXT/MD/ZIP viewers retain their existing limits. After FilePocket is force-stopped or its process is lost, reopen the media file.

The first WebDAV breadcrumb now uses the saved **connection name**, with the entered connection name or server host as fallback, instead of “Start location”.

See [validation notes](VALIDATION-v1.2.0.md) for separate automated and installed-device status. [English guide](USER_GUIDE.md) · [한국어 설명서](USER_GUIDE.ko.md)

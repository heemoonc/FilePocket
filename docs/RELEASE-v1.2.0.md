# FilePocket v1.2.0

**Version name:** 1.2.0 · **versionCode:** 50 · **Package:** com.filepocket.app

WebDAV video and audio now open as **seekable streams in an installed compatible player**. Instead of fully downloading the media to the temporary cache, FilePocket serves the requested byte ranges through Android's read-only proxy file descriptor API. Media streaming has no 256 MiB file-size limit. Common WMV, AVI, MP4, MKV, MP3, M4A, FLAC and other media types are recognized independently of platform MIME mappings.

The player receives an opaque, temporary content URI, MIME type, display name and length. The HTTPS address, username and password remain inside FilePocket. Requests stay within the connected WebDAV root and redirects are not followed. Byte ranges, total length and available validators are checked before returning data; an invalid/changed response fails rather than mixing file versions. Each open descriptor caches at most one 256 KiB block. Up to eight descriptors and sixteen memory-only sessions are allowed; unused session links expire after an hour. An already open descriptor is retained while being read.

Streaming requires server byte-range support with a known total length, network availability and a player supporting the media codec. If the server cannot provide ranges, download the file to regular storage and open the downloaded copy. Non-media external opening and built-in TXT/MD/ZIP viewers retain their existing limits. After FilePocket is force-stopped or its process is lost, reopen the media file.

The first WebDAV breadcrumb now uses the saved **connection name**, with the entered connection name or server host as fallback, instead of “Start location”.

See [validation notes](https://github.com/heemoonc/FilePocket/blob/main/docs/VALIDATION-v1.2.0.md) for separate automated and installed-device status. [English guide](https://github.com/heemoonc/FilePocket/blob/main/docs/USER_GUIDE.md) · [한국어 설명서](https://github.com/heemoonc/FilePocket/blob/main/docs/USER_GUIDE.ko.md)

## Screenshots and guides

[English overview and screenshots](https://github.com/heemoonc/FilePocket#screenshots) · [한국어 안내와 화면 캡처](https://github.com/heemoonc/FilePocket/blob/main/README.ko.md#화면-캡처)

<p>
<img src="https://raw.githubusercontent.com/heemoonc/FilePocket/main/docs/images/phone-shaped-window-ko.png" width="240" alt="Phone-shaped narrow FilePocket window, one pane" />
<img src="https://raw.githubusercontent.com/heemoonc/FilePocket/main/docs/images/tablet-two-pane-en.jpg" width="620" alt="FilePocket tablet interface with two panes and a shared copy queue" />
</p>

The approximately 9:16 portrait image is an actual narrow tablet window cropped to its bounds, not a physical-phone test. The two-pane tablet capture is retained.

These representative interface captures use sample files on v1.1.1 / build48, not build50 streaming verification. The overview also includes Markdown, ZIP and dark settings captures. The red control overlay belongs to the capture tool.

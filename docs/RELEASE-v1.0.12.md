# FilePocket v1.0.12

**Version name:** 1.0.12 · **versionCode:** 46 · **Package:** com.filepocket.app

- Keep both pane-collapse buttons at the same themed color during temporary local/WebDAV operation locks. In particular, the lower control no longer transitions to the default disabled-gray tint when the second pane loads a file.
- Preserve the 48 dp touch area, button position, accessibility label and disabled semantics. Busy panes still cannot be collapsed; restoring a hidden pane is unchanged.
- Apply this scoped change to both themes through semantic colors.

Release build succeeded; 167 unit tests passed; lint reported 0 errors (33 warnings and 5 informational findings). These checks do not prove visual stability. Build46 must be installed for before/during/after PDF-load comparison of both collapse controls in light and dark themes, and collapse/restore behavior checks. The preceding [build45 device report](VALIDATION-v1.0.11.md) covers checkbox/sidebar behavior only.

[English user guide](USER_GUIDE.md) · [한국어 사용 설명서](USER_GUIDE.ko.md)

Subsequent [current-tablet validation](VALIDATION-v1.0.12.md) confirmed stable lower-button appearance during a second-pane PDF open in light/dark themes and working collapse/restore for both panes. See that report for the scope and untested cases.

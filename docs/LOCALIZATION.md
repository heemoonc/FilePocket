# Localization maintenance

FilePocket defaults to the primary device language: Korean for `ko`, English otherwise. Settings offers Use device language, English and Korean. Explicit saved choices override the device language; automatic mode removes the saved override. Read the system resource configuration rather than `Locale.getDefault()`, which the app itself updates. The saved language is applied to the activity configuration before composing the UI, and to the app-owned text catalog used by background operations. Android's launcher label remains the FilePocket brand name.

`AppText.kt` contains app-owned Korean message keys and their English translations. `appText(key, arguments...)` formats the selected language. Numbered arguments allow different word order without replacing text inside file names or other supplied values. A cached matcher processes only the template; argument contents are inserted literally.

Always translate labels and message templates at their source. Never send arbitrary document text, filenames, server/profile names, passwords or license texts through the catalog. File categories, dialog routing and the Auto encoding sentinel retain their existing internal keys so changing language cannot invalidate navigation or pending state. Translate those identifiers only when presenting them. Primary volume identity is determined by its path, not its localized label.

Enum label properties must be computed from the current language instead of caching a translated value during enum initialization. Do not change saved preference keys or user data when translating a screen.

Run `testReleaseUnitTest` and `lintRelease` after changes. `AppTextTest` checks automatic device-language resolution and explicit overrides, translation argument parity, literal insertion, language-independent content/classification and current-language enum labels. Legacy error tests explicitly select Korean, and English errors are checked separately. Check both languages on-device, especially narrow windows, wrapping controls, accessibility labels and changing language with an open viewer.

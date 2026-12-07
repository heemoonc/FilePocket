# FilePocket v1.3.11

**Version name:** 1.3.11 · **versionCode:** 63 · **Package:** com.filepocket.app

This release includes the build62 phone toolbar correction and the build63 update-screen redesign.

- **One-row phone navigation:** toolbar actions no longer wrap onto a second row. The overflow menu is reserved first; lower-priority actions move into it when necessary. Full 48 dp touch targets are retained. Wide panes show all navigation actions, and collapsed-pane restore space is accounted for.
- **Check for updates inside FilePocket:** Settings → Updates compares the installed build with the latest public GitHub release. It distinguishes an available update, up-to-date installation, an installation newer than the public release, no release, and network/API/metadata failures.
- **Clear next steps:** Download update appears only for a newer public build. What's new opens the checked release; All releases is a secondary link. Download the APK in the browser and choose Install downloaded APK for the existing package/signature/version checks and Android installation approval.
- **Explicit network action:** checks run only when tapped. No account login, automatic polling, automatic download or silent installation was added. Requests have time/size bounds and stop when the settings dialog is closed.
- English and Korean guidance updated.

## Download and validation

[FilePocket-v1.3.11-build63.apk](https://github.com/heemoonc/FilePocket/releases/download/v1.3.11/FilePocket-v1.3.11-build63.apk)

**253 JVM tests passed; lint: 0 errors, 39 warnings, 4 informational findings.** The APK uses the official signing certificate and can update earlier official releases. The corrected phone toolbar and update-screen UI require installed-device validation. Existing screenshots show build61 and predate these fixes. [Validation notes](VALIDATION-v1.3.11.md).

APK SHA-256:

```text
aeac09d75fb18308922d64d3e96965790330be4df44926217ba340bbbda80758
```

[English guide](USER_GUIDE.md) · [한국어 사용 설명서](USER_GUIDE.ko.md)

## 한국어

폰에서 상단 메뉴가 두 줄이 되는 문제를 수정했습니다. 버튼을 작게 줄이는 대신 공간이 부족한 동작을 ⋮ 메뉴로 옮기며, 넓은 창에서는 기존 버튼을 모두 표시합니다.

설정 → 업데이트에서 설치 버전과 공개 최신 버전을 비교합니다. 새 버전·최신 버전·공개판보다 새로운 빌드·연결 및 조회 실패를 구분합니다. 새 버전이 있을 때만 다운로드를 제공하며, 전체 릴리스 보기와 다운로드한 APK로 설치는 별도 동작으로 구분했습니다. 자동 다운로드나 무인 설치는 하지 않습니다.

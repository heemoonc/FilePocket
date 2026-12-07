# FilePocket v1.3.9

**Version name:** 1.3.9 · **versionCode:** 61 · **Package:** com.filepocket.app

This release collects the file browsing and interface improvements since v1.2.0 / build50.

- Storage (+), Network (+) and Favorites in Home and navigation. Images, Videos and New files appear under Storage. FTP and other protocols remain future work; Network currently supports HTTPS WebDAV.
- View button cycles List → Large icons / Thumbnails → Details without a mode dialog.
- Saved per-pane sorting and view preferences, active pane and collapsed pane state. Initial sorting is modification date, descending.
- Foreground automatic refresh and manual toolbar refresh for local and WebDAV browsing. Local folder navigation avoids repeated storage enumeration and shows delayed inline progress instead of a folder-opening dialog.
- Clearer category icons with extension labels, APK app icons with an Android fallback, and brighter butter-yellow folders.
- Raster and SVG thumbnails in local/SAF list, grid and details views. Static SVG rendering stays local; external references are not loaded. Unsupported or damaged previews fall back to the file icon.
- Sidebar logo stays aligned when expanded or collapsed. Tap the logo/app name to collapse and the compact logo to expand.
- Reduced expanded navigation spacing and settings footer height. Standard configuration with four storage entries, one network profile and three favorites fits in 688 dp; additional items and larger text remain scrollable.

## Download and validation

[FilePocket-v1.3.9-build61.apk](https://github.com/heemoonc/FilePocket/releases/download/v1.3.9/FilePocket-v1.3.9-build61.apk)

The release APK uses the official signing certificate and can update earlier official releases. **238 JVM unit tests passed; lint: 0 errors, 35 warnings, 4 informational findings.** Current-device UI checks and limits are recorded in [validation notes](VALIDATION-v1.3.9.md).

APK SHA-256:

```text
9062552d557ee12936c62037876646053e754d5d7b1883022c1968e580c06bd2
```

[English guide](USER_GUIDE.md) · [한국어 사용 설명서](USER_GUIDE.ko.md) · [Current screenshots](images/README.md)

## 한국어

저장소·네트워크·즐겨찾기 메뉴, 리스트/썸네일/자세히 순환, 표시 설정 저장, 자동·수동 갱신, 폴더 진입 성능 개선, 확장자별 아이콘과 APK 아이콘, 밝은 노란 폴더, 작은 보기에서도 이미지·SVG 썸네일을 지원합니다. 메뉴 로고 정렬과 로고·제목 터치 접기를 적용하고, 펼친 메뉴 및 설정 영역의 여백을 줄였습니다. 기본 정렬은 수정일 내림차순입니다.

실제 설치된 build61의 태블릿·세로 창·Markdown·ZIP·다크 설정 화면을 새로 촬영했습니다. 세로 창은 실제 폰 실기기 촬영이 아니며, 외부 플레이어·다른 Android 버전의 호환성까지 보증하는 자료는 아닙니다.

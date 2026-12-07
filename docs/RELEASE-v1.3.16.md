# FilePocket v1.3.16

**Version:** 1.3.16 · **versionCode:** 68 · **Package:** com.filepocket.app

- **Phone gallery layout:** below 600 dp window width, a navigation drawer replaces the permanent rail. Storage, Network, Favorites, Settings and pane 1/2 switching remain accessible.
- **Compact header:** current folder title, search/refresh as space allows and right-aligned file menu; count/filter/sort/view/selection fit one row. Other navigation actions remain in the file menu and Android Back preserves history.
- **Three-column previews:** square raster thumbnails crop to fill, with one-line filenames and sizes. Original files are unchanged; SVG previews retain full-image fit. Extremely narrow windows reduce columns so the two 48 dp controls per cell do not overlap.
- **Tablet continuity:** wider windows retain the sidebar and dual panes. English and Korean documentation updated.

[Download FilePocket-v1.3.16-build68.apk](https://github.com/heemoonc/FilePocket/releases/download/v1.3.16/FilePocket-v1.3.16-build68.apk)

261 JVM tests passed; lint: 0 errors, 39 warnings and 4 informational findings. User-approved installation verified on the Android tablet: actual narrow portrait floating window, three columns, drawer open/Back dismissal, pane switching, selection/item menu, view cycling, settings, WebDAV-form navigation, dark/light appearance and resize back to tablet layout. Physical phones and other Android/OEM versions remain unverified. [Validation details](https://github.com/heemoonc/FilePocket/blob/main/docs/VALIDATION-v1.3.16.md).

Official signing key retained. APK SHA-256:

```text
8071e8cdc76645104f29b58666dbd29c46f50a79250d1c7e547b3e5666cb9ec2
```

## 한국어

C 갤러리 시안을 적용했습니다. 폰처럼 좁은 창에서는 고정 사이드바를 서랍 메뉴로 바꾸고, 상단 도구를 한 줄로 모았습니다. 이미지 격자는 최대 3열이며 정사각형 칸을 채우도록 잘라 미리보기하고, 파일명·크기는 각각 한 줄로 표시합니다. 원본은 변경되지 않습니다. 아주 좁은 창은 터치 영역을 유지하도록 열 수를 줄이고 넓은 태블릿의 사이드바와 두 창은 유지합니다.

태블릿의 실제 좁은 세로 창에서 설치 후 서랍·창 전환·3열·체크박스·메뉴·보기 순환·설정·WebDAV 연결 화면의 탐색과 라이트/다크 표시를 확인했습니다. 실제 폰 및 다른 Android 버전의 실행 검증은 별도입니다.

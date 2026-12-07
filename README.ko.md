# 파일포켓 · FilePocket

[English](README.md) · [한국어 사용 설명서](docs/USER_GUIDE.ko.md)

Kotlin과 Jetpack Compose로 만든 Android 파일 관리자입니다. 태블릿의 두 창 탐색, 로컬 파일 작업, HTTPS WebDAV, TXT/Markdown 및 ZIP 내장 보기와 WebDAV 미디어 스트리밍을 제공합니다.

**Android 8.0(API 26) 이상 · v1.3.9 / build61**

[APK 다운로드](https://github.com/heemoonc/FilePocket/releases/latest) · [영문 안내](README.md) · [한국어 사용 설명서](docs/USER_GUIDE.ko.md)

## 화면 캡처

**폰 비율에서는 한 창씩, 태블릿에서는 파일 목록과 SVG 썸네일을 두 창으로 보여줍니다.**

<p>
<a href="docs/images/phone-build61-en.png"><img src="docs/images/phone-build61-en.png" width="240" alt="한 창과 축소 메뉴, 종류별 파일 아이콘을 표시한 세로 창" /></a>
<a href="docs/images/tablet-build61-en.jpg"><img src="docs/images/tablet-build61-en.jpg" width="620" alt="여백을 줄인 사이드바와 파일 목록, SVG 썸네일을 함께 표시한 태블릿 두 창" /></a>
</p>

2026-12-07에 샘플 파일로 촬영한 **v1.3.9 / build61 실제 화면**이며 앱 UI는 영어입니다. 세로 캡처는 태블릿의 실제 좁은 창을 창 영역만 잘라 표시한 **990 × 1767, 약 9:16** 이미지입니다. 실제 폰 기기의 호환성 검증을 뜻하지 않습니다. 좁은 창에서는 **1 / 2** 버튼으로 탐색 창을 전환하고, 넓은 태블릿에서는 두 창을 함께 표시합니다.

| Markdown 내장 보기 | ZIP 내용 확인과 압축 풀기 |
| --- | --- |
| ![제목·목록·표·코드를 표시하는 Markdown 뷰어](docs/images/markdown-build61-en.jpg) | ![폴더와 파일 목록, 압축 풀기 버튼이 있는 ZIP 팝업](docs/images/zip-build61-en.jpg) |

<details>
<summary>다크 테마와 앱 설정</summary>

![화면 테마와 설정 항목을 제공하는 플로팅 설정창](docs/images/settings-build61-en.jpg)

</details>

빨간 휴대폰 제어 버튼은 촬영 도구의 오버레이입니다. [촬영 정보](docs/images/README.md).

## 최근 변경

- **메뉴 밀도 개선:** 저장소(+), 네트워크(+), 즐겨찾기로 구성하고 이미지·동영상·새 파일을 저장소에 배치했습니다. 로고·앱 이름으로 접고 축소 로고로 펼치며, 로고 위치는 동일하게 유지합니다.
- **표시 설정 저장:** 창 배치·활성 창·정렬·보기 모드를 앱을 다시 열어도 유지합니다. 초기 정렬은 수정일 내림차순입니다.
- **파일 미리보기:** 종류별 색상과 확장자, APK 자체 아이콘과 Android 기본 아이콘, 밝은 노란 폴더를 적용했습니다. 로컬·SAF 이미지와 SVG는 리스트·큰 아이콘·자세히 모두 썸네일을 표시합니다.
- **새로고침:** 앱이 보이는 동안 폴더를 자동 갱신하고 도구 모음의 버튼으로 수동 갱신합니다. 내부 폴더 이동 시 불필요한 저장소 재탐색을 줄였습니다.
- **보기 전환:** 버튼을 누를 때마다 리스트 → 큰 아이콘·썸네일 → 자세히 순으로 전환합니다.
- **WebDAV 스트리밍:** 호환 외부 앱에서 전체 다운로드 없이 재생·구간 탐색합니다. 경로에는 저장한 연결 이름을 표시하고, 이름 충돌 시 번호를 붙인 파일명을 제안합니다.

## 설치

[GitHub Releases](https://github.com/heemoonc/FilePocket/releases)에서 `FilePocket-v1.3.9-build61.apk`를 다운로드해 설치합니다. 배포 APK는 디버그 모드를 끈 release 빌드입니다.

v1.0.0은 전용 배포 서명키를 사용합니다. 이전 개발판(build33 이하)과 서명이 달라 덮어설치할 수 없습니다. 개발판 삭제 시 앱 설정과 저장된 연결 정보가 지워질 수 있으므로 필요한 정보를 먼저 기록하세요. 이후 공식 배포판은 같은 서명키로 업데이트합니다.

## 언어

기본값은 **기기 언어 사용**입니다. 기기의 기본 언어가 한국어이면 한국어, 그 외에는 영어로 실행합니다. **설정 → Language / 한국어**에서 기기 언어 사용/English/한국어를 선택합니다. 직접 선택한 언어는 기기 언어보다 우선하며, 기기 언어 사용을 선택하면 자동 선택으로 돌아갑니다. 파일명과 문서 내용은 번역하지 않습니다.

## 빠른 시작

1. **홈 → 내부 저장소**에서 필요한 접근 권한을 허용합니다.
2. 반대편 창에서 대상 폴더를 엽니다. 원본의 **복사**를 누른 뒤 대상 창에서 **여기에 붙여넣기**를 선택합니다. 반대편 폴더에 드래그하면 복사 전 확인창을 표시합니다.
3. 서버는 **홈 → 네트워크 → +**에서 주소를 테스트한 뒤 연결합니다. 이름을 지정해 저장하면 사이드바에서 다시 열 수 있습니다.
4. TXT·MD·ZIP을 누르면 내장 뷰어를, WebDAV 동영상·음악을 누르면 호환되는 스트리밍 재생 앱을 엽니다.

## 주요 기능

- 사이드바 맨 위의 홈, 저장소·네트워크·즐겨찾기로 나눈 홈 바로가기
- 로컬 파일·폴더 탐색, 복사·이동·이름 변경·삭제·새 폴더 생성
- 두 창 탐색, 공유 복사·이동 대기, 반대편 현재/특정 폴더로 드래그 복사와 가장자리 자동 스크롤, 창 접기/복원, 즐겨찾기와 축소 사이드바
- 홈·사이드바: 저장소(+, 이미지·동영상·새 파일), 네트워크(+), 즐겨찾기
- 검색, 종류 필터, 이름/수정일/크기 정렬과 오름차순/내림차순, 리스트/큰 아이콘/자세히(버튼을 누를 때마다 순환)
- HTTPS WebDAV 연결 테스트·저장·연결, 포트 지정, 파일 업로드/다운로드, 새 폴더
- WebDAV 동영상·음악 스트리밍과 구간 탐색, 재생 앱에 계정 정보가 아닌 읽기 전용 URI 전달
- TXT 읽기, MD 텍스트/Markdown 전환, 표·목록·코드·인용 표시, 글자 크기·인코딩 선택
- ZIP 내부 폴더 탐색과 새 폴더로 압축 풀기, 이름 충돌 시 번호 추가, 취소/오류 안내
- 자동·수동 새로고침, 창 배치·정렬·보기 모드 저장
- 리스트·자세히에서도 이미지·SVG 썸네일, 종류별 확장자 아이콘과 APK 자체 아이콘
- 라이트·다크·시스템 테마, 설정·권한·오프라인 라이브러리 라이선스 안내

## 접근 권한과 데이터

공유 저장소 전체 탐색에는 전체 파일 접근 권한을 사용합니다. 시스템 폴더 선택기(SAF)로 허용한 위치도 사용할 수 있습니다. 다른 앱의 비공개 영역과 Android가 제한한 경로에 대한 접근을 보장하지 않습니다.

WebDAV는 사용자가 지정한 HTTPS 서버에 연결합니다. 저장하도록 선택한 비밀번호는 Android Keystore 기반으로 보호합니다. 앱 자체 광고·분석 SDK는 포함하지 않습니다. TXT/MD는 실행 중 메모리에, ZIP 미리보기는 앱의 임시 캐시에 읽습니다. HTML 실행이나 외부 이미지 자동 로딩은 하지 않습니다.

## 현재 범위

- 원격 폴더 전송과 원격 이름 변경·이동·삭제는 지원하지 않습니다.
- TXT/MD는 2 MiB까지 지원하며 전체 CommonMark/GFM 구현은 아닙니다.
- ZIP은 256 MiB, 중간 폴더를 포함한 항목 20,000개, 파일당 해제 크기 512 MiB / 전체 1 GiB까지 지원합니다. 경로/정보량 제한도 적용합니다.
- ZIP 전체 추출만 지원합니다. 압축 내부 파일 직접 열기, 선택 추출, 암호 ZIP, 7z/RAR 및 일부 레거시 파일명 인코딩은 지원하지 않습니다.
- 실패/취소 시 새로 만든 미완성 폴더를 정리합니다. 저장소 제공자 오류로 정리하지 못하면 남을 수 있는 폴더 이름을 알립니다.
- 스트리밍에는 서버의 HTTP 구간 요청과 재생 앱의 코덱 지원이 필요합니다. 파일포켓 프로세스가 종료되면 미디어 파일을 다시 열어야 합니다.

## 검증 상태

build61은 **JVM 단위 테스트 238개 통과**, Lint 오류 0건(경고 35건, 정보 4건)이며 공식 배포 서명을 확인했습니다. 현재 태블릿에서 설치 버전, 영어·한국어 전환, 두 창·좁은 창, SVG 썸네일, Markdown 렌더링, ZIP 목록, 라이트·다크 설정 화면을 확인했습니다. 전체 파일 작업·외부 재생 앱·실제 폰·다른 Android 버전까지 검증한 것은 아닙니다. [build61 검증 기록](docs/VALIDATION-v1.3.9.md)을 참고하세요.

## 빌드

JDK 17, Android SDK 35와 인터넷 연결이 필요합니다. Gradle Wrapper를 포함합니다.

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
./gradlew assembleRelease testReleaseUnitTest lintRelease
```

서명 설정이 없으면 release APK는 서명되지 않습니다. 공식 배포키는 저장소에 포함하지 않습니다. 자신의 키로 서명하려면 저장소 밖에 다음 형식의 properties 파일을 만들고 `FILEPOCKET_SIGNING_PROPERTIES`에 경로를 지정합니다.

```properties
storeFile=/absolute/private/path/release.p12
storePassword=YOUR_PRIVATE_PASSWORD
keyAlias=YOUR_KEY_ALIAS
keyPassword=YOUR_PRIVATE_PASSWORD
```

ARM64 Android 개발 환경에서 별도 aapt2를 사용하는 경우 해당 환경에서만 `-Pandroid.aapt2FromMavenOverride=/absolute/path/to/aapt2`를 추가합니다. 일반 PC/CI에서는 필요하지 않습니다.

## 문서와 라이선스

- [영어 사용 설명서](docs/USER_GUIDE.md) · [한국어 사용 설명서](docs/USER_GUIDE.ko.md)
- [v1.3.9 릴리스 안내](docs/RELEASE-v1.3.9.md)
- [v1.2.0 릴리스 안내](docs/RELEASE-v1.2.0.md)
- [v1.0.2 릴리스 안내](docs/RELEASE-v1.0.2.md)
- [v1.0.1 릴리스 안내](docs/RELEASE-v1.0.1.md)
- [v1.0.0 릴리스 안내](docs/RELEASE-v1.0.0.md)
- 앱 설정 → 오픈소스 라이선스에서 포함 라이브러리의 고지와 전문을 볼 수 있습니다.
- [라이브러리 고지](app/src/main/assets/open-source-libraries.json), [Apache 2.0](app/src/main/assets/APACHE-2.0.txt), [MPL 2.0](app/src/main/assets/MPL-2.0.txt), [Gradle Wrapper 라이선스](WRAPPER-LICENSE.txt)
- 프로젝트 자체 소스의 별도 이용 라이선스는 아직 지정하지 않았습니다. 저장소 공개가 제3자 라이브러리 외의 코드에 대한 별도 이용 허락을 의미하지는 않습니다.

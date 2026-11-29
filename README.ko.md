# 파일포켓 · FilePocket

[English](README.md) · [한국어 사용 설명서](docs/USER_GUIDE.ko.md)

**앱 언어 변경:** 사이드바 하단 톱니바퀴 → **Settings → Language / 한국어 → 한국어**. 기기 언어 사용/English/한국어 중 선택하며 선택한 설정은 다음 실행에도 유지됩니다.

Kotlin과 Jetpack Compose로 만든 Android 파일 관리자입니다. 태블릿의 두 창 탐색, 로컬 파일 작업, HTTPS WebDAV, TXT/Markdown 및 ZIP 내장 보기를 제공합니다.

**Android 8.0(API 26) 이상 · v1.2.0 / build50**

## 설치

[GitHub Releases](https://github.com/heemoonc/FilePocket/releases)에서 `FilePocket-v1.2.0-build50.apk`를 다운로드해 설치합니다. 배포 APK는 디버그 모드를 끈 release 빌드입니다.

v1.0.0은 전용 배포 서명키를 사용합니다. 이전 개발판(build33 이하)과 서명이 달라 덮어설치할 수 없습니다. 개발판 삭제 시 앱 설정과 저장된 연결 정보가 지워질 수 있으므로 필요한 정보를 먼저 기록하세요. 이후 공식 배포판은 같은 서명키로 업데이트합니다.

## 언어

기본값은 **기기 언어 사용**입니다. 기기의 기본 언어가 한국어이면 한국어, 그 외에는 영어로 실행합니다. **설정 → Language / 한국어**에서 기기 언어 사용/English/한국어를 선택합니다. 직접 선택한 언어는 기기 언어보다 우선하며, 기기 언어 사용을 선택하면 자동 선택으로 돌아갑니다. 파일명과 문서 내용은 번역하지 않습니다.

## 주요 기능

- 사이드바 맨 위의 홈, 저장소·WebDAV·즐겨찾기로 나눈 홈 바로가기

- 로컬 파일·폴더 탐색, 복사·이동·이름 변경·삭제·새 폴더 생성
- 두 창 탐색, 공유 복사·이동 대기, 반대편 현재/특정 폴더로 드래그 복사와 가장자리 자동 스크롤, 창 접기/복원, 즐겨찾기와 축소 사이드바
- 검색, 종류 필터, 이름/수정일/크기 정렬과 오름차순/내림차순, 리스트/큰 아이콘
- HTTPS WebDAV 연결 테스트·저장·연결, 파일 업로드/다운로드, 새 폴더
- TXT 읽기, MD 텍스트/Markdown 전환, 표·목록·코드·인용 표시, 글자 크기·인코딩 선택
- ZIP 내부 폴더 탐색과 새 폴더로 압축 풀기, 이름 충돌 시 번호 추가, 취소/오류 안내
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
- 이전 개발판에서 태블릿의 전체/분할/작은 창과 대표 기능을 확인했습니다. build36은 현재 한국어 태블릿에서 기본 언어·수동 전환·자동 모드 복귀·앱 화면 재실행·한국어 설명서 연결을 검증했습니다([검증 기록](docs/VALIDATION-v1.0.2.md)). build45의 WebDAV 선택·미선택 체크박스는 현재 태블릿의 밝은 테마에서 다운로드 중 표시 유지를 확인했습니다([제한된 실기기 검증 기록](docs/VALIDATION-v1.0.11.md)). build46의 창 접기 버튼은 현재 태블릿의 밝은·다크 테마에서 확인했습니다([기록](docs/VALIDATION-v1.0.12.md)). build50은 WebDAV 미디어 스트리밍과 연결 이름 경로를 추가합니다. 실제 재생 앱에서의 재생·탐색은 설치 후 실기기 검증이 필요합니다. 전체 GUI와 파일 작업을 재검증한 것은 아닙니다. 다른 Android/OEM, TalkBack/최대 시스템 글꼴, SAF 제공자의 실제 ZIP 추출과 크기 상한 부근은 추가 검증이 필요합니다.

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
- [v1.2.0 릴리스 안내](docs/RELEASE-v1.2.0.md)
- [v1.0.2 릴리스 안내](docs/RELEASE-v1.0.2.md)
- [v1.0.1 릴리스 안내](docs/RELEASE-v1.0.1.md)
- [v1.0.0 릴리스 안내](docs/RELEASE-v1.0.0.md)
- 앱 설정 → 오픈소스 라이선스에서 포함 라이브러리의 고지와 전문을 볼 수 있습니다.
- [라이브러리 고지](app/src/main/assets/open-source-libraries.json), [Apache 2.0](app/src/main/assets/APACHE-2.0.txt), [MPL 2.0](app/src/main/assets/MPL-2.0.txt), [Gradle Wrapper 라이선스](WRAPPER-LICENSE.txt)
- 프로젝트 자체 소스의 별도 이용 라이선스는 아직 지정하지 않았습니다. 저장소 공개가 제3자 라이브러리 외의 코드에 대한 별도 이용 허락을 의미하지는 않습니다.

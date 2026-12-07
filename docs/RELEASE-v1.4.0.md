# FilePocket v1.4.0 / build73

Adds SMB 2/3, FTP, explicit/implicit FTPS and password-authenticated SFTP alongside HTTPS WebDAV. Browse folders, upload/download individual files, create folders and use the shared readers and media range-read paths. Existing saved WebDAV profiles migrate automatically.

FTPS validates system certificate trust and hostnames and protects data channels. SFTP verifies server keys before sending a password, asks for first-key approval and rejects changed keys. Android SSH algorithm/provider compatibility is fixed without replacing global security providers.

**Cloud scope:** Google Drive, OneDrive and Dropbox buttons connect through official-app Android document providers only when folder grants are supported. Native OAuth login and direct API adapters are **not implemented**. Developer registration, implementation and real-account validation are still required. See the [English connection guide](https://github.com/heemoonc/FilePocket/blob/main/docs/NETWORK-CONNECTIONS.md).

## Download

[FilePocket-v1.4.0-build73.apk](https://github.com/heemoonc/FilePocket/releases/download/v1.4.0/FilePocket-v1.4.0-build73.apk) · Android 8.0+ · official signing key retained.

SHA-256: `759b9c3db9c65a90ffa28f0368d50de8dc0a041d352780b31dc52d33bf920134`

## Verification and limits

270 JVM tests passed. Lint: 0 errors, 42 warnings, 4 informational findings. Installed tablet checks verified SFTP host-key approval, listing and text reading. FTP/SFTP controlled-server integration and SMB negotiation tests passed; actual SMB NAS authentication/transfers, real cloud-account access, physical phones and other Android versions remain unverified.

No remote folder transfer/rename/move/delete, SFTP private-key authentication or SMB share discovery. Plain FTP is unencrypted. FTP final rename has a concurrent-name race limitation; high-latency native streaming requires further qualification. [Full validation](https://github.com/heemoonc/FilePocket/blob/main/docs/VALIDATION-v1.4.0.md).

## 한국어

HTTPS WebDAV에 SMB 2/3·FTP·명시적/암시적 FTPS·비밀번호 방식 SFTP를 추가했습니다. 폴더 탐색, 개별 파일 전송, 새 폴더, 내장 뷰어와 미디어 구간 읽기를 공통으로 사용합니다. FTPS 인증서·호스트명과 SFTP 서버 키를 검증하며 기존 WebDAV 저장 정보를 유지합니다.

Google Drive·OneDrive·Dropbox는 공식 앱의 Android 문서 제공자가 폴더 권한을 지원할 때 연결합니다. **자체 OAuth 로그인과 직접 API 연결은 미구현**입니다. 개발자 앱 등록뿐 아니라 추가 구현과 실제 계정 검증이 필요합니다. [한국어 연결·등록 안내](https://github.com/heemoonc/FilePocket/blob/main/docs/NETWORK-CONNECTIONS.ko.md).

JVM 테스트 270개 통과, Lint 오류 0건입니다. 태블릿 SFTP 연결·파일 열기를 확인했으며 실제 NAS 전송·클라우드 계정 전체 흐름과 다른 기기/Android 버전은 미검증입니다. 공식 서명을 유지한 build73 APK와 체크섬을 첨부합니다.

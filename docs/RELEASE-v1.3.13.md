# FilePocket v1.3.13

**Version:** 1.3.13 · **versionCode:** 65 · **Package:** com.filepocket.app

- Grid uses actual pane content width: two columns from 212 dp, with more columns on wider panes. Selection and menu touch targets are preserved.
- View button depicts the current mode. Tap cycles List → Grid → Details → List; long-press describes current mode and the next action.
- Top file overflow menu aligns to the right while retaining the single-row navigation policy.
- English and Korean documentation updated.

[Download FilePocket-v1.3.13-build65.apk](https://github.com/heemoonc/FilePocket/releases/download/v1.3.13/FilePocket-v1.3.13-build65.apk)

257 JVM tests passed. Lint: 0 errors, 39 warnings and 4 informational findings. Installed build65 was verified on the Android tablet: two-column narrow pane, six-column wide pane, mode cycling and overflow alignment. Physical phone execution and other Android versions remain unverified. [Validation details](https://github.com/heemoonc/FilePocket/blob/main/docs/VALIDATION-v1.3.13.md).

Official signing key retained; update installation preserves app data. SHA-256:

```text
fe6d4df6f4cfd350f9929454fc51146169809390f35216c637e56c289ce690bc
```

## 한국어

좁은 창의 격자가 한 열만 표시되던 문제를 수정했습니다. 파일 영역 212dp부터 두 열을 표시하고, 넓은 창에서는 열 수를 늘립니다. 보기 버튼은 현재 모드를 표시하며 누를 때마다 리스트 → 격자 → 자세히 순환합니다. 길게 누르면 다음 동작을 안내합니다. 상단 ⋮ 메뉴는 오른쪽으로 정렬했습니다.

태블릿 실기기에서 설치 버전, 두 열 격자와 보기 순환을 확인했습니다. 실제 폰과 다른 Android 버전에서의 실행 검증은 별도입니다.

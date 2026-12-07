# FilePocket v1.3.19

**Version:** 1.3.19 · **versionCode:** 71 · **Package:** com.filepocket.app

- Phones and windows below 600 dp now switch between **List and Grid**, removing the near-duplicate Details option from the narrow layout.
- Wider windows retain **List → Grid → Details → List**.
- A saved Details choice displays as List when narrowed and returns to Details when widened, unless the user explicitly changes the view.
- View icons, action labels, headers and rows follow the displayed mode. English and Korean user guides updated.

[Download FilePocket-v1.3.19-build71.apk](https://github.com/heemoonc/FilePocket/releases/download/v1.3.19/FilePocket-v1.3.19-build71.apk)

262 JVM tests passed; lint: 0 errors, 39 warnings and 4 informational findings. User-approved installation verified on the tablet: actual narrow portrait floating window, repeated List/Grid switching, and Details restoration after resizing. Physical phones, other Android versions, largest text, screen-reader interaction and separate dark appearance were not re-tested. [Validation details](https://github.com/heemoonc/FilePocket/blob/main/docs/VALIDATION-v1.3.19.md).

Official signing key retained. APK SHA-256:

```text
2aa6e54f75834caf4c440b37407d8e7f8167f6ec3cfbdc423410c9fc6d33ec91
```

## 한국어

폰과 600dp 미만 창은 **리스트 ↔ 격자** 두 모드로 간소화했습니다. 넓은 화면은 **리스트 → 격자 → 자세히**를 유지합니다. 저장된 자세히 설정은 좁은 창에서 리스트로 표시하고, 보기 버튼을 직접 변경하지 않았다면 다시 넓힐 때 자세히로 복원합니다.

설치 후 태블릿의 실제 좁은 세로 창에서 보기 전환과 화면 크기 변경에 따른 자세히 복원을 확인했습니다. 테스트 262개 통과, lint 오류 0개·경고 39개·정보 4개입니다. 실제 폰과 다른 Android 버전 등은 별도 검증입니다.

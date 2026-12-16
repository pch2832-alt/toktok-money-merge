# android-app — 톡톡머니머지 Android(APK) 래퍼

루트의 웹 게임(`index.html` + `src/*.js`, vite 빌드)을 그대로 담아 **완전 오프라인으로 도는 WebView APK** 를 만드는 프로젝트입니다.
앱인토스 `.ait` 빌드와 GitHub Pages 배포는 기존 워크플로우(`build-and-deploy.yml`)가 그대로 담당하며, 이 폴더와 서로 간섭하지 않습니다.

## 스펙

| 항목 | 값 |
|---|---|
| 앱 이름 | 톡톡머니머지 |
| applicationId | `com.toktok.moneymerge` |
| versionCode / versionName | 1 / `1.0.0` |
| minSdk / targetSdk / compileSdk | 24 / 34 / 34 |
| 화면 | 세로 고정 (`screenOrientation="portrait"`) |
| 권한 | **없음** (INTERNET 포함 아무 권한도 요청하지 않음) |
| 아이콘 | `res/mipmap-*` (레거시 48~192px, 원형, 적응형 전경) — 원본 `work/toss-game-assets/logo-600x600.png` |

## 빌드 방법 (GitHub Actions)

`Actions → Build Android APK (WebView) → Run workflow` (또는 `android-app/**` 변경 push).

워크플로우가 하는 일:

1. `npm ci && npx vite build` → `dist/`
2. `dist/` → `app/src/main/assets/www/` 복사
3. `keytool` 로 **PKCS12 릴리스 키스토어를 실행 중에 생성** (레포에 커밋하지 않음)
4. `gradle assembleRelease` → 서명된 APK
5. 아티팩트: `toktok-money-merge-apk`(APK), `toktok-money-merge-keystore`(키스토어 + 비밀번호, 1일 보관)

```bash
gh run list -R pch2832-alt/toktok-money-merge --workflow build-android-apk.yml
gh run download <run-id> -R pch2832-alt/toktok-money-merge -n toktok-money-merge-apk -D out/
```

## 왜 file:// 가 아니라 https 오리진인가

브리프의 `file:///android_asset/www/index.html` 대신, 같은 로컬 파일을
`https://appassets.androidplatform.net/assets/www/index.html` 로 읽습니다(`MainActivity.shouldInterceptRequest` 가
APK 안의 `assets/www` 를 그대로 돌려줌 — 외부 라이브러리·네트워크 없음, INTERNET 권한도 없음).

- 게임은 ES 모듈 스크립트로 로드되는데, `file://`(origin `null`)에서는
  모듈 스크립트 요청이 CORS 로 차단되어 게임이 뜨지 않습니다.
- `localStorage`(최고점수 저장)와 `AudioContext` 도 `file://` 에서는 오리진/보안 제약을 받습니다.
- 가상 호스트로 서빙하면 오프라인·무권한 상태에서도 게임과 칩튠 BGM/효과음이 모두 정상 동작합니다.

요청하신 WebSettings 는 그대로 적용했습니다: `javaScriptEnabled`, `domStorageEnabled`,
`allowFileAccess`, `mediaPlaybackRequiresUserGesture=false`.

## 의존성

없음. `android.jar` 만으로 빌드됩니다(androidx 미사용). GitHub Actions 없이도 아래처럼 수동 빌드가 가능합니다:
`aapt2 compile → aapt2 link → javac → d8 → classes.dex 삽입 → zipalign → apksigner`.

## 서명 키 관리 (중요)

- 키스토어는 **레포에 커밋하지 않습니다.** 워크플로우가 매 실행마다 새로 만들어 아티팩트로 내보내고,
  내려받은 뒤 아티팩트를 삭제합니다. 키스토어와 비밀번호는 사용자 워크스페이스
  `work/onestore-apk-keystore/` 에 보관합니다.
- **같은 앱을 업데이트로 올리려면 반드시 같은 키로 서명해야 합니다.** 새 키로 다시 빌드하면
  원스토어가 업데이트를 거부합니다(서명 불일치). 업데이트 빌드 시에는 보관한 키스토어를 써야 하며,
  현재 GitHub 연결에는 Secrets 쓰기 권한이 없어 CI 로 키를 주입할 수단이 없습니다.
  → 업데이트가 필요해지면 키스토어를 CI 로 넘기는 방법(레포 Secrets 등록)을 사용자와 상의해야 합니다.

# 📱 라빈이 9종 놀이터 — 갤럭시 탭 10.1용 안드로이드 APK

4살 라빈이를 위한 9가지 유아 학습 놀이(영어 애니 극장 · 반대말 짝꿍 · 영어 그림책방 · 한글 놀이터 ·
두뇌 놀이터 · 한글 놀이 워크북 · 미로 찾기 · 뒤집기 보드게임 · 그림 스케치북)를
**삼성 갤럭시 탭 10.1 계열** 태블릿에 설치해 쓰는 오프라인 안드로이드 앱 프로젝트입니다.

- 앱 이름: **라빈이 9종 놀이터**
- 패키지: `com.baegdusan.rabinlearning9in1`
- 버전: `1.0.0` (versionCode 1)
- SDK: **minSdk 21 (Android 5.0)** · targetSdk 34 · compileSdk 34
- 구조: 외부 라이브러리 없이 `android.app.Activity` + `android.webkit.WebView`만 사용
- 콘텐츠: `app/src/main/assets/index.html`(단일 HTML/CSS/JS) + `app/src/main/assets/audio/*.mp3` 46개(약 8.3MB)
- 인터넷 권한 없음 — 모든 놀이와 오디오가 앱 안에 들어 있어 오프라인으로 동작합니다.

## 화면·기능

| # | 놀이 | 내용 |
|---|------|------|
| 1 | 📺 영어 애니 극장 | 애니 12편 + A~Z 파닉스 + 파닉스 송 2곡 |
| 2 | 🔄 반대말 짝꿍 | 반대말 30쌍 소리 카드 |
| 3 | 📖 영어 그림책방 | 그림책 12권 + 단어 카드 24 + 챈트 |
| 4 | ✏️ 한글 놀이터 | 낱말 카드 · 따라쓰기 · 소리 퀴즈 |
| 5 | 🧠 두뇌 놀이터 | 도형 맞추기 · 틀린 그림 찾기 · 생각 톡톡 |
| 6 | 🎨 한글 놀이 워크북 | 빈칸 채우기 · 그림 색칠 · 자모 잇기 · 탈것·동물 소리 |
| 7 | 🐾 미로 찾기 | 동물 테마 미로 1~3단계 |
| 8 | 🃏 뒤집기 보드게임 | 짝 맞추기 6·12·16장 |
| 9 | 🖍️ 그림 스케치북 | 큰 그림판 · 도장 · PNG 저장 |

모은 별 스티커와 진도는 WebView `localStorage`에 저장됩니다.

## 갤럭시 탭 10.1 최적화 내역

### WebView · 앱 실행 (`MainActivity.java`)
- `setJavaScriptEnabled(true)`, `setDomStorageEnabled(true)` — 별 스티커/진도 저장
- `setAllowFileAccess(true)` + `setAllowFileAccessFromFileURLs(true)` + `setAllowUniversalAccessFromFileURLs(true)`
  — `file:///android_asset/index.html`에서 `audio/*.mp3` 46개를 그대로 재생
- `setMediaPlaybackRequiresUserGesture(false)` — 터치 후 이어 재생·자동 낭독 지원
- `FLAG_KEEP_SCREEN_ON` — 아이가 학습하는 동안 화면이 꺼지지 않음
- `FLAG_FULLSCREEN` + `Theme.Material.Light.NoActionBar` — 상태 표시줄을 숨겨 1280×800을 온전히 사용
- `screenOrientation="fullSensor"` + `configChanges` — 가로/세로 회전 모두 지원하고,
  회전해도 WebView가 다시 만들어지지 않아 그리던 그림·진도가 유지됨
- `setTextZoom(100)` — 시스템 글자 크기 설정과 무관하게 화면에 맞춘 레이아웃 유지
- 긴 누르기·글자 선택·확대(Pinch zoom)·외부 링크 이동 차단 — 아이 손에 맞춘 터치 설정
- **그림 저장**: 스케치북의 `💾 그림 저장`이 `AndroidSave.saveImage(dataUrl)` JS 브리지(또는
  `DownloadListener`)로 앱에 전달되어 PNG로 저장됨
  - Android 10+ (API 29+): MediaStore → 갤러리 `Pictures/라빈이놀이터` (권한 불필요)
  - Android 5~9 (API 21~28): `WRITE_EXTERNAL_STORAGE` 권한 안내 후 `Pictures/라빈이놀이터`에 저장
    (권한을 거부하면 앱 전용 사진 폴더 `Android/data/com.baegdusan.rabinlearning9in1/files/Pictures/라빈이놀이터`에 저장)
- **뒤로가기**: 놀이 화면 안에서 뒤로가기를 누르면 웹의 `window.KL9BACK()`이 홈으로 돌아가고,
  홈에서 누르면 "한 번 더 누르면 앱을 끝내요" 안내 후 2초 안에 한 번 더 눌러야 종료
- 아이콘: 밝고 귀여운 곰 얼굴 + 노란 별 디자인. `mipmap-*` PNG(구형 런처용)와
  `mipmap-anydpi-v26` 어댑티브 아이콘(Android 8.0+)을 함께 제공

### 화면 보정 (`app/src/main/assets/index.html` — CSS/JS)
- **홈**: 3×3 카드 그리드가 화면 높이를 꽉 채우도록 `vmin` 기준으로 카드·글자 크기를 키움
  (1280×800 가로, 1920×1200 가로, 800×1280 세로 모두 세로 스크롤 0)
- **그림 스케치북**: 가로 태블릿에서는 도구를 왼쪽 기둥(290px)에, 그림판을 오른쪽에 크게 배치
  (1280×800에서 약 730×710, 1920×1200에서 약 1100×1110 캔버스)
- **미로 찾기**: 가로 태블릿에서는 단계·버튼을 왼쪽 기둥에, 미로를 오른쪽에 화면 높이에 맞춰 크게
  (1280×800에서 650×650)
- **한글 따라쓰기**: 낱말 칩을 한 줄로 두고 캔버스를 화면 높이에 맞춰 확대
- **그림 색칠**: 색칠 판을 왼쪽에 크게, 그림 선택·도구·붓·지우개·굵기·되돌리기·지우기를 오른쪽 기둥에 배치
- **틀린 그림 찾기**: 두 그림 판의 높이를 화면에 맞춰 제한해 스크롤 없음
- **낱말 카드·그림책 표지**: 태블릿 가로에서 카드와 글자를 키워 넓은 화면을 채움
- 1920×1200(10.1인치 1920×1200 모델)에서는 본문 최대 너비를 1440px로 넓혀 좌우 여백을 줄임
- 모바일(390×844 세로) 레이아웃은 기존 그대로 유지

## 프로젝트 구조

```
rabin-learning-9in1-apk/
├── .gitignore
├── README.md
├── settings.gradle
├── build.gradle                        # AGP 8.2.2 (apply false)
├── gradle.properties
├── docs/github-workflows/build-apk.yml # GitHub Actions 워크플로우 템플릿 (아래 안내 참고)
└── app/
    ├── build.gradle                    # compileSdk 34, minSdk 21, targetSdk 34, Java 17
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml         # WRITE_EXTERNAL_STORAGE(maxSdk 28), fullSensor, configChanges
        ├── assets/
        │   ├── index.html              # 9종 놀이터 UI (HTML/CSS/JS 단일 파일)
        │   └── audio/*.mp3             # 46개 묶음 mp3
        ├── java/com/baegdusan/rabinlearning9in1/MainActivity.java
        └── res/
            ├── values/                 # strings(앱 이름) · colors · styles(전체 화면, 크림 배경)
            ├── mipmap-*/               # ic_launcher.png · ic_launcher_round.png · ic_launcher_foreground.png
            └── mipmap-anydpi-v26/      # 어댑티브 아이콘 (ic_launcher.xml, ic_launcher_round.xml)
```

## 빌드

### GitHub Actions

> **안내**: 이 저장소를 처음 올린 Pickle GitHub 연동 토큰에는 workflow 파일 쓰기(`workflows`) 권한이 없어
> `.github/workflows/build-apk.yml` 을 자동으로 푸시하지 못했습니다. 동일한 워크플로우 파일을
> [`docs/github-workflows/build-apk.yml`](docs/github-workflows/build-apk.yml) 에 복사해 두었으니,
> GitHub 웹에서 `Add file → Create new file` 로 경로 `.github/workflows/build-apk.yml` 을 만들고
> 이 파일 내용을 그대로 붙여 넣어 커밋하면 됩니다. (한 번만 하면 이후에는 자동 빌드됩니다.)

`main` 브랜치에 푸시하거나 Actions 탭에서 `Build Debug APK`를 수동 실행(`workflow_dispatch`)하면
`ubuntu-latest`에서 JDK 17 + Gradle 8.5로 `gradle assembleDebug`를 실행하고
`app/build/outputs/apk/debug/app-debug.apk`(artifact 이름 `rabin-learning-9in1-debug`)를 올립니다.

### 로컬 빌드로 검증한 결과 (2026-12-20)

JDK 17 (Temurin 17.0.21.1), Gradle 8.5, Android SDK Platform 34 / Build-Tools 34.0.0으로
`gradle assembleDebug` → **BUILD SUCCESSFUL**.
결과물 `app/build/outputs/apk/debug/app-debug.apk`는 `downloads/rabin-learning-9in1-tab10.apk`로도 전달했습니다.

- 파일 크기: **8.24MB** (`8,640,933 bytes`)
- `apksigner verify`: 통과 — v1(JAR) + v2 서명, Android Debug 인증서
- `aapt dump badging`: package `com.baegdusan.rabinlearning9in1`, versionCode 1 / versionName 1.0.0,
  minSdk 21, targetSdk 34, application-label `라빈이 9종 놀이터`
- 권한: `WRITE_EXTERNAL_STORAGE`(maxSdkVersion 28)만 사용(Android 5~9 그림 저장용). 인터넷 권한 없음
- APK 안에 `assets/index.html`(원본과 MD5 동일)과 `assets/audio/*.mp3` **46개**(원본과 MD5 모두 동일,
  압축하지 않고 저장되어 구형 WebView에서도 바로 재생 가능) 포함 확인
- Playwright(Chromium)로 APK에서 꺼낸 `assets/index.html`을 **1280×800 / 1920×1200 / 800×1280**에서 검증:
  - 홈 3×3 그리드가 화면 높이를 정확히 채움(세로·가로 스크롤 0), 콘솔 오류·페이지 오류 0건
  - 9개 놀이와 모든 탭(파닉스·단어 카드·챈트·따라쓰기·소리 퀴즈·틀린 그림 찾기·생각 톡톡·그림 색칠·자모 잇기·
    탈것·동물 소리)에서 가로 스크롤 0, 그림 색칠·따라쓰기·미로·스케치북은 세로 스크롤 0
  - (반대말 30쌍과 챈트 목록만 원래대로 아래로 스크롤되는 긴 목록)
  - 영어 애니 첫 편에서 `audio/tv_ep01.mp3` 로드·재생(8.35초) 확인
  - `window.KL9BACK()`: 놀이 화면 안에서 `true`(홈으로 이동), 홈에서 `false`(앱 종료 확인) 동작 확인
  - `AndroidSave.saveImage()` 브리지가 `data:image/png;base64,...` PNG를 받는 것 확인, 별 스티커 +1
    및 `localStorage` 저장 확인
  - 기존 휴대폰(390×844) E2E 테스트 578줄 전체 통과

## 갤럭시 탭 10.1 설치 메모

- APK를 태블릿으로 옮긴 뒤 파일 관리자에서 열어 "출처를 알 수 없는 앱 설치"를 허용해 설치합니다.
  (카카오톡·드라이브·USB 등 어떤 방법으로 옮겨도 됩니다.)
- Android 5~9 기기에서 처음 그림을 저장할 때 저장소 권한을 한 번 묻습니다. 허용하면 갤러리의
  `Pictures/라빈이놀이터`에, 거부해도 앱 전용 사진 폴더에 저장됩니다.
- Android 10 이상에서는 권한 없이 갤러리 `Pictures/라빈이놀이터`에 저장됩니다.
- 아주 오래된 기기에서 글꼴·화면이 이상하면 Play 스토어에서 **Android System WebView**를 최신 버전으로
  업데이트한 뒤 실행해 주세요.

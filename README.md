# 🚇 지하철 글래스 (Subway Glass)

삼성 × 젠틀몬스터 인텔리전트 아이웨어(**GGS001**, 화면 없는 오픈이어 오디오 안경 · 2 오픈이어 스피커 · 4 마이크 · 12MP 카메라)와 안드로이드 폰을 함께 쓰는 **지하철 길잡이 전용 독립 앱**입니다.

- **앱 이름**: 지하철 글래스
- **applicationId**: `com.subwayglass.app`
- **버전**: `1.0.0` (versionCode 1)
- **저장소**: `zense44/subway`
- **핵심 방식**: 안경에 화면이 없으므로 **폰 화면 HUD(큰 카운트다운·테두리 점멸) + 안경 오픈이어 스피커 음성 안내 + 진동 + 안경/폰 카메라 표지판 OCR**로 안내합니다.

> 메모 글래스(`memo-glass-android`)와는 완전히 분리된 독립 APK 프로젝트입니다. `zense44/jinwoo`, `zense44/jinwoo1` 은 건드리지 않습니다.

---

## ✨ 기능 한눈에 보기

| # | 기능 | 설명 |
|---|------|------|
| 1 | **실시간 도착 카운트다운** | 서울 열린데이터광장 `realtimeStationArrival` API(HTTPS→HTTP 자동 시도, 타임아웃 6초). API 키는 설정 화면에서 입력해 `SharedPreferences`에만 저장하고 UI에는 `••••1234`로 마스킹. 키가 없거나 네트워크·서버 오류면 즉시 **`예상`** 배지의 내장 시간표 모드로 전환(가짜 실시간 없음). `3:30` 형식 1초 티커. |
| 2 | **남은 정거장 & 노선 스트립** | `3정거장 남음` + 노선 색상 배지가 붙은 가로 스크롤 정거장 스트립(현재·다음·환승·도착 강조), 구간 ETA. |
| 3 | **하차 알림** | 1정거장 전: 주황 테두리 점멸 + 약한 두 번 진동 + TTS `"다음 역은 ○○역입니다. 내릴 준비 하세요."` / 도착: 빨강↔초록 `내리세요!` 카드 플래시 + 두 번 진동 + TTS `"○○역에 도착했습니다. 내리세요!"`. 안내 중 `FLAG_KEEP_SCREEN_ON` 토글. |
| 4 | **환승 안내 & 첫 탑승 가능 열차** | 환승 노선 배지·방면·도보 시간(예: `도보 4분`)·남은 도보 카운트다운. `도착 시각 + 도보 시간 ≤ 다음 열차 시각` 조건으로 **첫 탑승 가능 열차**를 계산(`6분 후 · 여유 2분`). |
| 5 | **문·환승 칸·출구** | `내리는 문: 왼쪽/오른쪽`, 빠른 환승 칸-문(예: `빠른 환승 3-1`), 추천 출구(예: `3번 출구`). |
| 6 | **오프라인 연속 안내 (`예상 (연결 끊김)`)** | 진행 중 여정(노선·정차역·구간 초·환승 도보·출구/문·마지막 동기화 시각)을 JSON으로 `SharedPreferences`에 저장. 연결이 끊기거나 앱을 다시 열면 `예상 (연결 끊김)` 배지로 카운트다운·정거장 진행을 자율적으로 이어가고, **🔄 동기화** 버튼 한 번으로 재연결. |
| 7 | **글자 크기 & 음성 설정** | 폰 HUD 전체 타이포를 실제로 배율 적용하는 `보통 1.0x` / `크게 1.25x` / `아주 크게 1.55x`. 음성 켜기/끄기, 말하기 속도(0.8x·1.0x·1.2x·1.4x), `음성 테스트`, **적응형 주변 소음 볼륨**(기본 OFF · 20~85% 클램프 · 히스테리시스/최대 스텝 제한 · 끄면 이전 볼륨 복원). |
| 8 | **연습하기 (시뮬레이터)** | 실제로 타지 않고 전체 여정을 같은 상태 머신으로 체험. 샘플 경로 5개, 속도 `1x` / `5x` / `15x`, **연결 끊김 테스트** 토글. HUD·카운트다운·테두리 점멸·진동·환승 계산·TTS가 실전과 동일하게 동작. |
| 9 | **교통약자 동선 우선** | 설정에서 켜면 엘리베이터 출구·엘리베이터 칸·환승 엘리베이터 안내를 HUD에 추가 표시. |
| 10 | **표지판 OCR** | 카메라(`ACTION_IMAGE_CAPTURE` + `FileProvider`) 또는 갤러리 사진을 번들 한국어 ML Kit OCR로 읽어 출구 번호·노선·환승·방면을 요약하고 TTS로 읽어 줌. **사진 리사이즈·압축 없음**(`InputImage.fromFilePath`, `Bitmap.compress` 미사용). |
| 11 | **`몇 정거장?` 음성 상태** | 큰 버튼 한 번으로 `"창동역까지 2정거장, 약 4분 남았어요. 내리는 문은 오른쪽입니다."` 같은 1~2문장 요약을 낭독. |
| 12 | **앱 내 권한 관리** | 상단 권한 배지 + 전용 `권한 설정` 화면. `POST_NOTIFICATIONS`, `CAMERA`, `RECORD_AUDIO`, `BLUETOOTH_CONNECT`, 배터리 최적화 예외의 실시간 상태, `ON_RESUME` 자동 새로고침, 영구 거부 시 앱 설정 딥링크, 한 번에 요청 버튼. |
| 13 | **내장 서울 지하철 데이터셋** | 도봉구 생활권 중심. 1·2·4·7·9호선·공항철도, 주요 역 60곳 이상, 노선 색상, 구간 소요 초, 출구·내리는 문·빠른 환승·엘리베이터 힌트. API 키 없이도 연습·예상 안내가 바로 동작. |

---

## 📁 프로젝트 구조

```
subway-glass-android/
├── .github/workflows/build-apk.yml     # GitHub Actions: 테스트 + Debug APK
├── gradlew / gradlew.bat / gradle/     # 메모 글래스에서 가져온 검증된 Gradle 8.13 래퍼
├── build.gradle.kts / settings.gradle.kts / gradle.properties
├── app/build.gradle.kts
└── app/src/
    ├── main/
    │   ├── AndroidManifest.xml
    │   ├── res/                        # 아이콘·테마·문자열·file_paths.xml
    │   └── java/com/subwayglass/app/
    │       ├── MainActivity.kt
    │       ├── SubwayGlassApp.kt       # 수동 DI(AppContainer)
    │       ├── api/                    # 서울 열린데이터광장 클라이언트·파서
    │       ├── audio/                  # 적응형 주변 소음 볼륨(순수 정책 + Android 래퍼)
    │       ├── data/                   # 모델·내장 데이터셋·여정 스냅샷 JSON·설정
    │       ├── nav/                    # 상태 머신·카운트다운·환승 계산·음성 요약·글자 배율
    │       ├── ocr/                    # 표지판 ML Kit OCR + 요약 추출기
    │       ├── permissions/            # 앱 내 권한 관리자
    │       ├── tts/                    # 한국어 TTS + 안내 문구
    │       ├── ui/                     # Compose HUD·탭·오버레이·ViewModel
    │       └── util/                   # MiniJson·키값 저장소·진동·마스킹·촬영 URI
    └── test/java/com/subwayglass/app/  # 순수 Kotlin JUnit 단위 테스트
```

### 패키지 역할

- **`nav/`** — Android 의존이 전혀 없는 핵심 두뇌. `NavigationEngine`이 `WAITING_TRAIN → CRUISING ↔ ONE_STOP_BEFORE → ARRIVED / TRANSFER → COMPLETED` 상태 머신을 돌리고, `TransferMath`·`CountdownFormatter`·`StatusReadout`·`FontScale`이 순수 함수로 분리돼 있습니다.
- **`data/`** — `SeoulSubwayDataset`(내장 역·구간·힌트·샘플 경로 5개·양방향 경로 빌더), `TripSnapshotCodec`(org.json 없이 자체 `MiniJson`으로 직렬화해 JVM 테스트 가능), `SettingsRepository`.
- **`api/`** — `SeoulSubwayClient`(`HttpURLConnection`), `SeoulArrivalParser`(정상/데이터 없음/키 오류/서버 오류 구분).
- **`ocr/`** — `SignOcrManager`(ML Kit 한국어 번들 인식기), `SignSummaryExtractor`(출구·노선·환승·방면 정규식 요약).
- **`ui/`** — `MainScreen` 4탭(길잡이·연습하기·길찾기·설정) + 권한 오버레이 + OCR 오버레이. `NavigationHud`가 테두리 점멸·큰 카운트다운·정거장 스트립·환승 카드·`내리세요!` 플래시를 담당.

---

## 🔧 빌드 도구 버전 (메모 글래스 검증값과 동일)

- Android Gradle Plugin `8.13.2`
- Kotlin `2.2.21` + Compose Compiler 플러그인 `2.2.21`
- Gradle Wrapper `8.13`
- `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, Java 17 (`JvmTarget.JVM_17`)
- `androidx.core:core-ktx:1.17.0`
- `androidx.activity:activity-compose:1.11.0`
- `androidx.lifecycle:lifecycle-runtime-ktx:2.9.4`
- `androidx.lifecycle:lifecycle-runtime-compose:2.9.4`
- `androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4`
- `androidx.compose:compose-bom:2025.12.01` (ui, ui-graphics, ui-tooling-preview, foundation, material3)
- `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2`
- `com.google.mlkit:text-recognition:16.0.1`
- `com.google.mlkit:text-recognition-korean:16.0.1`
- 테스트: `junit:junit:4.13.2`
- Room/KSP 없음 — `SharedPreferences` + JSON 로 빌드를 가볍고 빠르게 유지.

---

## 🚀 GitHub Actions 로 APK 뽑기 (`zense44/subway`)

1. 소스 전체를 `zense44/subway` 저장소에 올립니다(`.github/workflows/` 제외 가능).
2. GitHub 웹에서 **Add file → Create new file** 로 `.github/workflows/build-apk.yml` 을 만들고 아래 내용을 그대로 붙여넣습니다.
   - Pickle GitHub App 에는 `workflows` 권한이 없어 워크플로 파일 푸시가 403이 날 수 있으니, **이 파일만 진우님이 웹에서 직접** 만드는 것을 권장합니다.
3. 커밋하면 `Build Debug APK` 워크플로가 자동 실행됩니다(`Actions` 탭 → 최신 실행 → Artifacts → `subway-glass-debug-apk` 다운로드).
4. APK는 `app/build/outputs/apk/debug/app-debug.apk` 로 생성되며 아티팩트 안에 zip으로 담깁니다.

```yaml
name: Build Debug APK

on:
  push:
  workflow_dispatch:

permissions:
  contents: read

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - name: Set up Android SDK
        uses: android-actions/setup-android@v4

      - name: Install Android SDK packages
        run: |
          sdkmanager --install "platforms;android-36" "build-tools;36.0.0" "build-tools;35.0.0" "platform-tools"
          yes | sdkmanager --licenses > /dev/null || true

      - name: Set up Gradle
        uses: gradle/actions/setup-gradle@v4

      - name: Make gradlew executable
        run: chmod +x ./gradlew

      - name: Run unit tests and build debug APK
        run: ./gradlew :app:testDebugUnitTest :app:assembleDebug --stacktrace --no-daemon

      - name: Upload debug APK artifact
        uses: actions/upload-artifact@v4
        with:
          name: subway-glass-debug-apk
          path: app/build/outputs/apk/debug/*.apk
          if-no-files-found: error
          retention-days: 30
```

로컬에서 빌드하려면(JDK 17 + Android SDK 36 설치 환경):

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

---

## 🧪 단위 테스트

`app/src/test/java/com/subwayglass/app/` 아래 순수 Kotlin JUnit 테스트가 있습니다. `./gradlew :app:testDebugUnitTest` 로 실행합니다.

- `nav/CountdownFormatterTest` — `mm:ss`, `mm:ss` 패딩, 한국어 어림/정밀 표기
- `nav/TransferMathTest` — `도착 + 도보 ≤ 다음 열차` 첫 탑승 가능 열차, 경계값, 여유/놓친 열차 수
- `nav/NavigationEngineTest` — 대기→탑승→1정거장 전→환승→다음 구간→도착→완료 전체 상태 머신, 실시간 대기 보정, LIVE→`예상 (연결 끊김)` 전환 후에도 진행 지속, 스냅샷 복원, 즉시 환승 탑승, 1정거장 구간
- `nav/StatusReadoutTest` — `"창동역까지 2정거장, 약 4분 남았어요. 내리는 문은 오른쪽입니다."` 포함 요약 문장
- `nav/FontScaleTest` — 보통/크게/아주 크게 배율
- `tts/AnnouncementsTest` — 하차 임박·도착·환승 안내 문구와 조사
- `data/SeoulSubwayDatasetTest` — 샘플 경로 5개, 양방향 구간, 환승 힌트, 필수 역 존재, 노선 색상
- `data/TripSnapshotCodecTest` — JSON 왕복 보존(구간·환승 도보·출구·문·타임스탬프), 손상 JSON 방어, `ActiveTripStore`, 설정 저장·클램프, API 키 마스킹
- `api/SeoulArrivalParserTest` — 서울시 API 성공/빈 결과/키·서버 오류/깨진 JSON, 노선 선택·정렬
- `ocr/SignSummaryExtractorTest` — 출구 번호·노선·환승·방면 추출과 한국어 요약, 빈 텍스트 폴백
- `audio/AmbientVolumeMathTest` — 조용/시끄러움 매핑, 데드밴드, 최대 스텝, RMS dB
- `util/MiniJsonTest` — JSON 파서/직렬화 왕복, 이스케이프·유니코드, 오류 처리

---

## 🔑 서울시 실시간 도착 API 키 넣는 법

1. [서울 열린데이터광장](https://data.seoul.go.kr) 에서 **실시간 지하철 도착 정보** API 인증키를 발급받습니다.
2. 앱 → **설정 → 🛰️ 서울시 실시간 도착 API 키** 에 붙여넣고 **저장**.
3. 홈 탭 **실시간 도착 조회** 에서 역 이름을 입력하고 **조회**, 또는 대표 경로에서 **출발** 을 누르면 됩니다.
4. 키가 없거나, 네트워크가 없거나, API가 오류를 돌려주면 앱은 **절대 가짜 실시간을 보여주지 않고** `예상` / `예상 (연결 끊김)` 배지로 전환합니다.

- 키는 폰의 앱 전용 `SharedPreferences`(`subway_glass_settings`)에만 저장됩니다. 하드코딩·서버 전송 없음.
- 호출 주소: `swopenapi.seoul.go.kr/api/subway/{API_KEY}/json/realtimeStationArrival/0/20/{stationName}` (HTTPS 우선, 연결 실패 시 HTTP 재시도).

---

## 🔐 권한

| 권한 | 쓰임 | 필수 여부 |
|------|------|-----------|
| `INTERNET`, `ACCESS_NETWORK_STATE` | 서울시 실시간 도착 API | 실시간 사용 시 |
| `POST_NOTIFICATIONS` | (Android 13+) 알림 표시 | 선택 |
| `CAMERA` | 표지판 OCR 촬영 | 선택 |
| `RECORD_AUDIO` | 적응형 주변 소음 볼륨(기본 OFF) | 선택 |
| `BLUETOOTH_CONNECT` | 안경 오픈이어 오디오 연결 상태 | 선택 |
| `VIBRATE` | 하차 임박·도착 진동 | 자동 |
| 배터리 최적화 예외 | 긴 이동 중 안내 끊김 방지 | 권장 |

상단 권한 배지를 누르면 전용 **권한 설정** 화면이 열립니다. 앱으로 돌아오면(`ON_RESUME`) 상태가 자동 갱신되고, 두 번 거부한 권한은 `앱 설정에서 허용` 버튼으로 시스템 설정 딥링크를 엽니다.

---

## 📌 정직한 한계와 참고

- **GGS001은 화면이 없는 오픈이어 오디오 안경**입니다. 따라서 모든 시각 정보는 **폰 화면 HUD**에 표시되고, 안경으로는 폰의 미디어 스트림 TTS(오픈이어 스피커)와 폰 진동이 전달됩니다. 안경 자체 렌더링/전용 SDK 연동은 포함하지 않았습니다.
- **탑승 중 구간 카운트다운**은 실시간 API의 열차 위치가 아니라 내장 구간 소요시간(및 시작 시 실시간 도착 보정값)으로 계산합니다. 서울시 API는 역 도착 예정 정보를 주므로, 앱은 30초마다 재동기화해 LIVE/`예상 (연결 끊김)` 상태를 갱신합니다.
- **내장 출구·빠른 환승·문 방향·구간 초·엘리베이터 힌트**는 연습과 오프라인 예상 안내를 위한 샘플 데이터로, 실제 역 안내판·열차 운행과 다를 수 있습니다. 실제 이동 시에는 역 안내판을 함께 확인하세요.
- 표지판 OCR은 기기에 번들된 ML Kit 한국어 모델을 사용하므로 첫 사용 전에 모델이 앱에 포함돼 있습니다(네트워크 불필요).
- 실기기(GGS001 + 안드로이드 폰)에서의 전체 설치·주행 검증은 아직 하지 않았습니다. GitHub Actions에서 디버그 APK 빌드와 단위 테스트는 자동으로 검증됩니다.

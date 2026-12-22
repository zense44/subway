# 🚇 지하철 글래스 (Subway Glass)

삼성 × 젠틀몬스터 인텔리전트 아이웨어(**GGS001**, 화면 없는 오픈이어 오디오 안경 · 2 오픈이어 스피커 · 4 마이크 · 12MP 카메라)와 안드로이드 폰을 함께 쓰는 **지하철 길잡이 전용 독립 앱**입니다.

- **앱 이름**: 지하철 글래스
- **applicationId**: `com.subwayglass.app`
- **버전**: `2.2.0` (versionCode 4)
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
| 13 | **수도권 전 노선 내장 그래프 (v2.0.0)** | **24개 노선 · 655개 역 · 776개 구간 · 179개 환승 쌍**. 1~9호선(1호선 연천·신창·인천·서동탄·광명 지선, 2호선 성수·신정지선, 4호선 진접선, 5호선 하남선·마천지선, 6호선 응암 순환, 8호선 별내선 포함), 경의중앙선, 수인분당선, 신분당선, 경춘선, 공항철도(AREX), 우이신설선, 신림선, 서해선, 김포골드라인, 인천1호선(검단호수공원 연장), 인천2호선, GTX-A(운정중앙~서울역 / 수서~동탄 분리), 의정부경전철, 용인에버라인, 경강선. 노선 색상은 코레일 「철도 사인류 설치 기준 매뉴얼」 공식 색상. |
| 14 | **역 검색 (이름 · 한글 초성)** | 출발역·도착역 선택 시트(`SearchableStationPicker`)에서 `창동`, `도봉`, `검단`, `인천공항`, `동탄` 같은 이름 일부나 `ㅊㄷ`→창동, `ㅅㅇ`→서울역, `ㄱㄴ`→강남 같은 초성으로 검색. 결과 한 줄마다 그 역을 지나는 **모든 노선 배지(공식 색상)** 표시(예: 서울역 → 1·4·경의중앙·공항·GTX-A, 김포공항 → 5·9·공항·서해·김포골드). |
| 15 | **자동 다중 환승 길찾기** | `SubwayRouter` 가 (역, 노선) 상태 위 Dijkstra 로 환승 0·1·2·3회 이상 자유롭게 계산. **최소 시간**과 **최소 환승** 경로를 각각 제시(다르면 둘 다). 1호선 광명·서동탄 셔틀·구로 경인↔경부는 같은 1호선이라도 열차 변경으로 구간을 분리하고, 하루 몇 회만 다니는 구간(경춘선 광운대, 수인분당선 청량리)은 대기 페널티와 주의 문구를 붙여요. |
| 16 | **띄어쓰기 바로 길찾기 (v2.1.0)** | 길잡이 탭 상단 `실시간 도착 조회` 입력창에 역을 하나 쓰면(`도봉산`, `서울역`, `서울`, `이수`, `ㅊㄷ`) 실시간 도착을 조회하고, 두 역을 쓰면(`도봉산 가산디지털단지`, `도봉산→강남`, `창동->잠실`, `창동에서 잠실까지`, `서울역 인천공항1터미널`, `ㅊㄷ ㄱㄴ`) `QueryIntentParser` 가 출발·도착으로 나눠 길찾기 탭으로 바로 넘어가 경로를 계산해요. 조회 버튼과 키보드 검색(⌕) 둘 다 동작하고, 못 찾는 역은 안내 문구만 남겨요. |
| 17 | **수동 역 이동 버튼 (v2.2.0)** | 진행 중 HUD(실전·연습 모두)의 큰 카운트다운 바로 아래에 **`◀ 이전 역`** / **`다음 역 ▶`** 버튼을 두어, 화면에 표시된 역이 실제 열차와 어긋났을 때 한 손 엄지로 바로 맞춥니다. 다음 역으로 건너뛰면 구간 경과 시간을 0으로 되돌리고 남은 정거장·ETA·단계(`ONE_STOP_BEFORE` / `TRANSFER` / `ARRIVED`)를 다시 계산하며, 이전 역으로 되돌리면 `ONE_STOP_BEFORE`·`ARRIVED`·`TRANSFER`에서 탑승 안내로 복귀합니다(도착 진동·음성은 다시 울리지 않음). 구간 시작역에서는 `◀ 이전 역`, 하차역·환승 대기·도착·완료에서는 `다음 역 ▶`이 비활성화되고, 바꾼 위치는 진행 스냅샷에 바로 저장돼요. |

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
    │   ├── assets/seoul_subway_graph.json  # 수도권 전 노선 그래프(24개 노선·655역·구간·환승·제한구간)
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

- **`nav/`** — Android 의존이 전혀 없는 핵심 두뇌. `NavigationEngine`이 `WAITING_TRAIN → CRUISING ↔ ONE_STOP_BEFORE → ARRIVED / TRANSFER → COMPLETED` 상태 머신을 돌리고(수동 `skipToNextStation()` / `stepToPreviousStation()` 포함), `TransferMath`·`CountdownFormatter`·`StatusReadout`·`FontScale`이 순수 함수로 분리돼 있습니다.
- **`data/`** — `SeoulSubwayDataset`(assets JSON 로딩·역 조회·환승 도보·양방향 구간 빌더·샘플 경로 5개), `SubwayGraphParser`(MiniJson 기반 그래프 파싱), `SubwayRouter`(Dijkstra 최소 시간·최소 환승), `StationSearch`(이름·초성 검색), `QueryIntentParser`(v2.1.0 한 줄 입력 → 도착 조회/길찾기/미확인), `TripSnapshotCodec`(org.json 없이 자체 `MiniJson` 으로 직렬화해 JVM 테스트 가능), `SettingsRepository`.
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
- `nav/ManualStationJumpTest` — v2.2.0 수동 역 이동: `다음 역 ▶` 1정거장 건너뛰기(현재 역·남은 정거장·ETA·`ONE_STOP_BEFORE` 진입), 구간 하차역 도착 시 `TRANSFER`/`ARRIVED` 전환, `◀ 이전 역`으로 인덱스 감소·남은 시간 증가·`ONE_STOP_BEFORE`/`ARRIVED`에서 복귀(중복 도착 알림 없음), 구간 시작역·대기·환승·도착·완료 경계 no-op
- `nav/StatusReadoutTest` — `"창동역까지 2정거장, 약 4분 남았어요. 내리는 문은 오른쪽입니다."` 포함 요약 문장
- `nav/FontScaleTest` — 보통/크게/아주 크게 배율
- `tts/AnnouncementsTest` — 하차 임박·도착·환승 안내 문구와 조사
- `data/SeoulSubwayDatasetTest` — 샘플 경로 5개, 양방향 구간, 환승 힌트, 필수 역 존재, 전 노선 그래프 무결성(24개 노선·655역·구간 대칭·노선별 연결 요소), 공식 노선 색상, 핵심 환승역의 전체 노선 집합(창동·서울역·김포공항·왕십리·고속터미널 등), 지선·연장 구간 소속
- `data/QueryIntentParserTest` — v2.1.0 한 줄 입력 해석: 공백·화살표·구분자·조사(`에서`/`까지`/`부터`)·역 접미사 쌍, `서울역 인천공항1터미널`, 단일 역(`도봉산·서울역·인천공항1터미널·디지털미디어시티`), 정규화(`서울→서울역`, `이수→총신대입구(이수)`), 초성(`ㅊㄷ→창동`, `ㅊㄷ ㄱㄴ→창동→강남`), 미확인, `SubwayRouter` 연결
- `data/StationSearchTest` — 완전·부분 일치, 한글 초성(ㅊㄷ→창동, ㅅㅇ→서울역, ㄱㄴ→강남), 노선 배지 전체 표시, 노선 필터
- `data/SubwayRouterTest` — 신규 노선 포함 주요 경로 11종(도봉→강남, 연천→서울역, 별내→잠실, 검단호수공원→강남, 운정중앙→서울역, 수서→동탄, 김포공항→인천공항1터미널, 관악산→신림, 사당→판교, 인천→수원, 춘천→청량리), 최소 시간 vs 최소 환승, 3회 이상 환승, GTX-A 분리 구간, 1호선 열차 변경 분할, 제한 구간 페널티
- `data/TripSnapshotCodecTest` — JSON 왕복 보존(구간·환승 도보·출구·문·타임스탬프), 손상 JSON 방어, `ActiveTripStore`, 설정 저장·클램프, API 키 마스킹
- `api/SeoulArrivalParserTest` — 서울시 API 성공/빈 결과/키·서버 오류/깨진 JSON, 노선 선택·정렬
- `ocr/SignSummaryExtractorTest` — 출구 번호·노선·환승·방면 추출과 한국어 요약, 빈 텍스트 폴백
- `audio/AmbientVolumeMathTest` — 조용/시끄러움 매핑, 데드밴드, 최대 스텝, RMS dB
- `util/MiniJsonTest` — JSON 파서/직렬화 왕복, 이스케이프·유니코드, 오류 처리

---

## 🔑 서울시 실시간 도착 API 키 넣는 법

1. [서울 열린데이터광장](https://data.seoul.go.kr) 에서 **실시간 지하철 도착 정보** API 인증키를 발급받습니다.
2. 앱 → **설정 → 🛰️ 서울시 실시간 도착 API 키** 에 붙여넣고 **저장**.
3. 홈 탭 **실시간 도착 조회** 에서 역 이름을 입력하고 **조회**(또는 키보드 검색), 또는 대표 경로에서 **출발** 을 누르면 됩니다. 입력창에 `도봉산 가산디지털단지` 처럼 두 역을 쓰면 바로 **길찾기** 탭으로 넘어갑니다.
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
- **내장 출구·빠른 환승·문 방향·구간 초·엘리베이터 힌트**는 v1.0.0 에서 수기로 넣은 주요 역(도봉산·창동·서울역·강남·잠실·사당·고속터미널·김포공항 등)만 큐레이션 데이터이고, v2.0.0 에서 새로 들어온 역은 출구는 `1번 출구`, 문 방향은 `왼쪽`, 엘리베이터 정보 없음으로 표시되는 샘플 수준입니다. 실제 이동 시에는 역 안내판을 함께 확인하세요.
- **v2.0.0 노선 그래프 출처**: 공공데이터포털 전국도시철도 역사/노선정보 표준데이터, 서울교통공사 도시철도 열차운행시각표(2026-06-16), 서울 열린데이터광장 역간/환승 소요시간을 가공한 공개 데이터(`minseok852/subway-etl`)를 바탕으로 하되, 아래 항목을 검증·보정했습니다. 노선별 역 집합은 `makka.co.kr` 노선도(국토교통부 시간표, 2026-12-15 기준)와 교차검증했고, 노선 색상은 코레일 「철도 사인류 설치 기준 매뉴얼」(위키백과 `틀:한국 철도 노선색`) 값을 사용합니다.
  - 경의중앙선: 디지털미디어시티–홍대입구 직결 오류를 실제 분기(디지털미디어시티–가좌–홍대입구 / 가좌–신촌–서울역)로 수정.
  - 1호선 광명 셔틀: 금천구청–광명 구간 시간을 실제 5분(300초)으로 보정.
  - 수인분당선: 청량리(K209) 추가(청량리–왕십리 구간은 경의중앙선 선로 공유). 경춘선: 청량리·회기·광운대 추가(광운대는 평일 1일 2회 망우선 직행).
  - 2호선 신촌과 경의중앙선 신촌(경의중앙선), 5호선 양평과 경의중앙선 양평(경의중앙선)은 **서로 다른 역**이라 환승으로 연결하지 않았습니다.
  - 자기부상철도(인천공항)는 요청 범위·첨부 노선도에 없어 제외했습니다.
- **GTX-A는 운정중앙~서울역(킨텍스·대곡·연신내·서울역)과 수서~동탄(성남·구성·동탄) 두 구간으로 분리**되어 있으며(삼성역 미개통), 노선 안에서 두 구간이 직접 이어지지 않습니다. 두 구간 사이는 일반 노선 환승으로 계산됩니다.
- **구간 소요 시간과 환승 도보 시간**은 공식 시각표·환승역거리 실측이 우선이고, 코레일 광역노선·지선 일부와 서울 열린데이터광장에 없는 환승 조합(대부분 다른 운영기관 환승)은 좌표·거리 기반 추정값입니다. 실제 열차·현장 안내와 다를 수 있습니다.
- **배차가 아주 긴 구간**(경춘선 광운대 평일 1일 2회, 수인분당선 청량리 평일 9회)은 노선 소속·역 배지는 유지하되, 경로 탐색에서는 큰 대기 페널티를 주어 일반 열차 경로가 우선 추천되게 했습니다.
- 표지판 OCR은 기기에 번들된 ML Kit 한국어 모델을 사용하므로 첫 사용 전에 모델이 앱에 포함돼 있습니다(네트워크 불필요).
- 실기기(GGS001 + 안드로이드 폰)에서의 전체 설치·주행 검증은 아직 하지 않았습니다. GitHub Actions에서 디버그 APK 빌드와 단위 테스트는 자동으로 검증됩니다.

package com.subwayglass.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.subwayglass.app.SubwayGlassApp
import com.subwayglass.app.api.SeoulArrivalParser
import com.subwayglass.app.api.SeoulParseResult
import com.subwayglass.app.audio.AdaptiveVolumeUiState
import com.subwayglass.app.data.AppSettings
import com.subwayglass.app.data.LegSpec
import com.subwayglass.app.data.LiveArrival
import com.subwayglass.app.data.QueryIntent
import com.subwayglass.app.data.QueryIntentParser
import com.subwayglass.app.data.SeoulSubwayDataset
import com.subwayglass.app.data.TripPlan
import com.subwayglass.app.data.TripSnapshot
import com.subwayglass.app.nav.DataMode
import com.subwayglass.app.nav.FontScale
import com.subwayglass.app.nav.NavEvent
import com.subwayglass.app.nav.NavPhase
import com.subwayglass.app.nav.NavSnapshot
import com.subwayglass.app.nav.NavigationEngine
import com.subwayglass.app.ocr.SignOcrOutcome
import com.subwayglass.app.ocr.SignSummary
import com.subwayglass.app.permissions.PermissionsUiState
import com.subwayglass.app.tts.Announcements
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class Notice(
    val id: Long,
    val text: String,
    val isError: Boolean = false,
)

data class LiveQueryUiState(
    val stationInput: String = "도봉산",
    val isLoading: Boolean = false,
    val arrivals: List<LiveArrival> = emptyList(),
    val message: String? = null,
    val isError: Boolean = false,
    val isEstimateFallback: Boolean = false,
    val lastQueriedStation: String = "",
    val lastQueriedAtMs: Long = 0L,
)

data class NavSessionUi(
    val snapshot: NavSnapshot,
    val isPractice: Boolean,
    val speed: Int,
    val offlineTest: Boolean,
    val lastSyncedAtMs: Long,
    val nowEpochMs: Long,
)

data class PracticeUiState(
    val selectedRouteId: String = SeoulSubwayDataset.sampleRoutes().first().id,
    val speed: Int = 5,
    val offlineTest: Boolean = false,
)

/** 길찾기 탭의 자동 길찾기 출발·도착 상태. 길잡이 탭 입력에서 바로 채울 수 있도록 ViewModel 이 들고 있다. */
data class RouteUiState(
    val fromStation: String = "도봉산",
    val toStation: String = "강남",
)

data class OcrUiState(
    val isScanning: Boolean = false,
    val rawText: String = "",
    val lines: List<String> = emptyList(),
    val summary: SignSummary? = null,
    val message: String? = null,
    val isError: Boolean = false,
)

class SubwayViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as SubwayGlassApp).container
    private val settingsRepository = container.settingsRepository
    private val activeTripStore = container.activeTripStore
    private val permissionsManager = container.permissionsManager
    private val seoulClient = container.seoulSubwayClient
    private val speechAnnouncer = container.speechAnnouncer
    private val signOcrManager = container.signOcrManager
    private val adaptiveVolumeController = container.adaptiveVolumeController
    private val vibration = container.vibrationHelper

    val settings: StateFlow<AppSettings> = settingsRepository.settings
    val permissionsState: StateFlow<PermissionsUiState> = permissionsManager.state
    val adaptiveVolumeState: StateFlow<AdaptiveVolumeUiState> = adaptiveVolumeController.state

    private val _liveQuery = MutableStateFlow(LiveQueryUiState())
    val liveQuery: StateFlow<LiveQueryUiState> = _liveQuery.asStateFlow()

    private val _routeUi = MutableStateFlow(RouteUiState())
    val routeUi: StateFlow<RouteUiState> = _routeUi.asStateFlow()

    private val _practiceUi = MutableStateFlow(PracticeUiState())
    val practiceUi: StateFlow<PracticeUiState> = _practiceUi.asStateFlow()

    private val _ocrUi = MutableStateFlow(OcrUiState())
    val ocrUi: StateFlow<OcrUiState> = _ocrUi.asStateFlow()

    private val _navSession = MutableStateFlow<NavSessionUi?>(null)
    val navSession: StateFlow<NavSessionUi?> = _navSession.asStateFlow()

    private val _notice = MutableStateFlow<Notice?>(null)
    val notice: StateFlow<Notice?> = _notice.asStateFlow()

    private var noticeSeq = 0L

    // ---------------------------------------------------------------- session internals

    private var engine: NavigationEngine? = null
    private var tickerJob: Job? = null
    private var sessionIsPractice: Boolean = false
    private var sessionSpeed: Int = 1
    private var sessionOfflineTest: Boolean = false
    private var sessionLastSyncedAtMs: Long = 0L
    private var sessionSyncInFlight: Boolean = false
    private var sessionAccumMs: Double = 0.0
    private var lastPersistAtMs: Long = 0L
    private var completedHandled: Boolean = false

    init {
        applySettingsToSystems()
        restoreActiveTripIfAny()
    }

    // ---------------------------------------------------------------- settings

    fun setFontScale(scale: FontScale) {
        updateSettings { it.copy(fontScale = scale) }
    }

    fun setTtsEnabled(enabled: Boolean) {
        updateSettings { it.copy(ttsEnabled = enabled) }
    }

    fun setSpeechRate(rate: Float) {
        updateSettings { it.copy(speechRate = rate) }
    }

    fun setAdaptiveVolumeEnabled(enabled: Boolean) {
        updateSettings { it.copy(adaptiveVolumeEnabled = enabled) }
        postNotice(
            if (enabled) "적응형 주변 소음 볼륨을 켰어요. 마이크 권한이 필요해요."
            else "적응형 볼륨을 껐어요. 원래 볼륨으로 되돌렸어요.",
        )
    }

    fun setKeepScreenOn(enabled: Boolean) {
        updateSettings { it.copy(keepScreenOn = enabled) }
    }

    fun setAccessibilityElevatorFirst(enabled: Boolean) {
        updateSettings { it.copy(accessibilityElevatorFirst = enabled) }
    }

    fun saveApiKey(rawKey: String) {
        val key = rawKey.trim()
        updateSettings { it.copy(apiKey = key) }
        if (key.isEmpty()) {
            postNotice("서울시 API 키를 지웠어요. 예상 모드로만 안내합니다.")
        } else {
            postNotice("서울시 API 키를 저장했어요 (${com.subwayglass.app.util.Secrets.mask(key)}).")
        }
    }

    fun clearApiKey() {
        updateSettings { it.copy(apiKey = "") }
        postNotice("서울시 API 키를 지웠어요.")
    }

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        settingsRepository.update(transform)
        applySettingsToSystems()
    }

    private fun applySettingsToSystems() {
        val s = settingsRepository.settings.value
        speechAnnouncer.setEnabled(s.ttsEnabled)
        speechAnnouncer.setSpeechRate(s.speechRate)
        adaptiveVolumeController.applyEnabled(s.adaptiveVolumeEnabled, viewModelScope)
    }

    // ---------------------------------------------------------------- permissions

    fun refreshPermissions() {
        permissionsManager.refresh()
        adaptiveVolumeController.applyEnabled(settingsRepository.settings.value.adaptiveVolumeEnabled, viewModelScope)
    }

    fun onPermissionResults(
        results: Map<String, Boolean>,
        shouldShowRationale: Map<String, Boolean>,
    ) {
        permissionsManager.onPermissionResults(results, shouldShowRationale)
        adaptiveVolumeController.applyEnabled(settingsRepository.settings.value.adaptiveVolumeEnabled, viewModelScope)
    }

    // ---------------------------------------------------------------- live arrival query

    fun setLiveStationInput(text: String) {
        _liveQuery.update { it.copy(stationInput = text) }
    }

    // ---------------------------------------------------------------- route tab state

    fun setRouteFrom(station: String) {
        _routeUi.update { it.copy(fromStation = station) }
    }

    fun setRouteTo(station: String) {
        _routeUi.update { it.copy(toStation = station) }
    }

    fun swapRouteStations() {
        _routeUi.update { it.copy(fromStation = it.toStation, toStation = it.fromStation) }
    }

    fun setRouteStations(from: String, to: String) {
        _routeUi.value = RouteUiState(fromStation = from, toStation = to)
    }

    /**
     * 길잡이 탭 상단 입력창의 조회 버튼 · 키보드 검색 동작 (v2.1.0).
     * - 한 역([QueryIntent.ArrivalLookup]): 정식 역 이름으로 맞춘 뒤 실시간 도착 조회 → false
     * - 두 역([QueryIntent.RouteSearch]): 길찾기 탭의 출발·도착을 채우고 true → 화면이 길찾기 탭으로 전환
     * - 못 찾음([QueryIntent.Unknown]): 친절한 안내만 남김 → false
     *
     * @return true면 길찾기 탭으로 넘어가야 한다.
     */
    fun submitLiveQuery(): Boolean {
        val raw = _liveQuery.value.stationInput.trim()
        if (raw.isEmpty()) {
            _liveQuery.update { it.copy(message = "역 이름을 입력해 주세요.", isError = true) }
            return false
        }
        return when (val intent = QueryIntentParser.parse(raw)) {
            is QueryIntent.RouteSearch -> {
                setRouteStations(intent.fromStation, intent.toStation)
                postNotice("${intent.fromStation} → ${intent.toStation} 길찾기로 바로 넘어왔어요.")
                true
            }
            is QueryIntent.ArrivalLookup -> {
                if (_liveQuery.value.stationInput != intent.station) {
                    _liveQuery.update { it.copy(stationInput = intent.station) }
                }
                queryLiveArrivals()
                false
            }
            is QueryIntent.Unknown -> {
                _liveQuery.update {
                    it.copy(
                        isLoading = false,
                        arrivals = emptyList(),
                        isEstimateFallback = false,
                        isError = false,
                        message = "‘$raw’ 역을 찾지 못했어요. 역 이름 하나(예: 도봉산) 또는 두 역(예: 도봉산 가산디지털단지)을 입력해 주세요.",
                    )
                }
                false
            }
        }
    }

    fun queryLiveArrivals() {
        val station = _liveQuery.value.stationInput.trim()
        if (station.isEmpty()) {
            _liveQuery.update { it.copy(message = "역 이름을 입력해 주세요.", isError = true) }
            return
        }
        val apiKey = settingsRepository.settings.value.apiKey
        if (apiKey.isBlank()) {
            _liveQuery.update {
                it.copy(
                    isLoading = false,
                    arrivals = emptyList(),
                    isEstimateFallback = true,
                    isError = false,
                    message = "서울시 API 키가 없어 예상 안내만 보여요. 설정에서 키를 입력해 주세요.",
                    lastQueriedStation = station,
                    lastQueriedAtMs = System.currentTimeMillis(),
                )
            }
            return
        }
        _liveQuery.update { it.copy(isLoading = true, message = null, isError = false) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { seoulClient.fetchArrivals(apiKey, station) }
            val now = System.currentTimeMillis()
            when (result) {
                is SeoulParseResult.Success -> _liveQuery.update {
                    it.copy(
                        isLoading = false,
                        arrivals = result.arrivals,
                        message = "실시간 도착 정보 ${result.arrivals.size}건을 불러왔어요.",
                        isError = false,
                        isEstimateFallback = false,
                        lastQueriedStation = station,
                        lastQueriedAtMs = now,
                    )
                }
                is SeoulParseResult.Empty -> _liveQuery.update {
                    it.copy(
                        isLoading = false,
                        arrivals = emptyList(),
                        message = "${result.message} · 예상 안내로 확인해 주세요.",
                        isError = false,
                        isEstimateFallback = true,
                        lastQueriedStation = station,
                        lastQueriedAtMs = now,
                    )
                }
                is SeoulParseResult.Error -> _liveQuery.update {
                    it.copy(
                        isLoading = false,
                        arrivals = emptyList(),
                        message = "${result.message} · 예상 안내로 확인해 주세요.",
                        isError = true,
                        isEstimateFallback = true,
                        lastQueriedStation = station,
                        lastQueriedAtMs = now,
                    )
                }
            }
        }
    }

    // ---------------------------------------------------------------- trip start

    fun startLiveTrip(plan: TripPlan) {
        val cleanPlan = plan.copy(isPractice = false)
        sessionIsPractice = false
        sessionSpeed = 1
        sessionOfflineTest = false
        sessionLastSyncedAtMs = 0L
        sessionSyncInFlight = false
        sessionAccumMs = 0.0
        completedHandled = false
        val eng = NavigationEngine(cleanPlan, initialMode = DataMode.ESTIMATE)
        engine = eng
        val events = eng.start(waitSeconds = ESTIMATE_INITIAL_WAIT_SEC)
        handleEvents(eng, events)
        publishSession(eng)
        persistSnapshot(eng, force = true)
        restartTicker()

        if (settingsRepository.settings.value.apiKey.isBlank()) {
            postNotice("서울시 API 키가 없어 예상 모드로 안내합니다. 설정에서 키를 넣으면 실시간 도착 정보를 써요.")
        } else {
            postNotice("실시간 도착 정보를 확인하는 중이에요…")
            triggerResync(auto = false)
        }
    }

    fun startCustomTrip(specs: List<LegSpec>) {
        val plan = SeoulSubwayDataset.buildTrip(
            id = "custom-${System.currentTimeMillis()}",
            title = specs.joinToString(" → ") { "${it.fromStation}→${it.toStation}" },
            specs = specs,
        )
        if (plan == null) {
            postNotice("경로를 만들 수 없어요. 같은 노선에서 서로 다른 두 역을 골라 주세요.", isError = true)
            return
        }
        startLiveTrip(plan)
    }

    // ---------------------------------------------------------------- practice mode

    fun selectPracticeRoute(routeId: String) {
        _practiceUi.update { it.copy(selectedRouteId = routeId) }
    }

    fun setPracticeSpeed(speed: Int) {
        val clamped = when {
            speed <= 1 -> 1
            speed <= 5 -> 5
            else -> 15
        }
        _practiceUi.update { it.copy(speed = clamped) }
        if (sessionIsPractice) {
            sessionSpeed = clamped
            engine?.let { publishSession(it) }
        }
    }

    fun setPracticeOfflineTest(enabled: Boolean) {
        _practiceUi.update { it.copy(offlineTest = enabled) }
        if (sessionIsPractice) {
            sessionOfflineTest = enabled
            engine?.let { eng ->
                eng.setMode(if (enabled) DataMode.OFFLINE else DataMode.LIVE)
                publishSession(eng)
                persistNothingForPractice()
            }
            postNotice(if (enabled) "연결 끊김 테스트: 예상 (연결 끊김) 모드로 전환했어요." else "실시간 (연습) 모드로 복귀했어요.")
        }
    }

    fun startPractice(plan: TripPlan? = null) {
        if (engine != null && !sessionIsPractice) {
            // 실전 여정 스냅샷을 연습으로 덮어쓰지 않도록 저장된 진행을 정리한다.
            activeTripStore.clear()
        }
        val state = _practiceUi.value
        val route = (plan ?: SeoulSubwayDataset.sampleRoute(state.selectedRouteId)
            ?: SeoulSubwayDataset.sampleRoutes().first()).copy(isPractice = true)
        sessionIsPractice = true
        sessionSpeed = state.speed
        sessionOfflineTest = state.offlineTest
        sessionLastSyncedAtMs = System.currentTimeMillis()
        sessionSyncInFlight = false
        sessionAccumMs = 0.0
        completedHandled = false
        val eng = NavigationEngine(
            route,
            initialMode = if (state.offlineTest) DataMode.OFFLINE else DataMode.LIVE,
        )
        engine = eng
        val events = eng.start(waitSeconds = PRACTICE_WAIT_SEC)
        handleEvents(eng, events)
        publishSession(eng)
        restartTicker()
    }

    // ---------------------------------------------------------------- session controls

    fun resyncNow() {
        val eng = engine ?: return
        if (sessionIsPractice) {
            sessionOfflineTest = false
            _practiceUi.update { it.copy(offlineTest = false) }
            eng.onSyncSucceeded()
            sessionLastSyncedAtMs = System.currentTimeMillis()
            publishSession(eng)
            postNotice("실시간 (연습) 모드로 다시 연결했어요.")
            return
        }
        triggerResync(auto = false)
    }

    fun boardNextLegNow() {
        val eng = engine ?: return
        val events = eng.boardNextLegNow()
        if (events.isNotEmpty()) {
            handleEvents(eng, events)
            publishSession(eng)
            persistSnapshot(eng, force = true)
        }
    }

    fun confirmArrival() {
        val eng = engine ?: return
        val events = eng.confirmArrival()
        if (events.isNotEmpty()) {
            handleEvents(eng, events)
            publishSession(eng)
        }
    }

    /** HUD `◀ 이전 역` (v2.2.0): 현재 구간에서 한 정거장 뒤로 되돌린다. */
    fun stepToPreviousStation() {
        val eng = engine ?: return
        val before = eng.snapshot()
        val events = eng.stepToPreviousStation()
        val after = eng.snapshot()
        if (events.isEmpty() && after.stopIndex == before.stopIndex && after.phase == before.phase) return
        if (events.isNotEmpty()) handleEvents(eng, events)
        publishSession(eng)
        persistSnapshot(eng, force = true)
        speakManualJump(after, movedBack = true)
    }

    /** HUD `다음 역 ▶` (v2.2.0): 현재 구간에서 한 정거장 앞으로 건너뛴다. */
    fun skipToNextStation() {
        val eng = engine ?: return
        val before = eng.snapshot()
        val events = eng.skipToNextStation()
        val after = eng.snapshot()
        if (events.isEmpty() && after.stopIndex == before.stopIndex && after.phase == before.phase) return
        if (events.isNotEmpty()) handleEvents(eng, events)
        publishSession(eng)
        persistSnapshot(eng, force = true)
        val alertSpoken = events.any {
            it is NavEvent.OneStopBefore || it is NavEvent.Arrived || (sessionIsPractice && it is NavEvent.Boarded)
        }
        if (!alertSpoken) speakManualJump(after, movedBack = false)
    }

    private fun speakManualJump(snap: NavSnapshot, movedBack: Boolean) {
        if (snap.phase != NavPhase.CRUISING && snap.phase != NavPhase.ONE_STOP_BEFORE) return
        val text = if (movedBack) {
            Announcements.steppedBackTo(snap.currentStationName, snap.nextStopName)
        } else {
            Announcements.jumpedTo(snap.currentStationName, snap.nextStopName)
        }
        speak(text)
    }

    fun stopSession() {
        tickerJob?.cancel()
        tickerJob = null
        val wasPractice = sessionIsPractice
        engine = null
        _navSession.value = null
        sessionSyncInFlight = false
        speechAnnouncer.stop()
        if (!wasPractice) activeTripStore.clear()
    }

    fun speakStatusNow() {
        val eng = engine ?: return
        speak(com.subwayglass.app.nav.StatusReadout.build(eng.snapshot()))
    }

    fun testVoice() {
        val s = settingsRepository.settings.value
        speechAnnouncer.setSpeechRate(s.speechRate)
        speechAnnouncer.speakTest("지하철 글래스 음성 테스트입니다. 다음 역은 창동역입니다. 내릴 준비 하세요.")
    }

    fun speakOcrSummary() {
        val summary = _ocrUi.value.summary ?: return
        speak(Announcements.ocrResult(summary.conciseKorean))
    }

    // ---------------------------------------------------------------- OCR

    fun scanSignImage(uri: Uri) {
        _ocrUi.value = OcrUiState(isScanning = true)
        viewModelScope.launch {
            when (val outcome = signOcrManager.scanFromUri(uri)) {
                is SignOcrOutcome.Success -> {
                    _ocrUi.value = OcrUiState(
                        isScanning = false,
                        rawText = outcome.rawText,
                        lines = outcome.lines,
                        summary = outcome.summary,
                    )
                    speak(Announcements.ocrResult(outcome.summary.conciseKorean))
                }
                is SignOcrOutcome.Error -> {
                    _ocrUi.value = OcrUiState(isScanning = false, message = outcome.message, isError = true)
                }
            }
        }
    }

    fun clearOcr() {
        _ocrUi.value = OcrUiState()
    }

    // ---------------------------------------------------------------- notice

    fun dismissNotice() {
        _notice.value = null
    }

    private fun postNotice(text: String, isError: Boolean = false) {
        _notice.value = Notice(id = ++noticeSeq, text = text, isError = isError)
    }

    // ---------------------------------------------------------------- ticker

    private fun restartTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            var lastMs = System.currentTimeMillis()
            while (isActive && engine != null) {
                delay(200L)
                val now = System.currentTimeMillis()
                val dt = (now - lastMs).coerceIn(0L, 1000L)
                lastMs = now
                advanceSession(dt)
            }
        }
    }

    private fun advanceSession(dtMs: Long) {
        val eng = engine ?: return
        val multiplier = if (sessionIsPractice) sessionSpeed else 1
        sessionAccumMs += dtMs.toDouble() * multiplier
        val events = mutableListOf<NavEvent>()
        var steps = 0
        while (sessionAccumMs >= 1000.0 && steps < 120) {
            sessionAccumMs -= 1000.0
            steps++
            events += eng.tick(1)
            if (eng.phase == NavPhase.COMPLETED) {
                sessionAccumMs = 0.0
                break
            }
        }
        if (events.isNotEmpty()) handleEvents(eng, events)
        maybeAutoResync(eng)
        publishSession(eng)
        if (eng.phase == NavPhase.COMPLETED) {
            if (!completedHandled) {
                completedHandled = true
                if (!sessionIsPractice) activeTripStore.clear()
            }
        } else {
            persistSnapshot(eng, force = false)
        }
    }

    private fun handleEvents(eng: NavigationEngine, events: List<NavEvent>) {
        for (event in events) {
            when (event) {
                is NavEvent.Boarded -> {
                    if (sessionIsPractice) {
                        val leg = eng.currentLeg()
                        speak(Announcements.boarded(leg.line, leg.directionLabel))
                    }
                }
                is NavEvent.OneStopBefore -> {
                    vibration.gentleWarning()
                    speak(Announcements.oneStopBefore(event.stationName))
                    persistSnapshot(eng, force = true)
                }
                is NavEvent.Arrived -> {
                    vibration.arrivalDouble()
                    if (event.isFinal) {
                        speak(Announcements.arrived(event.stationName))
                    } else {
                        speak(Announcements.transferArrived(event.stationName, event.nextLine ?: event.line))
                    }
                    persistSnapshot(eng, force = true)
                }
                NavEvent.Completed -> {
                    speak(Announcements.completed())
                    if (!sessionIsPractice) activeTripStore.clear()
                    completedHandled = true
                }
            }
        }
    }

    private fun speak(text: String) {
        val s = settingsRepository.settings.value
        if (!s.ttsEnabled) return
        speechAnnouncer.setSpeechRate(s.speechRate)
        speechAnnouncer.speak(text)
    }

    // ---------------------------------------------------------------- resync

    private fun maybeAutoResync(eng: NavigationEngine) {
        if (sessionIsPractice) return
        if (eng.mode != DataMode.LIVE) return
        if (sessionSyncInFlight) return
        val now = System.currentTimeMillis()
        if (sessionLastSyncedAtMs > 0L && now - sessionLastSyncedAtMs >= AUTO_RESYNC_INTERVAL_MS) {
            triggerResync(auto = true)
        }
    }

    private fun triggerResync(auto: Boolean) {
        val eng = engine ?: return
        if (sessionIsPractice || sessionSyncInFlight) return
        val apiKey = settingsRepository.settings.value.apiKey
        if (apiKey.isBlank()) {
            if (!auto) {
                eng.setMode(DataMode.ESTIMATE)
                publishSession(eng)
                postNotice("서울시 API 키가 없어 예상 모드로 안내합니다.")
            }
            return
        }
        val snap = eng.snapshot()
        val stationName = when (snap.phase) {
            NavPhase.WAITING_TRAIN -> snap.currentStationName
            else -> snap.alightStationName
        }
        val line = when (snap.phase) {
            NavPhase.TRANSFER -> snap.nextLine ?: snap.legLine
            else -> snap.legLine
        }
        sessionSyncInFlight = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { seoulClient.fetchArrivals(apiKey, stationName) }
            sessionSyncInFlight = false
            val currentEngine = engine ?: return@launch
            val beforeMode = currentEngine.mode
            when (result) {
                is SeoulParseResult.Success -> {
                    currentEngine.onSyncSucceeded()
                    sessionLastSyncedAtMs = System.currentTimeMillis()
                    if (currentEngine.phase == NavPhase.WAITING_TRAIN) {
                        val next = SeoulArrivalParser.nextArrivalSeconds(result.arrivals, line)
                        if (next != null) currentEngine.applyLiveWait(next.coerceAtLeast(5))
                    }
                    publishSession(currentEngine)
                    persistSnapshot(currentEngine, force = true)
                    if (!auto) {
                        postNotice("실시간 도착 정보를 연결했어요 (${stationName} · ${line.label}).")
                    } else if (beforeMode != DataMode.LIVE) {
                        postNotice("실시간 연결이 복구됐어요.")
                    }
                }
                is SeoulParseResult.Empty -> {
                    currentEngine.onSyncFailed()
                    publishSession(currentEngine)
                    if (!auto || beforeMode != currentEngine.mode) {
                        postNotice("${result.message} · ${currentEngine.mode.badge} 모드로 계속 안내해요.")
                    }
                }
                is SeoulParseResult.Error -> {
                    currentEngine.onSyncFailed()
                    publishSession(currentEngine)
                    if (!auto || beforeMode != currentEngine.mode) {
                        postNotice("${result.message} · ${currentEngine.mode.badge} 모드로 계속 안내해요.")
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- publish & persistence

    private fun publishSession(eng: NavigationEngine) {
        _navSession.value = NavSessionUi(
            snapshot = eng.snapshot(),
            isPractice = sessionIsPractice,
            speed = sessionSpeed,
            offlineTest = sessionOfflineTest,
            lastSyncedAtMs = sessionLastSyncedAtMs,
            nowEpochMs = System.currentTimeMillis(),
        )
    }

    private fun persistSnapshot(eng: NavigationEngine, force: Boolean) {
        if (sessionIsPractice) return
        val now = System.currentTimeMillis()
        if (!force && now - lastPersistAtMs < PERSIST_INTERVAL_MS) return
        lastPersistAtMs = now
        val s = eng.snapshot()
        if (s.phase == NavPhase.COMPLETED) {
            activeTripStore.clear()
            return
        }
        activeTripStore.save(
            TripSnapshot(
                plan = s.trip,
                legIndex = s.legIndex,
                stopIndex = s.stopIndex,
                segmentElapsedSec = s.segmentElapsedSec,
                waitRemainingSec = s.waitRemainingSec,
                transferElapsedSec = s.transferElapsedSec,
                totalElapsedSec = s.totalElapsedSec,
                phase = s.phase,
                mode = s.mode,
                lastSyncedAtMs = sessionLastSyncedAtMs,
                savedAtMs = now,
            ),
        )
    }

    private fun persistNothingForPractice() {
        // 연습 모드는 로컬 스냅샷을 덮어쓰지 않는다.
    }

    private fun restoreActiveTripIfAny() {
        val snapshot = activeTripStore.load() ?: return
        if (snapshot.plan.legs.isEmpty() || snapshot.phase == NavPhase.COMPLETED) {
            activeTripStore.clear()
            return
        }
        val plan = snapshot.plan
        // 앱을 다시 열었을 때는 실시간 연결이 끊긴 상태로 보고 예상(연결 끊김) 안내를 이어간다.
        val restoreMode = if (snapshot.mode == DataMode.LIVE) DataMode.OFFLINE else snapshot.mode
        val eng = NavigationEngine(plan, restoreMode)
        eng.restore(
            legIndex = snapshot.legIndex,
            stopIndex = snapshot.stopIndex,
            phase = snapshot.phase,
            mode = restoreMode,
            waitRemainingSec = snapshot.waitRemainingSec,
            segmentElapsedSec = snapshot.segmentElapsedSec,
            transferElapsedSec = snapshot.transferElapsedSec,
            totalElapsedSec = snapshot.totalElapsedSec,
        )
        engine = eng
        sessionIsPractice = false
        sessionSpeed = 1
        sessionOfflineTest = false
        sessionLastSyncedAtMs = snapshot.lastSyncedAtMs
        sessionAccumMs = 0.0
        completedHandled = false
        publishSession(eng)
        restartTicker()
        postNotice("저장된 여정을 이어서 안내합니다 (${restoreMode.badge}). 동기화를 누르면 실시간으로 다시 연결해요.")
    }

    override fun onCleared() {
        super.onCleared()
        tickerJob?.cancel()
        adaptiveVolumeController.shutdown()
        signOcrManager.close()
        speechAnnouncer.shutdown()
    }

    companion object {
        const val ESTIMATE_INITIAL_WAIT_SEC = 120
        const val PRACTICE_WAIT_SEC = 12
        const val AUTO_RESYNC_INTERVAL_MS = 30_000L
        const val PERSIST_INTERVAL_MS = 2_000L
    }
}

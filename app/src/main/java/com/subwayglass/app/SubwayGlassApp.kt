package com.subwayglass.app

import android.app.Application
import android.content.Context
import com.subwayglass.app.api.SeoulSubwayClient
import com.subwayglass.app.audio.AdaptiveVolumeController
import com.subwayglass.app.data.ActiveTripStore
import com.subwayglass.app.data.SeoulSubwayDataset
import com.subwayglass.app.data.SettingsRepository
import com.subwayglass.app.ocr.SignOcrManager
import com.subwayglass.app.permissions.PermissionsManager
import com.subwayglass.app.tts.SpeechAnnouncer
import com.subwayglass.app.util.SharedPrefsKeyValueStore
import com.subwayglass.app.util.VibrationHelper

/** 수동 DI 컨테이너 — 작은 앱이라 DI 프레임워크 없이 구성한다. */
class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext

    val settingsRepository: SettingsRepository =
        SettingsRepository(SharedPrefsKeyValueStore.create(appContext, "subway_glass_settings"))
    val activeTripStore: ActiveTripStore =
        ActiveTripStore(SharedPrefsKeyValueStore.create(appContext, "subway_glass_active_trip"))
    val permissionsManager: PermissionsManager = PermissionsManager(appContext)
    val seoulSubwayClient: SeoulSubwayClient = SeoulSubwayClient()
    val speechAnnouncer: SpeechAnnouncer = SpeechAnnouncer(appContext)
    val signOcrManager: SignOcrManager = SignOcrManager(appContext)
    val adaptiveVolumeController: AdaptiveVolumeController = AdaptiveVolumeController(appContext)
    val vibrationHelper: VibrationHelper = VibrationHelper(appContext)
}

class SubwayGlassApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // 수도권 전 노선 그래프(assets/seoul_subway_graph.json)를 앱 시작 시 한 번만 읽는다.
        runCatching { SeoulSubwayDataset.loadFromAssets(this) }
            .onFailure { android.util.Log.e("SubwayGlass", "내장 지하철 데이터셋 로드 실패", it) }
        container = AppContainer(this)
    }
}

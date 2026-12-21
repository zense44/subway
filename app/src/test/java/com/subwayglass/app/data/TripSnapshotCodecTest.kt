package com.subwayglass.app.data

import com.subwayglass.app.nav.DataMode
import com.subwayglass.app.nav.NavPhase
import com.subwayglass.app.nav.NavigationEngine
import com.subwayglass.app.util.InMemoryKeyValueStore
import com.subwayglass.app.util.Secrets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TripSnapshotCodecTest {

    private fun samplePlan(): TripPlan = SeoulSubwayDataset.buildTrip(
        id = "snapshot-plan",
        title = "도봉산 → 건대입구 → 잠실",
        specs = listOf(
            LegSpec(SubwayLine.LINE7, "도봉산", "건대입구"),
            LegSpec(SubwayLine.LINE2, "건대입구", "잠실"),
        ),
    )!!

    @Test
    fun snapshotJsonRoundTripPreservesEverything() {
        val engine = NavigationEngine(samplePlan(), DataMode.LIVE)
        engine.start(20)
        engine.tick(20)
        engine.tick(150)
        val snap = engine.snapshot()
        val original = TripSnapshot(
            plan = snap.trip,
            legIndex = snap.legIndex,
            stopIndex = snap.stopIndex,
            segmentElapsedSec = snap.segmentElapsedSec,
            waitRemainingSec = snap.waitRemainingSec,
            transferElapsedSec = snap.transferElapsedSec,
            totalElapsedSec = snap.totalElapsedSec,
            phase = snap.phase,
            mode = DataMode.OFFLINE,
            lastSyncedAtMs = 1_766_000_000_000L,
            savedAtMs = 1_766_000_120_000L,
        )
        val json = TripSnapshotCodec.encode(original)
        val decoded = TripSnapshotCodec.decode(json)
        assertNotNull(decoded)
        assertEquals(original, decoded)
        assertEquals("도봉산 → 건대입구 → 잠실", decoded!!.plan.title)
        assertEquals(DataMode.OFFLINE, decoded.mode)
        assertEquals(1_766_000_000_000L, decoded.lastSyncedAtMs)
        // 환승 도보·출구·문 방향 같은 힌트도 그대로 살아 있다
        val secondLeg = decoded.plan.legs[1]
        assertEquals(4, secondLeg.transferWalkMinutes)
        assertEquals("3-1", decoded.plan.legs[0].alightingStation.fastTransferCarDoor)
        assertEquals("3번 출구", secondLeg.alightingStation.recommendedExit)
        assertEquals(DoorSide.RIGHT, secondLeg.alightingStation.doorSide)
        assertEquals(TripLeg.DEFAULT_TRAIN_OFFSETS_SEC, secondLeg.transferNextTrainOffsetsSec)
    }

    @Test
    fun snapshotRoundTripPreservesNullHints() {
        val plan = SeoulSubwayDataset.buildLeg(SubwayLine.LINE9, "김포공항", "고속터미널")?.let {
            TripPlan(id = "single", title = "김포공항 → 고속터미널", legs = listOf(it))
        }!!
        val original = TripSnapshot(
            plan = plan,
            phase = NavPhase.TRANSFER,
            mode = DataMode.ESTIMATE,
            transferElapsedSec = 75,
        )
        val decoded = TripSnapshotCodec.decode(TripSnapshotCodec.encode(original))!!
        assertEquals(original, decoded)
        assertNull(decoded.plan.legs[0].transferFastCarDoor)
        assertNull(decoded.plan.legs[0].boardingStation.fastTransferCarDoor)
    }

    @Test
    fun invalidJsonReturnsNull() {
        assertNull(TripSnapshotCodec.decode("not json"))
        assertNull(TripSnapshotCodec.decode("{}"))
        assertNull(TripSnapshotCodec.decode("""{"plan":{"legs":[]}}"""))
    }

    @Test
    fun activeTripStoreSavesLoadsAndClears() {
        val store = InMemoryKeyValueStore()
        val activeStore = ActiveTripStore(store)
        assertNull(activeStore.load())
        val snapshot = TripSnapshot(
            plan = samplePlan(),
            legIndex = 1,
            stopIndex = 2,
            phase = NavPhase.CRUISING,
            mode = DataMode.OFFLINE,
            segmentElapsedSec = 30,
            lastSyncedAtMs = 1234L,
            savedAtMs = 5678L,
        )
        activeStore.save(snapshot)
        assertTrue(store.getString(ActiveTripStore.KEY)!!.contains("snapshot-plan"))
        val loaded = activeStore.load()
        assertEquals(snapshot, loaded)
        activeStore.clear()
        assertNull(activeStore.load())
    }

    @Test
    fun settingsRepositoryDefaultsPersistAndClamp() {
        val store = InMemoryKeyValueStore()
        val repo = SettingsRepository(store)
        val defaults = repo.settings.value
        assertEquals(AppSettings(), defaults)
        assertEquals("보통", defaults.fontScale.label)
        assertTrue(defaults.ttsEnabled)
        assertTrue(defaults.keepScreenOn)
        assertFalse(defaults.adaptiveVolumeEnabled)
        assertFalse(defaults.accessibilityElevatorFirst)
        assertEquals("", defaults.apiKey)

        repo.update {
            it.copy(
                fontScale = com.subwayglass.app.nav.FontScale.XLARGE,
                ttsEnabled = false,
                speechRate = 9.0f,
                adaptiveVolumeEnabled = true,
                keepScreenOn = false,
                accessibilityElevatorFirst = true,
                apiKey = "  sample-key-1234  ",
            )
        }
        val updated = repo.settings.value
        assertEquals(com.subwayglass.app.nav.FontScale.XLARGE, updated.fontScale)
        assertFalse(updated.ttsEnabled)
        assertEquals(AppSettings.MAX_SPEECH_RATE, updated.speechRate, 0.001f)
        assertTrue(updated.adaptiveVolumeEnabled)
        assertFalse(updated.keepScreenOn)
        assertTrue(updated.accessibilityElevatorFirst)
        assertEquals("sample-key-1234", updated.apiKey)

        // 같은 저장소에서 새 Repository 를 만들어도 설정이 살아 있다
        val reloaded = SettingsRepository(store).settings.value
        assertEquals(updated, reloaded)

        repo.setApiKey("")
        assertEquals("", SettingsRepository(store).settings.value.apiKey)
    }

    @Test
    fun secretsMaskingNeverShowsFullKey() {
        assertEquals("", Secrets.mask(""))
        assertEquals("••••", Secrets.mask("ab12"))
        assertEquals("••••1234", Secrets.mask("sample-key-1234"))
        assertFalse(Secrets.mask("sample-key-1234").contains("sample"))
        assertTrue(Secrets.isConfigured("  key "))
        assertFalse(Secrets.isConfigured("   "))
    }
}

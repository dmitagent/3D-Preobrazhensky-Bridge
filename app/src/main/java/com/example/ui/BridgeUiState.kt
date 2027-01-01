package com.example.ui

import com.example.data.AppLanguage
import com.example.gl.Vec3

enum class CameraPreset(
    val target: Vec3,
    val distance: Float,
    val azimuthDeg: Float,
    val elevationDeg: Float,
) {
    PANORAMA(Vec3(0f, 22f, 0f), 430f, 26f, 16f),
    PROFILE(Vec3(0f, 27f, 0f), 490f, 0f, 6f),
    UNDER_ARCH(Vec3(-58f, 18f, 0f), 112f, 52f, -3f),
    TWO_DECKS(Vec3(12f, 44f, 0f), 120f, 76f, 9f),
    KHORTYTSIA(Vec3(-40f, 26f, 0f), 310f, -52f, 15f),
    DRONE_TOUR(Vec3(0f, 24f, 0f), 380f, 20f, 18f),
}

enum class RenderMode {
    REALISTIC,
    WIREFRAME,
    STRESS,
    CUTAWAY,
}

enum class LightingPreset(val hour: Float) {
    MORNING(7.4f),
    NOON(13.0f),
    SUNSET(18.6f),
    NIGHT(22.8f),
}

enum class ExpandPanel {
    NONE,
    LIGHTING,
    MODES,
}

data class LayerToggles(
    val showTrain: Boolean = true,
    val showTraffic: Boolean = true,
    val showWaterAndLandscape: Boolean = true,
    val showBargeAndBirds: Boolean = true,
    val showHotspots: Boolean = true,
    val autoSunCycle: Boolean = false,
    val gyroParallax: Boolean = false,
)

data class ProjectedPin(
    val id: String,
    val number: Int,
    val xPx: Float,
    val yPx: Float,
    val visible: Boolean,
)

data class BridgeUiState(
    val language: AppLanguage = AppLanguage.RU,
    val activePreset: CameraPreset = CameraPreset.PANORAMA,
    val renderMode: RenderMode = RenderMode.REALISTIC,
    val hourOfDay: Float = 18.2f, // iconic golden hour on first launch
    val waveIntensity: Float = 0.52f,
    val trafficSpeed: Float = 1.0f,
    val layers: LayerToggles = LayerToggles(),
    val expandPanel: ExpandPanel = ExpandPanel.NONE,
    val selectedHotspotId: String? = null,
    val showInfoSheet: Boolean = false,
    val hudHidden: Boolean = false,
    val currentTrainLoadTons: Int = 640,
    val currentRoadLoadTons: Int = 38,
    val activeSpanIndex: Int = 2,
    val projectedPins: List<ProjectedPin> = emptyList(),
)

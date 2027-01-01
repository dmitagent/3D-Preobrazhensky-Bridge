package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BridgeKnowledge
import com.example.gl.RenderConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BridgeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(BridgeUiState())
    val uiState: StateFlow<BridgeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                delay(50L)
                val state = _uiState.value
                if (state.layers.autoSunCycle) {
                    _uiState.update { cur ->
                        cur.copy(hourOfDay = (cur.hourOfDay + 0.045f) % 24f)
                    }
                }
            }
        }
    }

    fun setLanguage(language: com.example.data.AppLanguage) {
        _uiState.update { it.copy(language = language) }
    }

    fun toggleLanguage() {
        _uiState.update { cur ->
            val next = if (cur.language == com.example.data.AppLanguage.RU) {
                com.example.data.AppLanguage.EN
            } else {
                com.example.data.AppLanguage.RU
            }
            cur.copy(language = next)
        }
    }

    fun selectPreset(preset: CameraPreset) {
        _uiState.update {
            it.copy(
                activePreset = preset,
                selectedHotspotId = null,
            )
        }
    }

    fun onUserCameraMoved() {
        // Clear DRONE_TOUR active chip if user takes manual control
        if (_uiState.value.activePreset == CameraPreset.DRONE_TOUR) {
            _uiState.update { it.copy(activePreset = CameraPreset.PANORAMA) }
        }
    }

    fun setRenderMode(mode: RenderMode) {
        _uiState.update { it.copy(renderMode = mode) }
    }

    fun setHourOfDay(hour: Float) {
        _uiState.update {
            it.copy(
                hourOfDay = hour.coerceIn(0f, 24f),
                layers = it.layers.copy(autoSunCycle = false),
            )
        }
    }

    fun applyLightingPreset(preset: LightingPreset) {
        _uiState.update {
            it.copy(
                hourOfDay = preset.hour,
                layers = it.layers.copy(autoSunCycle = false),
            )
        }
    }

    fun setWaveIntensity(value: Float) {
        _uiState.update { it.copy(waveIntensity = value.coerceIn(0f, 1f)) }
    }

    fun setTrafficSpeed(value: Float) {
        _uiState.update { it.copy(trafficSpeed = value.coerceIn(0f, 2.5f)) }
    }

    fun toggleExpandPanel(panel: ExpandPanel) {
        _uiState.update { cur ->
            val next = if (cur.expandPanel == panel) ExpandPanel.NONE else panel
            cur.copy(expandPanel = next, selectedHotspotId = null)
        }
    }

    fun collapsePanels() {
        _uiState.update { it.copy(expandPanel = ExpandPanel.NONE) }
    }

    fun toggleHotspots() {
        _uiState.update { cur ->
            val newShow = !cur.layers.showHotspots
            cur.copy(
                layers = cur.layers.copy(showHotspots = newShow),
                selectedHotspotId = if (newShow) cur.selectedHotspotId else null,
            )
        }
    }

    fun updateLayers(transform: (LayerToggles) -> LayerToggles) {
        _uiState.update { cur ->
            val next = transform(cur.layers)
            cur.copy(
                layers = next,
                selectedHotspotId = if (next.showHotspots) cur.selectedHotspotId else null,
            )
        }
    }

    fun selectHotspot(id: String?) {
        _uiState.update {
            it.copy(
                selectedHotspotId = id,
                expandPanel = if (id != null) ExpandPanel.NONE else it.expandPanel,
            )
        }
    }

    fun setShowInfoSheet(show: Boolean) {
        _uiState.update {
            it.copy(
                showInfoSheet = show,
                expandPanel = if (show) ExpandPanel.NONE else it.expandPanel,
            )
        }
    }

    fun toggleHudHidden() {
        _uiState.update {
            it.copy(
                hudHidden = !it.hudHidden,
                expandPanel = ExpandPanel.NONE,
                selectedHotspotId = null,
            )
        }
    }

    fun updateProjectedPins(pins: List<ProjectedPin>) {
        _uiState.update { it.copy(projectedPins = pins) }
    }

    fun updateTelemetry(trainTons: Int, roadTons: Int, spanIndex: Int) {
        _uiState.update {
            it.copy(
                currentTrainLoadTons = trainTons,
                currentRoadLoadTons = roadTons,
                activeSpanIndex = spanIndex,
            )
        }
    }

    fun toRenderConfig(state: BridgeUiState): RenderConfig = RenderConfig(
        hourOfDay = state.hourOfDay,
        renderMode = state.renderMode,
        waveIntensity = state.waveIntensity,
        trafficSpeed = state.trafficSpeed,
        showTrain = state.layers.showTrain,
        showTraffic = state.layers.showTraffic,
        showWaterAndLandscape = state.layers.showWaterAndLandscape,
        showBargeAndBirds = state.layers.showBargeAndBirds,
        showHotspots = state.layers.showHotspots,
    )

    fun selectedHotspot() = BridgeKnowledge.hotspots.find { it.id == _uiState.value.selectedHotspotId }
}

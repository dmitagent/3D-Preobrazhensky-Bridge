package com.example

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.Display
import android.view.Surface
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BridgeKnowledge
import com.example.data.SnapshotHelper
import com.example.data.StringsProvider
import com.example.gl.BridgeGlRenderer
import com.example.gl.BridgeGlSurfaceView
import com.example.gl.OrbitCameraController
import com.example.ui.BridgeViewModel
import com.example.ui.BridgeViewport
import com.example.ui.CameraPreset
import com.example.ui.ExpandPanel
import com.example.ui.components.BottomControlDeck
import com.example.ui.components.BridgeInfoSheet
import com.example.ui.components.FloatingTopBar
import com.example.ui.components.HotspotDetailCard
import com.example.ui.theme.PreobrazhenskyBridgeTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: BridgeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
        )
        setContent {
            PreobrazhenskyBridgeTheme {
                BridgeAppScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun BridgeAppScreen(viewModel: BridgeViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val cameraController = remember { OrbitCameraController() }
    val glRenderer = remember {
        BridgeGlRenderer(
            camera = cameraController,
            onPinsProjected = { pins -> viewModel.updateProjectedPins(pins) },
            onTelemetryTick = { trainTons, roadTons, spanIdx ->
                viewModel.updateTelemetry(trainTons, roadTons, spanIdx)
            },
        )
    }
    val glSurfaceView = remember {
        BridgeGlSurfaceView(
            context = context,
            renderer = glRenderer,
            onDoubleTapReset = {
                viewModel.selectPreset(CameraPreset.PANORAMA)
                cameraController.flyToPreset(CameraPreset.PANORAMA)
            },
            onUserCameraInteract = {
                viewModel.onUserCameraMoved()
            },
        )
    }

    // Optional real hardware gravity/rotation-vector tilt parallax using DisplayManager rotation
    DisposableEffect(state.layers.gyroParallax, context) {
        if (!state.layers.gyroParallax) {
            cameraController.gyroAzOffset = 0f
            cameraController.gyroElOffset = 0f
            onDispose {}
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val displayManager = context.getSystemService(DisplayManager::class.java)
            val gravitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
                ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val rawX = event.values[0]
                    val rawY = event.values[1]
                    val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
                    val (gx, gy) = when (rotation) {
                        Surface.ROTATION_90 -> -rawY to rawX
                        Surface.ROTATION_180 -> -rawX to -rawY
                        Surface.ROTATION_270 -> rawY to -rawX
                        else -> rawX to rawY
                    }
                    // Gentle smoothed camera parallax (~±9 degrees)
                    val targetAz = (gx / 9.81f).coerceIn(-1f, 1f) * 9.5f
                    val targetEl = ((gy - 5.2f) / 9.81f).coerceIn(-1f, 1f) * 6.5f
                    cameraController.gyroAzOffset += (targetAz - cameraController.gyroAzOffset) * 0.08f
                    cameraController.gyroElOffset += (targetEl - cameraController.gyroElOffset) * 0.08f
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            if (gravitySensor != null && sensorManager != null) {
                sensorManager.registerListener(listener, gravitySensor, SensorManager.SENSOR_DELAY_GAME)
            }
            onDispose {
                sensorManager?.unregisterListener(listener)
                cameraController.gyroAzOffset = 0f
                cameraController.gyroElOffset = 0f
            }
        }
    }

    // Back button closes sheets, hotspot card, or expanded panel gracefully
    BackHandler(
        enabled = state.showInfoSheet || state.selectedHotspotId != null || state.expandPanel != ExpandPanel.NONE,
    ) {
        when {
            state.showInfoSheet -> viewModel.setShowInfoSheet(false)
            state.selectedHotspotId != null -> viewModel.selectHotspot(null)
            state.expandPanel != ExpandPanel.NONE -> viewModel.collapsePanels()
        }
    }

    val selectedHotspot = BridgeKnowledge.hotspots.find { it.id == state.selectedHotspotId }
    val strings = remember(state.language) { StringsProvider.get(state.language) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed interactive OpenGL 3D Bridge Viewport
        BridgeViewport(
            surfaceView = glSurfaceView,
            renderConfig = viewModel.toRenderConfig(state),
            pins = state.projectedPins,
            showPins = state.layers.showHotspots,
            hudHidden = state.hudHidden,
            selectedPinId = state.selectedHotspotId,
            strings = strings,
            onPinTap = { pinId ->
                val target = BridgeKnowledge.hotspots.find { it.id == pinId }
                if (target != null) {
                    viewModel.selectHotspot(pinId)
                    cameraController.flyTo(
                        newTarget = target.focusTarget,
                        newDistance = target.focusDistance,
                        newAzimuthDeg = target.focusAzimuthDeg,
                        newElevationDeg = target.focusElevationDeg,
                    )
                }
            },
        )

        // Floating Glass Top Bar
        FloatingTopBar(
            language = state.language,
            strings = strings,
            showPins = state.layers.showHotspots,
            hudHidden = state.hudHidden,
            renderMode = state.renderMode,
            hourOfDay = state.hourOfDay,
            trainLoadTons = state.currentTrainLoadTons,
            roadLoadTons = state.currentRoadLoadTons,
            activeSpanIndex = state.activeSpanIndex,
            onToggleLanguage = { viewModel.toggleLanguage() },
            onTogglePins = { viewModel.toggleHotspots() },
            onShareSnapshot = {
                val chooser = strings.shareChooserTitle
                val msg = strings.shareMessage
                val err = strings.snapshotError
                glSurfaceView.queueEvent {
                    glRenderer.requestSnapshot { bitmap ->
                        scope.launch {
                            if (bitmap == null || !SnapshotHelper.saveAndShareSnapshot(context, bitmap, chooser, msg)) {
                                Toast.makeText(
                                    context,
                                    err,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    }
                }
            },
            onResetCamera = {
                viewModel.selectPreset(CameraPreset.PANORAMA)
                cameraController.flyToPreset(CameraPreset.PANORAMA)
            },
            onToggleHud = { viewModel.toggleHudHidden() },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // Floating Detail Card when a 3D Hotspot Pin is selected
        AnimatedVisibility(
            visible = selectedHotspot != null && !state.hudHidden && !state.showInfoSheet,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 132.dp),
        ) {
            selectedHotspot?.let { hs ->
                HotspotDetailCard(
                    hotspot = hs,
                    language = state.language,
                    strings = strings,
                    onDismiss = { viewModel.selectHotspot(null) },
                )
            }
        }

        // Bottom Camera Presets, Expandable Controls & Primary Dock
        AnimatedVisibility(
            visible = !state.hudHidden,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            BottomControlDeck(
                state = state,
                strings = strings,
                onSelectPreset = { preset ->
                    viewModel.selectPreset(preset)
                    cameraController.flyToPreset(preset)
                },
                onToggleExpandPanel = { panel -> viewModel.toggleExpandPanel(panel) },
                onSetHour = { hour -> viewModel.setHourOfDay(hour) },
                onSelectLightingPreset = { preset -> viewModel.applyLightingPreset(preset) },
                onSetWaveIntensity = { value -> viewModel.setWaveIntensity(value) },
                onSetTrafficSpeed = { value -> viewModel.setTrafficSpeed(value) },
                onSetRenderMode = { mode -> viewModel.setRenderMode(mode) },
                onUpdateLayers = { transform -> viewModel.updateLayers(transform) },
                onOpenInfo = { viewModel.setShowInfoSheet(true) },
            )
        }

        // Full Engineering & History Modal Bottom Sheet
        if (state.showInfoSheet) {
            BridgeInfoSheet(
                language = state.language,
                strings = strings,
                onSelectLanguage = { lang -> viewModel.setLanguage(lang) },
                onDismiss = { viewModel.setShowInfoSheet(false) },
            )
        }
    }
}

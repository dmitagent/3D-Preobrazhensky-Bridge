package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.AppStrings
import com.example.gl.BridgeGlSurfaceView
import com.example.gl.RenderConfig
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPanelElevated
import com.example.ui.theme.SlateVoid
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun BridgeViewport(
    surfaceView: BridgeGlSurfaceView,
    renderConfig: RenderConfig,
    pins: List<ProjectedPin>,
    showPins: Boolean,
    hudHidden: Boolean,
    selectedPinId: String?,
    strings: AppStrings,
    onPinTap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    var showGestureHint by remember { mutableStateOf(true) }

    LaunchedEffect(renderConfig) {
        surfaceView.renderer.config = renderConfig
    }

    LaunchedEffect(Unit) {
        delay(4200L)
        showGestureHint = false
    }

    DisposableEffect(lifecycleOwner, surfaceView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> surfaceView.onResume()
                Lifecycle.Event.ON_PAUSE -> surfaceView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { surfaceView },
            modifier = Modifier
                .fillMaxSize()
                .testTag("bridge_gl_viewport"),
        )

        if (showPins && !hudHidden) {
            val halfTouchPx = with(density) { 24.dp.toPx() }
            pins.forEach { pin ->
                if (pin.visible) {
                    val isSelected = pin.id == selectedPinId
                    val pinScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.24f else 1.0f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "pin_scale_${pin.id}",
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (pin.xPx - halfTouchPx).roundToInt(),
                                    y = (pin.yPx - halfTouchPx).roundToInt(),
                                )
                            }
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .scale(pinScale)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = false, radius = 24.dp),
                                onClick = { onPinTap(pin.id) },
                            )
                            .testTag("hotspot_pin_${pin.id}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(if (isSelected) 30.dp else 26.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) SunsetAmber else GlassPanelElevated,
                                )
                                .border(
                                    width = if (isSelected) 2.dp else 1.25.dp,
                                    color = if (isSelected) TextPrimary else SunsetAmber.copy(alpha = 0.85f),
                                    shape = CircleShape,
                                ),
                        ) {
                            Text(
                                text = pin.number.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) SlateVoid else TextPrimary,
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showGestureHint && !hudHidden,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 180.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(GlassPanelElevated)
                    .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TouchApp,
                        contentDescription = null,
                        tint = SunsetAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = strings.gestureHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                    )
                }
            }
        }
    }
}

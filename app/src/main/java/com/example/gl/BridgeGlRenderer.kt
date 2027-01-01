package com.example.gl

import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.SystemClock
import com.example.data.BridgeKnowledge
import com.example.ui.ProjectedPin
import com.example.ui.RenderMode
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class RenderConfig(
    val hourOfDay: Float = 18.2f,
    val renderMode: RenderMode = RenderMode.REALISTIC,
    val waveIntensity: Float = 0.52f,
    val trafficSpeed: Float = 1.0f,
    val showTrain: Boolean = true,
    val showTraffic: Boolean = true,
    val showWaterAndLandscape: Boolean = true,
    val showBargeAndBirds: Boolean = true,
    val showHotspots: Boolean = true,
)

class BridgeGlRenderer(
    val camera: OrbitCameraController,
    private val onPinsProjected: (List<ProjectedPin>) -> Unit,
    private val onTelemetryTick: (trainTons: Int, roadTons: Int, spanIndex: Int) -> Unit,
) : GLSurfaceView.Renderer {

    @Volatile var config: RenderConfig = RenderConfig()
    @Volatile private var pendingSnapshotCallback: ((Bitmap?) -> Unit)? = null

    private var worldProgram = 0
    private var waterProgram = 0
    private var skyProgram = 0
    private var lineProgram = 0

    private var textures: ProceduralTextures? = null
    private var sceneMeshes: BridgeMeshBuilder.SceneMeshes? = null
    private var dynamicMeshes: TrafficMeshBuilder.DynamicMeshes? = null
    private var initStage = 0

    // World shader locations
    private var wPos = 0; private var wNorm = 0; private var wCol = 0; private var wMat = 0; private var wUv = 0
    private var wTex = 0; private var wUseTex = 0
    private var wMVP = 0; private var wModel = 0; private var wCamPos = 0
    private var wSunDir = 0; private var wSunCol = 0; private var wSkyCol = 0; private var wGroundCol = 0
    private var wFogCol = 0; private var wFogDens = 0; private var wNight = 0; private var wTime = 0
    private var wStressMode = 0; private var wTrainX = 0; private var wCutaway = 0; private var wAlpha = 0

    // Water shader locations
    private var waPos = 0; private var waMVP = 0; private var waTime = 0; private var waWaveAmp = 0
    private var waCamPos = 0; private var waSunDir = 0; private var waSunCol = 0
    private var waSkyZen = 0; private var waSkyHor = 0; private var waWaterDeep = 0
    private var waFogCol = 0; private var waFogDens = 0; private var waNight = 0
    private var waMeteorPos = 0; private var waMeteorFwd = 0; private var waShowMeteor = 0
    private var waTrainX = 0; private var waShowTrain = 0

    // Sky shader locations
    private var sPos = 0; private var sMVP = 0; private var sSunDir = 0; private var sSunCol = 0
    private var sZen = 0; private var sMid = 0; private var sHor = 0; private var sTime = 0; private var sNight = 0

    // Line shader locations
    private var lPos = 0; private var lCol = 0; private var lMVP = 0; private var lAlpha = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val skyModelMatrix = FloatArray(16)
    private val identityMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    private val projScratch = FloatArray(3)

    private var viewportWidth = 1
    private var viewportHeight = 1
    private var lastFrameMs = 0L
    private var simTime = 0f
    private var lastPinReportMs = 0L
    private var lastTelemetryReportMs = 0L

    private var trainX = -80f
    private var carOffsetsEast = floatArrayOf(-260f, -135f, -10f, 118f, 220f)
    private var carOffsetsWest = floatArrayOf(255f, 120f, -45f, -195f)
    private var meteorZ = -180f

    private val sunColor = FloatArray(3)
    private val skyZenith = FloatArray(3)
    private val skyMid = FloatArray(3)
    private val skyHorizon = FloatArray(3)
    private val fogColor = FloatArray(3)
    private val groundColor = FloatArray(3)
    private val waterDeep = FloatArray(3)
    private val sunDir = FloatArray(3)

    fun requestSnapshot(callback: (Bitmap?) -> Unit) {
        pendingSnapshotCallback = callback
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        worldProgram = GlShaders.compileProgram(GlShaders.WORLD_VERT, GlShaders.WORLD_FRAG, "world")
        waterProgram = GlShaders.compileProgram(GlShaders.WATER_VERT, GlShaders.WATER_FRAG, "water")
        skyProgram = GlShaders.compileProgram(GlShaders.SKY_VERT, GlShaders.SKY_FRAG, "sky")
        lineProgram = GlShaders.compileProgram(GlShaders.LINE_VERT, GlShaders.LINE_FRAG, "line")

        cacheUniformLocations()

        textures?.release()
        sceneMeshes?.releaseAll()
        dynamicMeshes?.releaseAll()
        textures = null
        sceneMeshes = null
        dynamicMeshes = null
        initStage = 0

        lastFrameMs = SystemClock.elapsedRealtime()
    }

    private fun cacheUniformLocations() {
        wPos = GLES20.glGetAttribLocation(worldProgram, "aPos")
        wNorm = GLES20.glGetAttribLocation(worldProgram, "aNormal")
        wCol = GLES20.glGetAttribLocation(worldProgram, "aColor")
        wMat = GLES20.glGetAttribLocation(worldProgram, "aMat")
        wUv = GLES20.glGetAttribLocation(worldProgram, "aUv")
        wTex = GLES20.glGetUniformLocation(worldProgram, "uTex")
        wUseTex = GLES20.glGetUniformLocation(worldProgram, "uUseTex")
        wMVP = GLES20.glGetUniformLocation(worldProgram, "uMVP")
        wModel = GLES20.glGetUniformLocation(worldProgram, "uModel")
        wCamPos = GLES20.glGetUniformLocation(worldProgram, "uCamPos")
        wSunDir = GLES20.glGetUniformLocation(worldProgram, "uSunDir")
        wSunCol = GLES20.glGetUniformLocation(worldProgram, "uSunColor")
        wSkyCol = GLES20.glGetUniformLocation(worldProgram, "uSkyColor")
        wGroundCol = GLES20.glGetUniformLocation(worldProgram, "uGroundColor")
        wFogCol = GLES20.glGetUniformLocation(worldProgram, "uFogColor")
        wFogDens = GLES20.glGetUniformLocation(worldProgram, "uFogDensity")
        wNight = GLES20.glGetUniformLocation(worldProgram, "uNightFactor")
        wTime = GLES20.glGetUniformLocation(worldProgram, "uTime")
        wStressMode = GLES20.glGetUniformLocation(worldProgram, "uStressMode")
        wTrainX = GLES20.glGetUniformLocation(worldProgram, "uTrainX")
        wCutaway = GLES20.glGetUniformLocation(worldProgram, "uCutawayMode")
        wAlpha = GLES20.glGetUniformLocation(worldProgram, "uAlphaOverride")

        waPos = GLES20.glGetAttribLocation(waterProgram, "aPos")
        waMVP = GLES20.glGetUniformLocation(waterProgram, "uMVP")
        waTime = GLES20.glGetUniformLocation(waterProgram, "uTime")
        waWaveAmp = GLES20.glGetUniformLocation(waterProgram, "uWaveAmp")
        waCamPos = GLES20.glGetUniformLocation(waterProgram, "uCamPos")
        waSunDir = GLES20.glGetUniformLocation(waterProgram, "uSunDir")
        waSunCol = GLES20.glGetUniformLocation(waterProgram, "uSunColor")
        waSkyZen = GLES20.glGetUniformLocation(waterProgram, "uSkyZenith")
        waSkyHor = GLES20.glGetUniformLocation(waterProgram, "uSkyHorizon")
        waWaterDeep = GLES20.glGetUniformLocation(waterProgram, "uWaterDeep")
        waFogCol = GLES20.glGetUniformLocation(waterProgram, "uFogColor")
        waFogDens = GLES20.glGetUniformLocation(waterProgram, "uFogDensity")
        waNight = GLES20.glGetUniformLocation(waterProgram, "uNightFactor")
        waMeteorPos = GLES20.glGetUniformLocation(waterProgram, "uMeteorPos")
        waMeteorFwd = GLES20.glGetUniformLocation(waterProgram, "uMeteorFwd")
        waShowMeteor = GLES20.glGetUniformLocation(waterProgram, "uShowMeteor")
        waTrainX = GLES20.glGetUniformLocation(waterProgram, "uTrainX")
        waShowTrain = GLES20.glGetUniformLocation(waterProgram, "uShowTrain")

        sPos = GLES20.glGetAttribLocation(skyProgram, "aPos")
        sMVP = GLES20.glGetUniformLocation(skyProgram, "uMVP")
        sSunDir = GLES20.glGetUniformLocation(skyProgram, "uSunDir")
        sSunCol = GLES20.glGetUniformLocation(skyProgram, "uSunColor")
        sZen = GLES20.glGetUniformLocation(skyProgram, "uZenithColor")
        sMid = GLES20.glGetUniformLocation(skyProgram, "uMidColor")
        sHor = GLES20.glGetUniformLocation(skyProgram, "uHorizonColor")
        sTime = GLES20.glGetUniformLocation(skyProgram, "uTime")
        sNight = GLES20.glGetUniformLocation(skyProgram, "uNightFactor")

        lPos = GLES20.glGetAttribLocation(lineProgram, "aPos")
        lCol = GLES20.glGetAttribLocation(lineProgram, "aColor")
        lMVP = GLES20.glGetUniformLocation(lineProgram, "uMVP")
        lAlpha = GLES20.glGetUniformLocation(lineProgram, "uAlpha")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        val fov = if (aspect < 0.72f) 52f else 44f
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 2.5f, 2600f)
    }

    private fun bindTexture(texId: Int) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glUniform1f(wUseTex, 1.0f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = SystemClock.elapsedRealtime()
        val dt = ((now - lastFrameMs) / 1000f).coerceIn(0.001f, 0.05f)
        lastFrameMs = now
        simTime += dt

        val cfg = config
        camera.update(dt)
        updateTraffic(dt, cfg.trafficSpeed)
        val nightFactor = computeLighting(cfg.hourOfDay)

        GlMath.buildLookAt(viewMatrix, camera.eyePos, camera.lookTarget)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glClearColor(fogColor[0], fogColor[1], fogColor[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Present the very first frame immediately so SurfaceSyncGroup never hits its 1000ms timeout,
        // then upload procedural textures and build geometry across subsequent frames.
        if (initStage == 0) {
            initStage = 1
            return
        }
        if (initStage == 1) {
            textures = ProceduralTextures.generateAll()
            initStage = 2
            return
        }
        if (initStage == 2) {
            sceneMeshes = BridgeMeshBuilder.buildAll()
            dynamicMeshes = TrafficMeshBuilder.buildAll()
            initStage = 3
        }

        val scene = sceneMeshes ?: return
        val dyn = dynamicMeshes ?: return
        val tex = textures ?: return
        val eye = camera.eyePos
        val fogDens = if (cfg.renderMode == RenderMode.WIREFRAME) 0.00052f else 0.00068f + nightFactor * 0.00024f

        // 1. Atmospheric Sky Dome
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(skyProgram)
        Matrix.setIdentityM(skyModelMatrix, 0)
        Matrix.translateM(skyModelMatrix, 0, eye.x, eye.y * 0.3f, eye.z)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, skyModelMatrix, 0)
        GLES20.glUniformMatrix4fv(sMVP, 1, false, mvpMatrix, 0)
        GLES20.glUniform3fv(sSunDir, 1, sunDir, 0)
        GLES20.glUniform3fv(sSunCol, 1, sunColor, 0)
        GLES20.glUniform3fv(sZen, 1, skyZenith, 0)
        GLES20.glUniform3fv(sMid, 1, skyMid, 0)
        GLES20.glUniform3fv(sHor, 1, skyHorizon, 0)
        GLES20.glUniform1f(sTime, simTime % 314.159f)
        GLES20.glUniform1f(sNight, nightFactor)
        scene.skyDome.draw(sPos)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)

        // 2. Textured World Geometry
        val isWire = cfg.renderMode == RenderMode.WIREFRAME
        val isStress = cfg.renderMode == RenderMode.STRESS
        val isCutaway = cfg.renderMode == RenderMode.CUTAWAY

        GLES20.glUseProgram(worldProgram)
        GLES20.glUniform3f(wCamPos, eye.x, eye.y, eye.z)
        GLES20.glUniform3fv(wSunDir, 1, sunDir, 0)
        GLES20.glUniform3fv(wSunCol, 1, sunColor, 0)
        GLES20.glUniform3fv(wSkyCol, 1, skyMid, 0)
        GLES20.glUniform3fv(wGroundCol, 1, groundColor, 0)
        GLES20.glUniform3fv(wFogCol, 1, fogColor, 0)
        GLES20.glUniform1f(wFogDens, fogDens)
        GLES20.glUniform1f(wNight, nightFactor)
        GLES20.glUniform1f(wTime, simTime % 314.159f)
        GLES20.glUniform1f(wStressMode, if (isStress) 1f else 0f)
        GLES20.glUniform1f(wTrainX, trainX)
        GLES20.glUniform1f(wCutaway, if (isCutaway) 1f else 0f)
        GLES20.glUniform1f(wAlpha, if (isWire) 0.24f else 1.0f)

        GLES20.glUniformMatrix4fv(wModel, 1, false, identityMatrix, 0)
        GLES20.glUniformMatrix4fv(wMVP, 1, false, vpMatrix, 0)

        if (isWire) {
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glDepthMask(false)
            scene.concreteBridge.draw(wPos, wNorm, wCol, wMat, wUv)
            GLES20.glDepthMask(true)
        } else {
            // Aged sandy-ochre concrete bridge & pylon towers
            bindTexture(tex.concreteTexId)
            scene.concreteBridge.draw(wPos, wNorm, wCol, wMat, wUv)

            // Dressed granite masonry pier plinths & cutwaters
            bindTexture(tex.graniteTexId)
            scene.granitePiers.draw(wPos, wNorm, wCol, wMat, wUv)

            // Textured asphalt highway deck
            bindTexture(tex.asphaltTexId)
            scene.asphaltDeck.draw(wPos, wNorm, wCol, wMat, wUv)

            // Textured gravel railway ballast
            bindTexture(tex.ballastTexId)
            scene.ballastDeck.draw(wPos, wNorm, wCol, wMat, wUv)

            // Crisp rails, railings, T-shaped catenary masts & lamps
            GLES20.glUniform1f(wUseTex, 0f)
            scene.detailsMetal.draw(wPos, wNorm, wCol, wMat, wUv)
            scene.lampsAndBeacons.draw(wPos, wNorm, wCol, wMat, wUv)
        }

        if (cfg.showWaterAndLandscape && !isWire) {
            GLES20.glUniform1f(wStressMode, 0f)
            GLES20.glUniform1f(wCutaway, 0f)
            GLES20.glUniform1f(wAlpha, if (isCutaway) 0.48f else 1.0f)

            bindTexture(tex.terrainTexId)
            scene.terrainRock.draw(wPos, wNorm, wCol, wMat, wUv)

            bindTexture(tex.foliageTexId)
            scene.terrainGrass.draw(wPos, wNorm, wCol, wMat, wUv)
            scene.trees.draw(wPos, wNorm, wCol, wMat, wUv)

            GLES20.glUniform1f(wUseTex, 0f)
            scene.skyline.draw(wPos, wNorm, wCol, wMat, wUv)
            GLES20.glUniform1f(wAlpha, 1.0f)
        }

        // 3. Dynamic animated traffic + FLYING SOVIET «МЕТЕОР» HYDROFOIL
        if (!isWire) {
            GLES20.glUniform1f(wStressMode, 0f)
            GLES20.glUniform1f(wCutaway, 0f)
            GLES20.glUniform1f(wUseTex, 0f)
            if (cfg.showTrain) drawTrain(dyn)
            if (cfg.showTraffic) drawRoadTraffic(dyn)
            if (cfg.showBargeAndBirds && cfg.showWaterAndLandscape) {
                drawMeteorHydrofoil(dyn)
                drawSoaringBirds(dyn)
            }
        }

        // 4. Animated Dnieper River Surface
        if (cfg.showWaterAndLandscape && !isWire) {
            GLES20.glUseProgram(waterProgram)
            GLES20.glUniformMatrix4fv(waMVP, 1, false, vpMatrix, 0)
            GLES20.glUniform1f(waTime, simTime % 314.159f)
            GLES20.glUniform1f(waWaveAmp, 0.25f + cfg.waveIntensity * 0.85f)
            GLES20.glUniform3f(waCamPos, eye.x, eye.y, eye.z)
            GLES20.glUniform3fv(waSunDir, 1, sunDir, 0)
            GLES20.glUniform3fv(waSunCol, 1, sunColor, 0)
            GLES20.glUniform3fv(waSkyZen, 1, skyZenith, 0)
            GLES20.glUniform3fv(waSkyHor, 1, skyHorizon, 0)
            GLES20.glUniform3fv(waWaterDeep, 1, waterDeep, 0)
            GLES20.glUniform3fv(waFogCol, 1, fogColor, 0)
            GLES20.glUniform1f(waFogDens, fogDens)
            GLES20.glUniform1f(waNight, nightFactor)
            val mCurveX = -58f + sin(meteorZ * 0.008f) * 18f
            val mYawRad = (cos(meteorZ * 0.008f) * 11f) * (PI.toFloat() / 180f)
            GLES20.glUniform2f(waMeteorPos, mCurveX, meteorZ)
            GLES20.glUniform2f(waMeteorFwd, sin(mYawRad), cos(mYawRad))
            GLES20.glUniform1f(waShowMeteor, if (cfg.showBargeAndBirds) 1f else 0f)
            GLES20.glUniform1f(waTrainX, trainX)
            GLES20.glUniform1f(waShowTrain, if (cfg.showTrain) 1f else 0f)
            scene.waterGrid.draw(waPos)
        }

        // 5. Wireframe & dynamic stress-flow arrows overlay
        if (isWire || isStress) {
            GLES20.glUseProgram(lineProgram)
            GLES20.glUniformMatrix4fv(lMVP, 1, false, vpMatrix, 0)
            if (isWire) {
                GLES20.glLineWidth(2.0f)
                GLES20.glUniform1f(lAlpha, 0.92f)
                scene.bridgeWireframe.draw(lPos, lCol)
            }
            if (isStress) {
                val pulse = 0.72f + 0.28f * sin(simTime * 4.5f)
                GLES20.glLineWidth(3.5f)
                GLES20.glUniform1f(lAlpha, pulse)
                scene.stressArrows.draw(lPos, lCol)
            }
        }

        // 6. Project 3D Hotspot Pins (~30 Hz)
        if (cfg.showHotspots && now - lastPinReportMs >= 32L) {
            lastPinReportMs = now
            val pins = BridgeKnowledge.hotspots.map { h ->
                val vis = GlMath.projectToScreen(h.worldPos, vpMatrix, viewportWidth, viewportHeight, projScratch)
                ProjectedPin(
                    id = h.id,
                    number = h.number,
                    xPx = projScratch[0],
                    yPx = projScratch[1],
                    visible = vis,
                )
            }
            onPinsProjected(pins)
        }

        // 7. Live load telemetry (~5 Hz)
        if (now - lastTelemetryReportMs >= 200L) {
            lastTelemetryReportMs = now
            val trainLoad = if (cfg.showTrain && abs(trainX) < 280f) {
                val spanProximity = 1f - abs((trainX + 58f) % 116f - 58f) / 58f
                (480 + 210 * spanProximity).toInt()
            } else 0
            val roadLoad = if (cfg.showTraffic) {
                (28 + (sin(simTime * 1.4f) * 14f).toInt()).coerceAtLeast(8)
            } else 0
            val spanIdx = when {
                trainX < -116f -> 1
                trainX < 0f -> 2
                trainX < 116f -> 3
                else -> 4
            }
            onTelemetryTick(trainLoad, roadLoad, spanIdx)
        }

        pendingSnapshotCallback?.let { cb ->
            pendingSnapshotCallback = null
            cb(captureFramebuffer())
        }
    }

    private fun drawInstance(
        mesh: GlMesh,
        tx: Float, ty: Float, tz: Float,
        yawDeg: Float = 0f,
        pitchDeg: Float = 0f,
        rollDeg: Float = 0f,
        scale: Float = 1f,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        if (rollDeg != 0f) Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
        if (scale != 1f) Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(wModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(wMVP, 1, false, mvpMatrix, 0)
        mesh.draw(wPos, wNorm, wCol, wMat, wUv)
    }

    private fun drawTrain(dyn: TrafficMeshBuilder.DynamicMeshes) {
        val trackZ = BridgeDimensions.TRACK_Z_OFFSET
        val y = BridgeDimensions.RAIL_TOP_Y - 0.12f
        drawInstance(dyn.trainLocomotive, trainX, y, trackZ)
        for (i in 1..5) {
            val cx = trainX - i * 20.6f
            if (cx > -340f && cx < 340f) {
                drawInstance(dyn.trainCarriage, cx, y, trackZ)
            }
        }
    }

    private fun drawRoadTraffic(dyn: TrafficMeshBuilder.DynamicMeshes) {
        val y = BridgeDimensions.ROAD_SURFACE_Y + 0.16f
        for ((i, ox) in carOffsetsEast.withIndex()) {
            if (i == 2) drawInstance(dyn.bus, ox, y, 2.05f, 0f)
            else drawInstance(dyn.cars[i % dyn.cars.size], ox, y, 2.05f, 0f)
        }
        for ((i, ox) in carOffsetsWest.withIndex()) {
            drawInstance(dyn.cars[(i + 2) % dyn.cars.size], ox, y, -2.05f, 180f)
        }
    }

    /**
     * Iconic Soviet «Метеор» hydrofoil flying fast right under the sweeping main arch
     * with subtle agile pitch-up trim and gentle roll!
     */
    private fun drawMeteorHydrofoil(dyn: TrafficMeshBuilder.DynamicMeshes) {
        val curveX = -58f + sin(meteorZ * 0.008f) * 18f
        val yaw = cos(meteorZ * 0.008f) * 11f
        val bob = sin(simTime * 2.8f) * 0.16f
        val pitch = -2.2f + sin(simTime * 1.9f) * 0.65f // slight nose-up hydrofoil lift!
        val roll = -yaw * 0.25f
        drawInstance(dyn.meteorHydrofoil, curveX, BridgeDimensions.WATER_Y + bob, meteorZ, yaw, pitch, roll, 1.05f)
    }

    private fun drawSoaringBirds(dyn: TrafficMeshBuilder.DynamicMeshes) {
        for (i in 0 until 6) {
            val angle = simTime * (0.18f + i * 0.025f) + i * 1.05f
            val r = 68f + (i % 3) * 34f
            val bx = -135f + cos(angle) * r
            val bz = sin(angle) * r * 0.85f
            val by = 60f + (i % 3) * 8f + sin(simTime * 2.2f + i) * 1.8f
            val yaw = (-angle * (180f / PI.toFloat()))
            drawInstance(dyn.bird, bx, by, bz, yaw, scale = 0.9f + (i % 2) * 0.25f)
        }
    }

    private fun updateTraffic(dt: Float, speed: Float) {
        val effDt = dt * speed.coerceIn(0f, 3f)
        trainX += effDt * 28f
        if (trainX > 440f) trainX = -320f

        for (i in carOffsetsEast.indices) {
            carOffsetsEast[i] += effDt * (16f + (i % 3) * 2.5f)
            if (carOffsetsEast[i] > 325f) carOffsetsEast[i] = -325f
        }
        for (i in carOffsetsWest.indices) {
            carOffsetsWest[i] -= effDt * (18f + (i % 2) * 3.0f)
            if (carOffsetsWest[i] < -325f) carOffsetsWest[i] = 325f
        }
        // Meteor flies fast along the Dnieper channel!
        meteorZ += effDt * 22.0f
        if (meteorZ > 260f) meteorZ = -260f
    }

    private fun computeLighting(hour: Float): Float {
        val h = ((hour % 24f) + 24f) % 24f
        val sunProgress = (h - 6f) / 12f
        val elRad = if (h in 5.5f..19.5f) {
            sin(GlMath.clamp((h - 5.5f) / 14.0f, 0f, 1f) * PI.toFloat()) * 1.08f
        } else 0.48f
        val azRad = -1.25f + GlMath.clamp(sunProgress, -0.15f, 1.15f) * 2.5f
        sunDir[0] = cos(elRad) * sin(azRad)
        sunDir[1] = sin(elRad)
        sunDir[2] = cos(elRad) * cos(azRad)

        val nightZen = floatArrayOf(0.04f, 0.09f, 0.22f) // deep cobalt twilight blue (Photo 2!)
        val nightMid = floatArrayOf(0.09f, 0.17f, 0.34f)
        val nightHor = floatArrayOf(0.18f, 0.25f, 0.42f)
        val nightSun = floatArrayOf(0.42f, 0.54f, 0.76f)
        val nightWater = floatArrayOf(0.03f, 0.07f, 0.16f)

        val dawnZen = floatArrayOf(0.18f, 0.28f, 0.52f)
        val dawnMid = floatArrayOf(0.62f, 0.46f, 0.56f)
        val dawnHor = floatArrayOf(0.95f, 0.66f, 0.48f)
        val dawnSun = floatArrayOf(1.00f, 0.72f, 0.48f)
        val dawnWater = floatArrayOf(0.07f, 0.16f, 0.24f)

        val dayZen = floatArrayOf(0.18f, 0.46f, 0.80f)
        val dayMid = floatArrayOf(0.46f, 0.70f, 0.90f)
        val dayHor = floatArrayOf(0.76f, 0.87f, 0.95f)
        val daySun = floatArrayOf(1.00f, 0.96f, 0.88f)
        val dayWater = floatArrayOf(0.06f, 0.22f, 0.36f)

        val duskZen = floatArrayOf(0.14f, 0.22f, 0.44f)
        val duskMid = floatArrayOf(0.58f, 0.38f, 0.44f)
        val duskHor = floatArrayOf(0.98f, 0.56f, 0.28f)
        val duskSun = floatArrayOf(1.00f, 0.66f, 0.32f)
        val duskWater = floatArrayOf(0.05f, 0.14f, 0.24f)

        val nightFactor: Float
        when {
            h < 5.5f -> { copy(nightZen, skyZenith); copy(nightMid, skyMid); copy(nightHor, skyHorizon); copy(nightSun, sunColor); copy(nightWater, waterDeep); nightFactor = 1f }
            h < 8.5f -> { val t = GlMath.smoothStep(5.5f, 8.5f, h); GlMath.colorLerp(nightZen, dawnZen, t, skyZenith); GlMath.colorLerp(nightMid, dawnMid, t, skyMid); GlMath.colorLerp(nightHor, dawnHor, t, skyHorizon); GlMath.colorLerp(nightSun, dawnSun, t, sunColor); GlMath.colorLerp(nightWater, dawnWater, t, waterDeep); nightFactor = 1f - t }
            h < 11.0f -> { val t = GlMath.smoothStep(8.5f, 11.0f, h); GlMath.colorLerp(dawnZen, dayZen, t, skyZenith); GlMath.colorLerp(dawnMid, dayMid, t, skyMid); GlMath.colorLerp(dawnHor, dayHor, t, skyHorizon); GlMath.colorLerp(dawnSun, daySun, t, sunColor); GlMath.colorLerp(dawnWater, dayWater, t, waterDeep); nightFactor = 0f }
            h < 16.5f -> { copy(dayZen, skyZenith); copy(dayMid, skyMid); copy(dayHor, skyHorizon); copy(daySun, sunColor); copy(dayWater, waterDeep); nightFactor = 0f }
            h < 19.2f -> { val t = GlMath.smoothStep(16.5f, 19.2f, h); GlMath.colorLerp(dayZen, duskZen, t, skyZenith); GlMath.colorLerp(dayMid, duskMid, t, skyMid); GlMath.colorLerp(dayHor, duskHor, t, skyHorizon); GlMath.colorLerp(daySun, duskSun, t, sunColor); GlMath.colorLerp(dayWater, duskWater, t, waterDeep); nightFactor = GlMath.smoothStep(17.8f, 19.2f, h) * 0.45f }
            h < 21.0f -> { val t = GlMath.smoothStep(19.2f, 21.0f, h); GlMath.colorLerp(duskZen, nightZen, t, skyZenith); GlMath.colorLerp(duskMid, nightMid, t, skyMid); GlMath.colorLerp(duskHor, nightHor, t, skyHorizon); GlMath.colorLerp(duskSun, nightSun, t, sunColor); GlMath.colorLerp(duskWater, nightWater, t, waterDeep); nightFactor = GlMath.lerp(0.45f, 1f, t) }
            else -> { copy(nightZen, skyZenith); copy(nightMid, skyMid); copy(nightHor, skyHorizon); copy(nightSun, sunColor); copy(nightWater, waterDeep); nightFactor = 1f }
        }

        fogColor[0] = skyHorizon[0] * 0.94f
        fogColor[1] = skyHorizon[1] * 0.94f
        fogColor[2] = skyHorizon[2] * 0.96f
        groundColor[0] = waterDeep[0] * 1.4f + 0.06f
        groundColor[1] = waterDeep[1] * 1.4f + 0.08f
        groundColor[2] = waterDeep[2] * 1.4f + 0.11f
        return nightFactor
    }

    private fun copy(src: FloatArray, dst: FloatArray) {
        dst[0] = src[0]; dst[1] = src[1]; dst[2] = src[2]
    }

    private fun captureFramebuffer(): Bitmap? {
        return try {
            val w = viewportWidth; val h = viewportHeight
            val buffer = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder())
            GLES20.glReadPixels(0, 0, w, h, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buffer)
            buffer.rewind()
            val pixels = IntArray(w * h); val row = IntArray(w)
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val r = buffer.get().toInt() and 0xFF
                    val g = buffer.get().toInt() and 0xFF
                    val b = buffer.get().toInt() and 0xFF
                    buffer.get()
                    row[x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
                System.arraycopy(row, 0, pixels, (h - 1 - y) * w, w)
            }
            Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
        } catch (_: Throwable) {
            null
        }
    }

    fun release() {
        textures?.release()
        sceneMeshes?.releaseAll()
        dynamicMeshes?.releaseAll()
        textures = null
        sceneMeshes = null
        dynamicMeshes = null
        initStage = 0
    }
}

package com.example.simulation

import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.os.SystemClock
import com.example.threed.ShipGlRenderer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicBoolean
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

class SeaRenderer(
    private val onTelemetry: (fpsStats: FpsStats, solarElDeg: Double, currentHours: Double) -> Unit,
    private val onError: (String?) -> Unit,
    private val appContext: Context? = null,
    var onSunsetSymphonyCycle: (() -> Unit)? = null,
    var onSceneReady: ((Boolean) -> Unit)? = null,
) : GLSurfaceView.Renderer {

    data class RenderConfig(
        val state: SeaState = SeaState(),
        val timeRevision: Long = 0L,
        val qualityRevision: Long = 0L,
    )

    @Volatile
    private var config: RenderConfig = RenderConfig()

    @Volatile
    var yawG: Double = 0.0
    @Volatile
    var pitG: Double = 0.0
    @Volatile
    var roll: Double = 0.0
    @Volatile
    var tiltTx: Double = 0.0
    @Volatile
    var tiltTy: Double = 0.0
    @Volatile
    var hasGyroTilt: Boolean = false
    @Volatile
    var yawD: Double = 0.0
    @Volatile
    var pitD: Double = 0.0
    data class LiveShipSnapshot(
        val active: Boolean = false,
        val x: Double = 0.0,
        val z: Double = 0.0,
        val psi: Double = 0.0,
        val mode: Int = 0,
        val age: Double = 0.0,
        val shipId: ShipId = ShipId.VINGILOT_LARGE,
        val camEff: Double = 260.5,
        val behindLighthouse: Boolean = false,
        val aspect: Float = 0.5625f,
    )

    @Volatile
    var liveShipSnapshot: LiveShipSnapshot = LiveShipSnapshot()
        private set

    @Volatile
    var safeTopPx: Int = 0

    private val dirtyLut = AtomicBoolean(true)
    private val pendingFullBake = AtomicBoolean(true)
    private val pendingSpawnNearShip = AtomicBoolean(false)
    private var lastTimeRevision = -1L
    private var lastQualityRevision = -1L

    private var p1 = 0
    private var p2 = 0
    private var vbo = 0
    private var lutTex = 0
    private var fbTex = 0
    private var fbo = 0
    private var ovTex = 0
    private var nrmTex = 0
    private var hudTex = 0

    private val u1 = HashMap<String, Int>()
    private val u2 = HashMap<String, Int>()

    private var ready = false
    private var cvWidth = 2
    private var cvHeight = 2
    private var sw = 2
    private var sh = 2
    private var qs = 0.6f
    private var cap = 30
    private var bench = 0
    private var ema = 33.0
    private var frameCount = 0
    private var reportedSceneReady = false
    private var firstFrameMs = 0L
    private var ovClearedEmpty = false

    private var lastFrameStartMs = 0L
    private var lastFrameNs = 0L
    private var smoothTimeSec = 0.0
    private var smoothedDs = 1.0 / 60.0
    private var lutUpdatedMs = -9000L
    private var statusUpdatedMs = -9000L
    private var lastOverlayUploadMs = 0L
    private var lastOverlayCamEff = -999.0
    private var lastCamEff = -999.0
    private var lastOvCam: Double? = null
    private var lastSelectedShipId: ShipId? = null

    private var simHours = 12.0
    private var flash = 0.0
    private var bolt = 0.5
    private var tiltX = 0.0
    private var tiltY = 0.0

    private val lutBuf = ByteArray(AtmosphereMath.LW * AtmosphereMath.LH * 4)
    private val bkBuf = ByteArray(AtmosphereMath.LW * AtmosphereMath.LH * 4)
    private val lutDirectBuf: ByteBuffer = ByteBuffer.allocateDirect(lutBuf.size).order(ByteOrder.nativeOrder())
    private var bkRow = AtmosphereMath.LH
    private var bkParams: FrameParams? = null
    private var bkSunWorld: DoubleArray? = null
    private var bkEx = 1.0
    private var bkAmb = doubleArrayOf(0.1, 0.1, 0.1)

    private var curParams: FrameParams? = null
    private var lightModel: LightModel? = null

    private val birds = MutableList(6) { GullState.spawn() }
    private var ship: ShipState? = null
    private var hasBootSpawnedShip = false
    private var lastShipOn: Boolean? = null
    private var nextAutoShipMs = 0L
    private val overlayRenderer = OverlayCanvasRenderer()
    private val weatherHudRenderer = WeatherHudRenderer()
    private val shipGlRenderer = ShipGlRenderer(appContext)

    fun updateConfig(state: SeaState, timeRevision: Long, qualityRevision: Long) {
        config = RenderConfig(state, timeRevision, qualityRevision)
        dirtyLut.set(true)
    }

    fun requestSpawnShip(fast: Boolean) {
        pendingSpawnNearShip.set(true)
        val current = ship
        if (current != null) current.fast = fast
    }

    fun resetDragLook() {
        yawD = 0.0
        pitD = 0.0
    }

    fun forceImmediateAtmosphereRefresh() {
        dirtyLut.set(true)
        pendingFullBake.set(true)
        lutUpdatedMs = -9000L
        lastTimeRevision = -1L
    }

    fun reportExternalError(message: String) {
        ready = false
        onError(message)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        try {
            val vs = compileShader(GLES20.GL_VERTEX_SHADER, SeaShaders.VERTEX_SHADER)
            val fs1 = compileShader(GLES20.GL_FRAGMENT_SHADER, SeaShaders.SCENE_FRAGMENT_SHADER)
            val fs2 = compileShader(GLES20.GL_FRAGMENT_SHADER, SeaShaders.GLASS_FRAGMENT_SHADER)

            p1 = linkProgram(vs, fs1)
            p2 = linkProgram(vs, fs2)
            GLES20.glDeleteShader(vs)
            GLES20.glDeleteShader(fs1)
            GLES20.glDeleteShader(fs2)

            val quad = floatArrayOf(-1f, -1f, 3f, -1f, -1f, 3f)
            val qb: FloatBuffer = ByteBuffer.allocateDirect(quad.size * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
                .put(quad)
            qb.position(0)

            val bufs = IntArray(1)
            GLES20.glGenBuffers(1, bufs, 0)
            vbo = bufs[0]
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, quad.size * 4, qb, GLES20.GL_STATIC_DRAW)
            GLES20.glEnableVertexAttribArray(0)
            GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, 0)

            u1.clear()
            listOf(
                "uRes", "uTilt", "uTime", "uCloud", "uWind", "uRain", "uFog", "uFlash",
                "uMoonPh", "uMoonL", "uStar", "uWDir", "uStarRot", "uBow", "uBolt", "uNight", "uVivid",
                "uSunsetStr", "uNightShade", "uNormBase", "uCamAz", "uSingleScreen", "uViewBoundX",
                "uObj", "uLook", "uLH", "uNrm", "uSun", "uSunL", "uSunD", "uMoon",
                "uAmb", "uPole", "uSky", "uCloudLayers",
                "uSunsetGlow", "uSunsetZenith", "uSunsetCloudWarm", "uSunsetCloudCool", "uSunsetWaterGlint",
            ).forEach { name -> u1[name] = GLES20.glGetUniformLocation(p1, name) }

            u2.clear()
            listOf(
                "uScene", "uOv", "uShip", "uHud",
                "uRes", "uSceneRes", "uHudRect", "uShipReflect",
                "uTime", "uRain", "uFog", "uDrops",
            ).forEach { name -> u2[name] = GLES20.glGetUniformLocation(p2, name) }

            val texs = IntArray(5)
            GLES20.glGenTextures(5, texs, 0)
            lutTex = texs[0]
            fbTex = texs[1]
            ovTex = texs[2]
            nrmTex = texs[3]
            hudTex = texs[4]

            val fbos = IntArray(1)
            GLES20.glGenFramebuffers(1, fbos, 0)
            fbo = fbos[0]

            fun setupClampLinear(unit: Int, tex: Int) {
                GLES20.glActiveTexture(unit)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            }

            setupClampLinear(GLES20.GL_TEXTURE0, lutTex)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
            setupClampLinear(GLES20.GL_TEXTURE1, fbTex)
            setupClampLinear(GLES20.GL_TEXTURE2, ovTex)
            setupClampLinear(GLES20.GL_TEXTURE4, hudTex)

            val nrmBytes = AtmosphereMath.makeNrm()
            val nrmBuf = ByteBuffer.allocateDirect(nrmBytes.size).order(ByteOrder.nativeOrder()).put(nrmBytes)
            nrmBuf.position(0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE3)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, nrmTex)
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, 256, 256, 0,
                GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, nrmBuf,
            )
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)

            val extensions = GLES20.glGetString(GLES20.GL_EXTENSIONS) ?: ""
            if (extensions.contains("GL_EXT_texture_filter_anisotropic")) {
                val maxAniso = FloatArray(1)
                GLES20.glGetFloatv(0x84FF, maxAniso, 0)
                GLES20.glTexParameterf(GLES20.GL_TEXTURE_2D, 0x84FE, min(4f, maxAniso[0]))
            }

            val emptyOv = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ovTex)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, emptyOv, 0)
            emptyOv.recycle()

            GLES20.glUseProgram(p1)
            GLES20.glUniform1i(u1.getValue("uSky"), 0)
            GLES20.glUniform1i(u1.getValue("uNrm"), 3)

            GLES20.glUseProgram(p2)
            GLES20.glUniform1i(u2.getValue("uScene"), 1)
            GLES20.glUniform1i(u2.getValue("uOv"), 2)
            GLES20.glUniform1i(u2.getValue("uShip"), 3)
            GLES20.glUniform1i(u2.getValue("uHud"), 4)

            GLES20.glDisable(GLES20.GL_DEPTH_TEST)
            GLES20.glDisable(GLES20.GL_CULL_FACE)
            GLES20.glDisable(GLES20.GL_BLEND)
            GLES20.glDisable(GLES20.GL_SCISSOR_TEST)
            GLES20.glColorMask(true, true, true, true)

            weatherHudRenderer.invalidateCache()
            shipGlRenderer.initGl(forceReset = true)

            ready = true
            reportedSceneReady = false
            firstFrameMs = 0L
            ovClearedEmpty = false
            lastOverlayUploadMs = 0L
            lastOverlayCamEff = -999.0
            lastOvCam = null
            lastQualityRevision = -1L
            lastTimeRevision = -1L
            bkRow = AtmosphereMath.LH
            dirtyLut.set(true)
            pendingFullBake.set(true)
            lastFrameStartMs = SystemClock.uptimeMillis()
            lastFrameNs = System.nanoTime()
            smoothTimeSec = 0.0
            smoothedDs = 1.0 / cap
            nextAutoShipMs = lastFrameStartMs + 6000L
            simHours = AtmosphereMath.hoursNow(this.config.state.utcOffsetSeconds)
            if (cvWidth > 2 && cvHeight > 2) {
                resizeSceneBuffers()
            }
            updateSceneParams(lastFrameStartMs, fullBake = true)
            onError(null)
        } catch (e: Throwable) {
            ready = false
            onError(e.message ?: "OpenGL ES 2.0 error")
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        cvWidth = max(2, width)
        cvHeight = max(2, height)
        resizeSceneBuffers()
    }

    private fun isLargeTabletSurface(): Boolean =
        cvWidth.toLong() * cvHeight.toLong() >= 2_400_000L || min(cvWidth, cvHeight) >= 1200

    private fun resizeSceneBuffers() {
        val isLargePanel = isLargeTabletSurface()
        if (config.state.qualityMode == QualityMode.AUTO) {
            cap = if (isLargePanel) 30 else QualityMode.AUTO.targetFps
        }
        var targetW = max(2, (cvWidth * qs).roundToInt())
        var targetH = max(2, (cvHeight * qs).roundToInt())
        val maxPass1Edge = when (config.state.qualityMode) {
            QualityMode.ECO -> 960
            QualityMode.AUTO -> if (isLargePanel) 1152 else 1280
            QualityMode.MAX -> 1600
        }
        val longest = max(targetW, targetH)
        if (longest > maxPass1Edge) {
            val scaleDown = maxPass1Edge.toDouble() / longest.toDouble()
            targetW = max(2, (targetW * scaleDown).roundToInt())
            targetH = max(2, (targetH * scaleDown).roundToInt())
        }
        sw = targetW
        sh = targetH
        if (!ready || fbo == 0 || fbTex == 0) return
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, fbTex)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, sw, sh, 0,
            GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null,
        )
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fbo)
        GLES20.glFramebufferTexture2D(
            GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0,
            GLES20.GL_TEXTURE_2D, fbTex, 0,
        )
        val status = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER)
        if (status != GLES20.GL_FRAMEBUFFER_COMPLETE) {
            onError("FBO incomplete: $status")
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
    }

    private fun Double.safeF(fallback: Float = 0f): Float {
        val f = toFloat()
        return if (f.isFinite()) f else fallback
    }

    private fun Float.safeF(fallback: Float = 0f): Float = if (isFinite()) this else fallback

    private fun pickNextShipId(s: SeaState): ShipId {
        if (s.shipRotationMode == ShipRotationMode.SINGLE) return s.selectedShipId
        val entries = ShipId.entries
        if (entries.size <= 1) return entries.first()
        val curId = ship?.shipId
        val pool = if (curId != null) entries.filter { it != curId } else entries
        return pool[Random.nextInt(pool.size)]
    }

    override fun onDrawFrame(gl: GL10?) {
        if (!ready || p1 == 0 || p2 == 0 || fbo == 0 || fbTex == 0) return
        if ((sw <= 2 || sh <= 2) && cvWidth > 2 && cvHeight > 2) {
            resizeSceneBuffers()
        }

        val cfg = config
        if (cfg.timeRevision != lastTimeRevision) {
            lastTimeRevision = cfg.timeRevision
            simHours = cfg.state.t
            pendingFullBake.set(true)
            dirtyLut.set(true)
        }
        if (cfg.qualityRevision != lastQualityRevision) {
            lastQualityRevision = cfg.qualityRevision
            val qm = cfg.state.qualityMode
            cap = if (qm == QualityMode.AUTO && cvWidth > 2 && cvHeight > 2 && isLargeTabletSurface()) {
                30
            } else {
                qm.targetFps
            }
            qs = qm.scale
            bench = 9
            ema = 1000.0 / cap
            resizeSceneBuffers()
        }

        val budgetMs = 1000.0 / cap
        if (cap in 1..59) {
            val targetIntervalMs = budgetMs.toLong() - 1L
            val nowBeforeSleep = SystemClock.uptimeMillis()
            val elapsedSinceLast = nowBeforeSleep - lastFrameStartMs
            if (elapsedSinceLast in 0 until targetIntervalMs) {
                try {
                    Thread.sleep((targetIntervalMs - elapsedSinceLast).coerceAtLeast(1L))
                } catch (_: InterruptedException) {
                }
            }
        }

        val now = SystemClock.uptimeMillis()
        lastFrameStartMs = now
        val nowNs = System.nanoTime()
        val rawDs = if (lastFrameNs == 0L) (1.0 / cap) else (nowNs - lastFrameNs) / 1_000_000_000.0
        lastFrameNs = nowNs
        val dtMs = (rawDs * 1000.0).coerceIn(1.0, 120.0)
        if (rawDs > 0.12) {
            smoothedDs = (1.0 / cap).coerceIn(0.008, 0.034)
        } else {
            val clampedDs = rawDs.coerceIn(0.004, 0.05)
            smoothedDs = smoothedDs * 0.85 + clampedDs * 0.15
        }
        val ds = smoothedDs
        smoothTimeSec += ds

        val s = cfg.state
        if (s.sunsetSymphony) {
            val win = AtmosphereMath.findSunsetSymphonyWindow(s.lat, AtmosphereMath.doyNow())
            val span = (win.endHour - win.startHour).coerceAtLeast(0.45)
            val nextH = simHours + ds * (span / 72.0)
            if (nextH >= win.endHour || simHours < win.startHour - 0.15) {
                simHours = win.startHour
                onSunsetSymphonyCycle?.invoke()
            } else {
                simHours = nextH
            }
        } else if (s.fastDay) {
            simHours = (simHours + ds * 24.0 / 60.0) % 24.0
        } else if (s.realTime) {
            simHours = AtmosphereMath.hoursNow(s.utcOffsetSeconds)
        }

        val safeYawG = if (yawG.isFinite()) yawG else 0.0
        val safeYawD = if (yawD.isFinite()) yawD else 0.0
        val safeCam = if (s.cam.isFinite()) s.cam else 260.5
        val camEff = ((safeCam + safeYawG + safeYawD) % 360.0 + 720.0) % 360.0
        lastCamEff = camEff

        val singleScreenActive = s.scrollMode == WallpaperScrollMode.FIXED &&
            s.gyroMode == GyroMode.OFF &&
            abs(AtmosphereMath.wrapDeg(safeYawD)) < 2.0
        val lutIntervalMs = if (singleScreenActive && !s.fastDay && !s.sunsetSymphony) 280L else 120L

        val forceFullBake = pendingFullBake.compareAndSet(true, false)
        if (forceFullBake || (dirtyLut.get() && now - lutUpdatedMs > lutIntervalMs) || now - lutUpdatedMs > 1000L) {
            lutUpdatedMs = now
            dirtyLut.set(false)
            updateSceneParams(now, fullBake = forceFullBake, camEffOverride = camEff)
        }
        bakeSlice(3.0)

        if (s.storm > 0.5 && flash < 0.05 && Random.nextDouble() < dtMs / 6000.0) {
            flash = 1.0
            bolt = Random.nextDouble()
        }
        flash = max(0.0, flash - dtMs / 180.0)

        tiltX += (tiltTx - tiltX) * 0.06
        tiltY += (tiltTy - tiltY) * 0.06

        val p = curParams ?: return

        if (s.shipRotationMode == ShipRotationMode.SINGLE &&
            lastSelectedShipId != null &&
            s.selectedShipId != lastSelectedShipId
        ) {
            ship?.let { it.shipId = s.selectedShipId }
        }
        lastSelectedShipId = s.selectedShipId

        if (pendingSpawnNearShip.compareAndSet(true, false)) {
            ship = ShipState.spawn(near = true, fast = s.fastShip, shipId = pickNextShipId(s), wind = s.wind)
            hasBootSpawnedShip = true
        } else if (s.shipOn && !hasBootSpawnedShip && ship == null) {
            ship = ShipState.spawn(near = true, fast = s.fastShip, shipId = pickNextShipId(s), wind = s.wind)
            hasBootSpawnedShip = true
        } else if (s.shipOn && lastShipOn == false && ship == null) {
            ship = ShipState.spawn(near = true, fast = s.fastShip, shipId = pickNextShipId(s), wind = s.wind)
            hasBootSpawnedShip = true
        }
        lastShipOn = s.shipOn

        val prevOvCam = lastOvCam
        if (prevOvCam == null) {
            lastOvCam = camEff
        } else {
            val dY = AtmosphereMath.wrapDeg(camEff - prevOvCam) * AtmosphereMath.D
            lastOvCam = camEff
            if (dY != 0.0) {
                birds.forEach { it.rotWorld(dY) }
                ship?.rotWorld(dY)
            }
        }

        for (i in birds.indices) {
            val b = birds[i]
            b.step(ds)
            if (b.z < 20.0 || hypot(b.x, b.z) > 170.0) {
                birds[i] = GullState.spawn()
            }
        }

        val timeSecD = smoothTimeSec
        val timeSec = timeSecD.toFloat()

        val currentShip = ship
        if (currentShip != null) {
            currentShip.fast = s.fastShip
            currentShip.step(ds, timeSecD, s.wind, s.windDir, camEff)
            val panoramaActive = s.scrollMode == WallpaperScrollMode.PANORAMA || s.gyroMode != GyroMode.OFF
            if (currentShip.isCullNeeded(panoramaActive)) {
                ship = null
                nextAutoShipMs = now + 9_000L + Random.nextLong(9_000L)
            }
        } else if (s.shipOn && now > nextAutoShipMs) {
            ship = ShipState.spawn(near = false, fast = s.fastShip, shipId = pickNextShipId(s), wind = s.wind)
        }

        val gyroActive = s.gyroMode != GyroMode.OFF
        val effectiveTiltX = if (gyroActive) 0.0 else tiltX
        val effectiveTiltY = if (gyroActive) 0.0 else tiltY

        val safePitG = if (s.gyroMode == GyroMode.FULL && pitG.isFinite()) pitG else 0.0
        val safePitD = if (pitD.isFinite()) pitD else 0.0
        val safeRollDeg = if (s.gyroMode == GyroMode.FULL && roll.isFinite()) roll else 0.0

        val windClamped = s.wind.coerceIn(0.0, 1.0)
        val bobIntensity = s.waveBob.coerceIn(0.0, 1.0)
        val windFactor = 0.55 + 0.45 * windClamped
        val bobAmp = bobIntensity * windFactor
        val bobFreq = 0.85 + 0.42 * windClamped
        val bobPhase = timeSecD * bobFreq
        val bobY = (sin(bobPhase * 0.62) * 0.75 + sin(bobPhase * 1.13 + 0.8) * 0.25) * 1.15 * bobAmp
        val bobPitchRad = (sin(bobPhase * 0.51 + 1.1) * 0.72 + cos(bobPhase * 0.92) * 0.28) * 0.052 * bobAmp
        val bobRollRad = (sin(bobPhase * 0.43 + 0.4) * 0.78 + sin(bobPhase * 0.87 + 2.1) * 0.22) * 0.092 * bobAmp

        val pit = AtmosphereMath.clamp(
            AtmosphereMath.clamp(safePitG + safePitD, -35.0, 35.0) * AtmosphereMath.D + bobPitchRad,
            -36.0 * AtmosphereMath.D,
            36.0 * AtmosphereMath.D,
        )
        val rollWave = safeRollDeg * AtmosphereMath.D + bobRollRad

        val maxDim = max(cvWidth, cvHeight)
        val targetOvMax = when (s.qualityMode) {
            QualityMode.MAX -> 1440
            QualityMode.AUTO -> 960
            QualityMode.ECO -> 840
        }
        val ovScale = if (maxDim > targetOvMax) targetOvMax.toFloat() / maxDim.toFloat() else 1f
        val ovW = max(2, (cvWidth * ovScale).roundToInt())
        val ovH = max(2, (cvHeight * ovScale).roundToInt())

        val hasOverlayObjects = (ship != null && s.shipOn && ship!!.z > 14.0) || s.birdsOn
        val camRotatedForOv = abs(AtmosphereMath.wrapDeg(camEff - lastOverlayCamEff)) > 0.25
        val ovMinIntervalMs = when (s.qualityMode) {
            QualityMode.MAX -> 16L
            QualityMode.AUTO -> 33L
            QualityMode.ECO -> 36L
        }
        val needOverlayUpload = (hasOverlayObjects && (camRotatedForOv || now - lastOverlayUploadMs >= ovMinIntervalMs)) || !ovClearedEmpty
        if (needOverlayUpload) {
            ovClearedEmpty = !hasOverlayObjects
            lastOverlayUploadMs = now
            lastOverlayCamEff = camEff
            val light = lightModel
            if (light != null) {
                val bmp: Bitmap = overlayRenderer.render(
                    width = ovW,
                    height = ovH,
                    view = OverlayCanvasRenderer.ViewTransform(
                        tx = effectiveTiltX,
                        ty = effectiveTiltY,
                        pit = pit,
                        rl = rollWave,
                        bobY = bobY,
                    ),
                    light = light,
                    ship = ship,
                    shipOn = s.shipOn,
                    windDir = s.windDir,
                    wind = s.wind,
                    camEff = camEff,
                    timeSec = timeSecD,
                    birds = birds,
                    birdsOn = s.birdsOn,
                )
                GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ovTex)
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            }
        }

        val workStartNs = System.nanoTime()

        val liveView = AtmosphereMath.computeCameraViewParams(
            t = simHours,
            lat = s.lat,
            doy = AtmosphereMath.doyNow(),
            camEff = camEff,
            windDir = s.windDir,
            nowMs = System.currentTimeMillis(),
            scenicMoon = s.scenicMoon,
            autoMode = s.autoMode,
            sunPathMode = s.sunPathMode,
            sunsetWaterPos = s.sunsetWaterPos,
            camBase = s.cam,
            moonPathMode = s.moonPathMode,
            moonWaterPos = s.moonWaterPos,
        )

        val shipRes = shipGlRenderer.render(
            screenW = cvWidth,
            screenH = cvHeight,
            ship = ship,
            shipOn = s.shipOn,
            shipQuality = s.shipQuality,
            effectiveTiltX = effectiveTiltX,
            effectiveTiltY = effectiveTiltY,
            pit = pit,
            rollWave = rollWave,
            camY = (4.5 + bobY).safeF(4.5f),
            timeSec = timeSec,
            wind = s.wind,
            fog = s.fog,
            sunDir = liveView.sun,
            sunColor = p.sunL,
            moonDir = liveView.moon,
            moonL = p.moonL,
            ambientColor = p.amb,
            colorProfile = s.colorProfile,
            params = p,
        )

        val curShipNow = ship
        liveShipSnapshot = LiveShipSnapshot(
            active = shipRes.hasShip && curShipNow != null,
            x = curShipNow?.x ?: 0.0,
            z = curShipNow?.z ?: 0.0,
            psi = curShipNow?.psi ?: 0.0,
            mode = curShipNow?.mode ?: 0,
            age = curShipNow?.t ?: 0.0,
            shipId = curShipNow?.shipId ?: s.selectedShipId,
            camEff = camEff,
            behindLighthouse = shipRes.behindLighthouse,
            aspect = cvWidth.toFloat() / max(1, cvHeight).toFloat(),
        )

        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_SCISSOR_TEST)
        GLES20.glColorMask(true, true, true, true)
        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glEnableVertexAttribArray(0)
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, 0)

        // Pass 1: Render scene to offscreen FBO
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fbo)
        GLES20.glViewport(0, 0, sw, sh)
        GLES20.glUseProgram(p1)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, lutTex)
        GLES20.glUniform1i(u1.getValue("uSky"), 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE3)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, nrmTex)
        GLES20.glUniform1i(u1.getValue("uNrm"), 3)

        val spPal = p.sunsetPalette
        val sceneNormBase = AtmosphereMath.computeNormScale(sw, sh)
        val viewBoundX = 0.5 * sw.toDouble() / max(2.0, sceneNormBase) / 1.15 + 0.16
        GLES20.glUniform2f(u1.getValue("uRes"), sw.toFloat(), sh.toFloat())
        GLES20.glUniform2f(u1.getValue("uTilt"), effectiveTiltX.safeF(), effectiveTiltY.safeF())
        GLES20.glUniform1f(u1.getValue("uTime"), timeSec.safeF())
        GLES20.glUniform1f(u1.getValue("uCloud"), s.cloud.safeF())
        GLES20.glUniform1f(u1.getValue("uWind"), s.wind.safeF())
        GLES20.glUniform1f(u1.getValue("uRain"), s.rain.safeF())
        GLES20.glUniform1f(u1.getValue("uFog"), s.fog.safeF())
        GLES20.glUniform1f(u1.getValue("uFlash"), flash.safeF())
        GLES20.glUniform1f(u1.getValue("uMoonPh"), p.moonPh.safeF(0.5f))
        GLES20.glUniform1f(u1.getValue("uMoonL"), p.moonL.safeF())
        GLES20.glUniform1f(u1.getValue("uStar"), p.star.safeF())
        GLES20.glUniform1f(u1.getValue("uWDir"), liveView.wdir.safeF())
        GLES20.glUniform1f(u1.getValue("uStarRot"), p.starRot.safeF())
        GLES20.glUniform1f(u1.getValue("uBow"), p.bow.safeF())
        GLES20.glUniform1f(u1.getValue("uBolt"), bolt.safeF(0.5f))
        GLES20.glUniform1f(u1.getValue("uNight"), p.night2.safeF())
        GLES20.glUniform1f(u1.getValue("uVivid"), if (s.colorProfile == ColorProfile.VIVID) 1f else 0f)
        GLES20.glUniform1f(u1.getValue("uSunsetStr"), p.sunsetStrength.safeF())
        GLES20.glUniform1f(u1.getValue("uNightShade"), p.nightShade.safeF())
        val camAzRad = (camEff - 180.0) * AtmosphereMath.D
        GLES20.glUniform1f(u1.getValue("uNormBase"), sceneNormBase.safeF(100f))
        GLES20.glUniform1f(u1.getValue("uCamAz"), camAzRad.safeF(0f))
        GLES20.glUniform1f(u1.getValue("uSingleScreen"), if (singleScreenActive) 1f else 0f)
        GLES20.glUniform1f(u1.getValue("uViewBoundX"), viewBoundX.safeF(0.6f))
        GLES20.glUniform3fv(u1.getValue("uObj"), 1, p.obj, 0)
        GLES20.glUniform3f(u1.getValue("uLook"), pit.safeF(), rollWave.safeF(), bobY.safeF())
        GLES20.glUniform4f(
            u1.getValue("uLH"),
            liveView.lh.safeF(),
            p.lhMode.ordinal.toFloat(),
            liveView.lhFixedB.safeF(),
            s.lhStyle.ordinal.toFloat(),
        )
        GLES20.glUniform3f(
            u1.getValue("uCloudLayers"),
            p.cloudLow.safeF(),
            p.cloudMid.safeF(),
            p.cloudHigh.safeF(),
        )
        GLES20.glUniform3f(u1.getValue("uSun"), liveView.sun[0].safeF(), liveView.sun[1].safeF(1f), liveView.sun[2].safeF())
        GLES20.glUniform3f(u1.getValue("uSunL"), p.sunL[0].safeF(), p.sunL[1].safeF(), p.sunL[2].safeF())
        GLES20.glUniform3f(u1.getValue("uSunD"), p.sunD[0].safeF(), p.sunD[1].safeF(), p.sunD[2].safeF())
        GLES20.glUniform3f(u1.getValue("uMoon"), liveView.moon[0].safeF(), liveView.moon[1].safeF(), liveView.moon[2].safeF(1f))
        GLES20.glUniform3f(u1.getValue("uAmb"), p.amb[0].safeF(0.1f), p.amb[1].safeF(0.1f), p.amb[2].safeF(0.1f))
        GLES20.glUniform3f(u1.getValue("uPole"), liveView.pole[0].safeF(), liveView.pole[1].safeF(1f), liveView.pole[2].safeF())
        GLES20.glUniform3f(u1.getValue("uSunsetGlow"), spPal.horizonGlow[0].safeF(), spPal.horizonGlow[1].safeF(), spPal.horizonGlow[2].safeF())
        GLES20.glUniform3f(u1.getValue("uSunsetZenith"), spPal.zenithTint[0].safeF(), spPal.zenithTint[1].safeF(), spPal.zenithTint[2].safeF())
        GLES20.glUniform3f(u1.getValue("uSunsetCloudWarm"), spPal.cloudWarm[0].safeF(), spPal.cloudWarm[1].safeF(), spPal.cloudWarm[2].safeF())
        GLES20.glUniform3f(u1.getValue("uSunsetCloudCool"), spPal.cloudCool[0].safeF(), spPal.cloudCool[1].safeF(), spPal.cloudCool[2].safeF())
        GLES20.glUniform3f(u1.getValue("uSunsetWaterGlint"), spPal.waterGlint[0].safeF(), spPal.waterGlint[1].safeF(), spPal.waterGlint[2].safeF())
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 3)

        // Pass 2: Bicubic upscale, sharpen, 3D ship + water reflection, crisp overlay, glass droplets, weather HUD, dither
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glViewport(0, 0, cvWidth, cvHeight)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_SCISSOR_TEST)
        GLES20.glColorMask(true, true, true, true)
        GLES20.glUseProgram(p2)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, fbTex)
        GLES20.glUniform1i(u2.getValue("uScene"), 1)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ovTex)
        GLES20.glUniform1i(u2.getValue("uOv"), 2)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE3)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shipRes.shipTex)
        GLES20.glUniform1i(u2.getValue("uShip"), 3)
        GLES20.glUniform4f(
            u2.getValue("uShipReflect"),
            shipRes.waterlineV,
            shipRes.reflectAlpha,
            (0.0025f + 0.011f * s.wind.toFloat()).coerceIn(0.0025f, 0.014f),
            if (!shipRes.hasShip) 0f else if (shipRes.behindLighthouse) 2f else 1f,
        )
        GLES20.glActiveTexture(GLES20.GL_TEXTURE4)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, hudTex)
        GLES20.glUniform1i(u2.getValue("uHud"), 4)
        if (s.showWeatherHud && cvWidth > 120 && cvHeight > 120) {
            val hud = weatherHudRenderer.renderIfNeeded(cvWidth, s, simHours, p.elDeg)
            if (hud.changed) {
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, hud.bitmap, 0)
            }
            val wNorm = hud.widthPx.toFloat() / cvWidth.toFloat()
            val hNorm = hud.heightPx.toFloat() / cvHeight.toFloat()
            val x0Norm = ((cvWidth - hud.widthPx) * 0.5f) / cvWidth.toFloat()
            val topBase = safeTopPx.toFloat().coerceAtLeast(cvHeight * 0.03f)
            val usableH = (cvHeight - topBase - hud.heightPx).coerceAtLeast(1f)
            val topPx = topBase + usableH * s.weatherHudTopPct.toFloat().coerceIn(0.02f, 0.60f)
            val y0BottomNorm = (1f - (topPx + hud.heightPx) / cvHeight.toFloat()).coerceIn(0.02f, (0.98f - hNorm).coerceAtLeast(0.02f))
            GLES20.glUniform4f(u2.getValue("uHudRect"), x0Norm, y0BottomNorm, wNorm, hNorm)
        } else {
            GLES20.glUniform4f(u2.getValue("uHudRect"), 0f, 0f, 0f, 0f)
        }
        GLES20.glUniform2f(u2.getValue("uRes"), cvWidth.toFloat(), cvHeight.toFloat())
        GLES20.glUniform2f(u2.getValue("uSceneRes"), sw.toFloat(), sh.toFloat())
        GLES20.glUniform1f(u2.getValue("uTime"), timeSec)
        GLES20.glUniform1f(u2.getValue("uRain"), s.rain.toFloat())
        GLES20.glUniform1f(u2.getValue("uFog"), s.fog.toFloat())
        GLES20.glUniform1f(u2.getValue("uDrops"), if (s.dropsOn) 1f else 0f)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 3)

        val workMs = (System.nanoTime() - workStartNs) / 1_000_000.0
        val effectiveDt = max(dtMs.toDouble(), workMs)
        ema = ema * 0.90 + effectiveDt * 0.10
        frameCount++
        if (firstFrameMs == 0L) firstFrameMs = now
        if (!reportedSceneReady && frameCount >= 4 && now - firstFrameMs >= 220L) {
            reportedSceneReady = true
            onSceneReady?.invoke(true)
        }

        if (frameCount % 20 == 0 || now - statusUpdatedMs > 1200L) {
            statusUpdatedMs = now
            val stats = FpsStats(
                fps = (1000.0 / max(1.0, ema)).roundToInt(),
                sceneWidth = sw,
                sceneHeight = sh,
                screenWidth = cvWidth,
                screenHeight = cvHeight,
            )
            onTelemetry(stats, p.elDeg, simHours)
        }
    }

    private fun computeFinalAmb(p: FrameParams, rain: Double): DoubleArray {
        val a = bkAmb
        val l = (a[0] + a[1] + a[2]) / 3.0
        val o = p.over
        val dayW = AtmosphereMath.clamp((p.elDeg + 1.0) / 14.0, 0.0, 1.0)
        val neutralDay = doubleArrayOf(l * 0.95, l * 0.99, l * 1.06)
        val cloudBright = (1.0 + o * dayW * 0.55 - 0.30 * rain).coerceAtLeast(0.45)
        return DoubleArray(3) { k ->
            val mixed = a[k] * (1.0 - o * 0.85) + neutralDay[k] * (o * 0.85)
            mixed * cloudBright
        }
    }

    private fun bakeStart(p: FrameParams, sunWorld: DoubleArray) {
        bkParams = p
        bkRow = 0
        bkSunWorld = sunWorld.copyOf()
        bkEx = p.exp
    }

    private fun bakeSlice(budgetMs: Double) {
        if (bkRow >= AtmosphereMath.LH) return
        val bp = bkParams ?: return
        val sunW = bkSunWorld ?: return
        val t0 = System.nanoTime()
        while (bkRow < AtmosphereMath.LH && (System.nanoTime() - t0) / 1_000_000.0 < budgetMs) {
            AtmosphereMath.bakeRow(sunW, bp.exp, bkBuf, bkRow)
            bkRow++
        }
        if (bkRow >= AtmosphereMath.LH) {
            System.arraycopy(bkBuf, 0, lutBuf, 0, lutBuf.size)
            lutDirectBuf.clear()
            lutDirectBuf.put(lutBuf)
            lutDirectBuf.position(0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, lutTex)
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA,
                AtmosphereMath.LW, AtmosphereMath.LH, 0,
                GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, lutDirectBuf,
            )
            val amb = AtmosphereMath.skyAmbient(lutBuf)
            bkAmb = DoubleArray(3) { amb[it] * 0.9 }
            // Sync curParams.amb & lightModel immediately on the exact frame uSky updates.
            val cur = curParams ?: bp
            val safeCam = if (config.state.cam.isFinite()) config.state.cam else 260.5
            val curCamEff = ((safeCam + yawG + yawD) % 360.0 + 720.0) % 360.0
            val curCamAz = (curCamEff - 180.0) * AtmosphereMath.D
            val updated = cur.copy(amb = computeFinalAmb(cur, config.state.rain))
            curParams = updated
            lightModel = AtmosphereMath.makeLight(updated, lutBuf, curCamAz)
        }
    }

    private fun updateSceneParams(
        now: Long,
        fullBake: Boolean,
        camEffOverride: Double? = null,
    ) {
        val camEff = camEffOverride ?: (((config.state.cam + yawG + yawD) % 360.0 + 720.0) % 360.0)
        val s = config.state.copy(
            t = simHours,
            doy = AtmosphereMath.doyNow(),
            camEff = camEff,
            flash = flash,
            bolt = bolt,
        )
        val p = AtmosphereMath.frameParams(s, System.currentTimeMillis())
        val sp = AtmosphereMath.solarAdjusted(s.t, s.lat, s.doy, s.sunPathMode, s.sunsetWaterPos, s.cam)
        val sunWorld = AtmosphereMath.camVec(sp.el, sp.az, 0.0)
        val prevSun = bkSunWorld
        val needBake = prevSun == null ||
            hypot(hypot(sunWorld[0] - prevSun[0], sunWorld[1] - prevSun[1]), sunWorld[2] - prevSun[2]) > 0.004 ||
            abs(p.exp / bkEx - 1.0) > 0.04

        if (fullBake) {
            bakeStart(p, sunWorld)
            bakeSlice(1e9)
        } else if (needBake) {
            bakeStart(p, sunWorld)
        }

        val updated = p.copy(amb = computeFinalAmb(p, s.rain))
        curParams = updated
        val camAz = (camEff - 180.0) * AtmosphereMath.D
        lightModel = AtmosphereMath.makeLight(updated, lutBuf, camAz)
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            val info = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw RuntimeException("Шейдер: $info")
        }
        return shader
    }

    private fun linkProgram(vs: Int, fs: Int): Int {
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glBindAttribLocation(prog, 0, "a")
        GLES20.glLinkProgram(prog)
        val linked = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linked, 0)
        if (linked[0] == 0) {
            val info = GLES20.glGetProgramInfoLog(prog)
            GLES20.glDeleteProgram(prog)
            throw RuntimeException("Сборка программы: $info")
        }
        return prog
    }
}

package com.example.wallpaper

import android.app.WallpaperManager
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.os.Build
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.ViewConfiguration
import android.view.WindowInsets
import com.example.data.PreferencesRepository
import com.example.data.SavedPreferences
import com.example.data.WeatherRepository
import com.example.sensors.OrientationController
import com.example.simulation.AtmosphereMath
import com.example.simulation.GyroMode
import com.example.simulation.SeaRenderer
import com.example.simulation.SeaState
import com.example.simulation.SunPathMode
import com.example.simulation.SunsetMode
import com.example.simulation.SunsetPalettes
import com.example.simulation.WallpaperScrollMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

class SeaWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = SeaWallpaperEngine()

    private inner class SeaWallpaperEngine : Engine() {

        private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private val prefsRepo = PreferencesRepository(applicationContext)
        private val weatherRepo = WeatherRepository()

        private var timeRevision = 0L
        private var qualityRevision = 0L
        private var currentState = SeaState(
            t = AtmosphereMath.hoursNow(null),
            doy = AtmosphereMath.doyNow(),
        )
        private var lastAppliedPrefs: SavedPreferences? = null
        private val panLock = Any()
        private var detectedScreenCount = 0
        private var hasNativeLauncherScroll = false
        private var lastNativeOffset: Float? = null
        private var nativeMoveCount = 0
        private var lastNativeMoveMs = 0L
        private var nativeOffset = 0.0f
        private var virtualPage = 0
        private var animatedOffset = 0.0
        private var targetVirtualOffset = 0.0
        private var lastPanStepMs = 0L

        private var surfaceWidth = 1080
        private var downX = 0f
        private var downY = 0f
        private var bestDx = 0f
        private var bestDy = 0f
        private var dragStartOffset = 0.0
        private var isLiveDragging = false
        private var swipeConsumed = false
        private val touchSlop by lazy {
            ViewConfiguration.get(applicationContext).scaledTouchSlop.toFloat().coerceAtLeast(16f)
        }

        private var lastWeatherFetchMs = 0L
        private var weatherJob: Job? = null
        private var prefsJob: Job? = null
        private var glThread: WallpaperGlThread? = null
        private var isEngineVisible = false
        private var lockOnlyEngine = false

        private val renderer: SeaRenderer = SeaRenderer(
            onTelemetry = { _, _, _ -> },
            onError = { _ -> },
            appContext = applicationContext,
            onSunsetSymphonyCycle = {
                engineScope.launch {
                    val s = currentState
                    if (!s.sunsetSymphony) return@launch
                    val nextId = SunsetPalettes.nextInOrder(s.activeSunsetId)
                    val pal = SunsetPalettes.VARIANTS.getValue(nextId)
                    currentState = s.copy(
                        sunsetMode = SunsetMode.RANDOM,
                        activeSunsetId = nextId,
                        cloud = pal.suggestedCloud,
                        cloudLow = pal.suggestedCloud * 0.72,
                        cloudMid = pal.suggestedCloud * 0.92,
                        cloudHigh = pal.suggestedCloud * 0.66,
                        wind = pal.suggestedWind,
                        fog = pal.suggestedFog,
                        rain = 0.0,
                        storm = 0.0,
                    )
                    renderer.updateConfig(currentState, timeRevision, qualityRevision)
                }
            },
        )

        private val orientationController = OrientationController(applicationContext) { yawG, pitG, roll, tiltTx, tiltTy ->
            if (currentState.gyroMode != GyroMode.OFF) {
                renderer.yawG = yawG
                renderer.pitG = if (currentState.gyroMode == GyroMode.FULL) pitG else 0.0
                renderer.roll = if (currentState.gyroMode == GyroMode.FULL) roll else 0.0
                renderer.tiltTx = tiltTx
                renderer.tiltTy = tiltTy
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            lockOnlyEngine = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                resolveIsLockOnly(wallpaperFlags)
            } else {
                false
            }
            setTouchEventsEnabled(false)
            renderer.safeTopPx = fallbackStatusBarHeightPx()

            prefsJob = engineScope.launch {
                prefsRepo.preferencesFlow.collect { saved ->
                    applyPreferences(saved)
                }
            }
        }

        private fun resolveIsLockOnly(flags: Int): Boolean {
            return (flags and WallpaperManager.FLAG_LOCK) != 0 &&
                (flags and WallpaperManager.FLAG_SYSTEM) == 0
        }

        override fun onWallpaperFlagsChanged(which: Int) {
            super.onWallpaperFlagsChanged(which)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val nextLockOnly = resolveIsLockOnly(which)
                if (nextLockOnly != lockOnlyEngine) {
                    lockOnlyEngine = nextLockOnly
                    setTouchEventsEnabled(!lockOnlyEngine && currentState.scrollMode == WallpaperScrollMode.PANORAMA)
                    synchronized(panLock) {
                        updatePagePanningLocked()
                    }
                }
            }
        }

        private fun fallbackStatusBarHeightPx(): Int {
            val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
            return if (resId > 0) resources.getDimensionPixelSize(resId) else (28 * resources.displayMetrics.density).roundToInt()
        }

        override fun onApplyWindowInsets(insets: WindowInsets?) {
            super.onApplyWindowInsets(insets)
            if (insets == null) return
            val top = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                insets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout(),
                ).top
            } else {
                @Suppress("DEPRECATION")
                insets.systemWindowInsetTop
            }
            if (top > 0) {
                renderer.safeTopPx = top
            }
        }

        private fun effectivePageCount(): Int = currentState.screenCount.coerceIn(2, 9)

        private fun applyPreferences(saved: SavedPreferences) {
            val prev = lastAppliedPrefs
            lastAppliedPrefs = saved
            if (saved.detectedScreenCount > 0) {
                detectedScreenCount = saved.detectedScreenCount
            }

            if (prev == null || prev.qualityMode != saved.qualityMode) {
                qualityRevision++
            }
            if (prev == null ||
                prev.realTime != saved.realTime ||
                prev.fastDay != saved.fastDay ||
                prev.sunPathMode != saved.sunPathMode ||
                abs(prev.sunsetWaterPos - saved.sunsetWaterPos) > 0.002 ||
                prev.moonPathMode != saved.moonPathMode ||
                abs(prev.moonWaterPos - saved.moonWaterPos) > 0.002 ||
                (!saved.realTime && !saved.fastDay && prev.manualTimeHours != saved.manualTimeHours)
            ) {
                timeRevision++
            }

            val effectiveGyroMode = if (orientationController.isAvailable) saved.gyroMode else GyroMode.OFF
            if (prev == null || prev.gyroMode != saved.gyroMode) {
                orientationController.setGyroMode(effectiveGyroMode)
                if (effectiveGyroMode != GyroMode.OFF && isEngineVisible) {
                    orientationController.start()
                } else {
                    orientationController.stop()
                    renderer.yawG = 0.0
                    renderer.pitG = 0.0
                    renderer.roll = 0.0
                    renderer.tiltTx = 0.0
                    renderer.tiltTy = 0.0
                }
            }

            val targetTime = if (saved.realTime) {
                AtmosphereMath.hoursNow(currentState.utcOffsetSeconds)
            } else {
                saved.manualTimeHours
            }

            val coordsChanged = prev == null || prev.lat != saved.lat || prev.lon != saved.lon
            val autoTurnedOn = (prev?.autoMode != true) && saved.autoMode

            currentState = if (saved.autoMode && prev != null && prev.autoMode) {
                currentState.copy(
                    autoMode = true,
                    lat = saved.lat,
                    lon = saved.lon,
                    qualityMode = saved.qualityMode,
                    gyroMode = effectiveGyroMode,
                    waveBob = saved.waveBob,
                    cam = saved.cam,
                    camPitch = saved.camPitch,
                    lhOn = saved.lhOn,
                    lhMode = saved.lhMode,
                    lhStyle = saved.lhStyle,
                    shipOn = saved.shipOn,
                    selectedShipId = saved.selectedShipId,
                    shipRotationMode = saved.shipRotationMode,
                    shipQuality = saved.shipQuality,
                    birdsOn = saved.birdsOn,
                    dropsOn = saved.dropsOn,
                    fastShip = saved.fastShip,
                    scrollMode = saved.scrollMode,
                    screenCount = saved.screenCount,
                    homeScreenIndex = saved.homeScreenIndex,
                    scrollSpanDeg = saved.scrollSpanDeg,
                    scrollReverse = saved.scrollReverse,
                    colorProfile = saved.colorProfile,
                    scenicMoon = saved.scenicMoon,
                    sunsetMode = saved.sunsetMode,
                    activeSunsetId = saved.activeSunsetId,
                    showWeatherHud = saved.showWeatherHud,
                    weatherHudTopPct = saved.weatherHudTopPct,
                    cityName = saved.cityName.ifBlank { currentState.cityName },
                    temperatureC = currentState.temperatureC ?: saved.temperatureC,
                    weatherCode = if (currentState.weatherCode >= 0) currentState.weatherCode else saved.weatherCode,
                    precipitationMm = if (lastWeatherFetchMs > 0L) currentState.precipitationMm else saved.precipitationMm,
                    realTime = true,
                    fastDay = false,
                    nightShade = saved.nightShade,
                    sunsetSymphony = false,
                    sunPathMode = saved.sunPathMode,
                    sunsetWaterPos = saved.sunsetWaterPos,
                    moonPathMode = saved.moonPathMode,
                    moonWaterPos = saved.moonWaterPos,
                )
            } else {
                currentState.copy(
                    autoMode = saved.autoMode,
                    lat = saved.lat,
                    lon = saved.lon,
                    qualityMode = saved.qualityMode,
                    gyroMode = effectiveGyroMode,
                    waveBob = saved.waveBob,
                    wind = saved.wind,
                    cloud = saved.cloud,
                    cloudLow = saved.cloudLow,
                    cloudMid = saved.cloudMid,
                    cloudHigh = saved.cloudHigh,
                    rain = saved.rain,
                    fog = saved.fog,
                    storm = saved.storm,
                    cam = saved.cam,
                    camPitch = saved.camPitch,
                    windDir = saved.windDir,
                    realTime = if (saved.autoMode) true else saved.realTime,
                    fastDay = if (saved.autoMode) false else saved.fastDay,
                    t = targetTime,
                    doy = AtmosphereMath.doyNow(),
                    lhOn = saved.lhOn,
                    lhMode = saved.lhMode,
                    lhStyle = saved.lhStyle,
                    shipOn = saved.shipOn,
                    selectedShipId = saved.selectedShipId,
                    shipRotationMode = saved.shipRotationMode,
                    shipQuality = saved.shipQuality,
                    birdsOn = saved.birdsOn,
                    dropsOn = saved.dropsOn,
                    fastShip = saved.fastShip,
                    scrollMode = saved.scrollMode,
                    screenCount = saved.screenCount,
                    homeScreenIndex = saved.homeScreenIndex,
                    scrollSpanDeg = saved.scrollSpanDeg,
                    scrollReverse = saved.scrollReverse,
                    colorProfile = saved.colorProfile,
                    scenicMoon = saved.scenicMoon,
                    sunsetMode = saved.sunsetMode,
                    activeSunsetId = saved.activeSunsetId,
                    showWeatherHud = saved.showWeatherHud,
                    weatherHudTopPct = saved.weatherHudTopPct,
                    cityName = saved.cityName,
                    temperatureC = saved.temperatureC,
                    weatherCode = saved.weatherCode,
                    precipitationMm = saved.precipitationMm,
                    nightShade = saved.nightShade,
                    sunsetSymphony = saved.sunsetSymphony,
                    sunPathMode = saved.sunPathMode,
                    sunsetWaterPos = saved.sunsetWaterPos,
                    moonPathMode = saved.moonPathMode,
                    moonWaterPos = saved.moonWaterPos,
                )
            }

            synchronized(panLock) {
                val pages = effectivePageCount()
                if (prev == null ||
                    prev.scrollMode != saved.scrollMode ||
                    prev.homeScreenIndex != saved.homeScreenIndex ||
                    prev.screenCount != saved.screenCount
                ) {
                    hasNativeLauncherScroll = false
                    lastNativeOffset = null
                    nativeMoveCount = 0
                    virtualPage = (saved.homeScreenIndex - 1).coerceIn(0, pages - 1)
                    val homeFrac = virtualPage.toDouble() / (pages - 1).toDouble()
                    targetVirtualOffset = homeFrac
                    animatedOffset = homeFrac
                } else {
                    virtualPage = virtualPage.coerceIn(0, pages - 1)
                    targetVirtualOffset = virtualPage.toDouble() / (pages - 1).toDouble()
                }
                updatePagePanningLocked()
            }

            // Enable touch listener strictly to detect launcher page swipes in PANORAMA mode on Home screens
            // (never intercept touch swipes on Lock Screen so unlock gestures work normally).
            setTouchEventsEnabled(!lockOnlyEngine && saved.scrollMode == WallpaperScrollMode.PANORAMA)

            renderer.pitD = if (currentState.camPitch.isFinite()) currentState.camPitch else 0.0
            renderer.updateConfig(currentState, timeRevision, qualityRevision)

            if (saved.autoMode) {
                if (weatherJob == null || autoTurnedOn || coordsChanged) {
                    startWeatherPolling()
                }
            } else {
                weatherJob?.cancel()
                weatherJob = null
            }
        }

        private fun updatePagePanningLocked() {
            if (lockOnlyEngine || currentState.scrollMode != WallpaperScrollMode.PANORAMA) {
                renderer.yawD = 0.0
                return
            }
            val pages = effectivePageCount()
            val clampedHome = currentState.homeScreenIndex.coerceIn(1, pages)
            val homeFraction = (clampedHome - 1).toDouble() / (pages - 1).toDouble()
            val activeOffset = if (hasNativeLauncherScroll) {
                nativeOffset.toDouble().coerceIn(0.0, 1.0)
            } else {
                animatedOffset.coerceIn(0.0, 1.0)
            }
            val signedSpan = if (currentState.scrollReverse) {
                -currentState.scrollSpanDeg
            } else {
                currentState.scrollSpanDeg
            }
            val yaw = (activeOffset - homeFraction) * signedSpan
            renderer.yawD = if (yaw.isFinite()) yaw else 0.0
        }

        private fun stepBeforeFrame() {
            synchronized(panLock) {
                if (currentState.scrollMode == WallpaperScrollMode.PANORAMA && !hasNativeLauncherScroll) {
                    val now = SystemClock.uptimeMillis()
                    val dt = if (lastPanStepMs == 0L) 16L else (now - lastPanStepMs).coerceIn(1L, 64L)
                    lastPanStepMs = now
                    val alpha = (1.0 - kotlin.math.exp(-dt / 52.0)).coerceIn(0.08, 0.55)
                    val diff = targetVirtualOffset - animatedOffset
                    if (abs(diff) > 0.0005) {
                        animatedOffset += diff * alpha
                    } else {
                        animatedOffset = targetVirtualOffset
                    }
                    updatePagePanningLocked()
                } else {
                    lastPanStepMs = 0L
                }
            }
        }

        private fun startWeatherPolling() {
            weatherJob?.cancel()
            weatherJob = engineScope.launch {
                while (isActive) {
                    if (isEngineVisible || lastWeatherFetchMs == 0L) {
                        fetchAndApplyWeather()
                    }
                    delay(600_000L)
                }
            }
        }

        private suspend fun fetchAndApplyWeather() {
            val lat = currentState.lat
            val lon = currentState.lon
            try {
                val snap = weatherRepo.fetchWeather(lat, lon)
                lastWeatherFetchMs = SystemClock.elapsedRealtime()
                timeRevision++
                val updatedHours = AtmosphereMath.hoursNow(snap.utcOffsetSeconds)
                currentState = currentState.copy(
                    utcOffsetSeconds = snap.utcOffsetSeconds,
                    t = updatedHours,
                    wind = snap.wind,
                    cloud = snap.cloud,
                    cloudLow = snap.cloudLow,
                    cloudMid = snap.cloudMid,
                    cloudHigh = snap.cloudHigh,
                    rain = snap.rain,
                    fog = snap.fog,
                    storm = snap.storm,
                    windDir = snap.windDir,
                    temperatureC = snap.temperatureC,
                    weatherCode = snap.weatherCode,
                    precipitationMm = snap.precipitationMm,
                    realTime = true,
                    fastDay = false,
                )
                renderer.updateConfig(currentState, timeRevision, qualityRevision)
            } catch (_: Exception) {
                // Keep showing cached/last-known state gracefully on transient network failure
            }
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            glThread?.requestExitAndWait()
            val frame = holder.surfaceFrame
            val width = frame.width().coerceAtLeast(2)
            val height = frame.height().coerceAtLeast(2)
            if (width > 2) surfaceWidth = width
            val thread = WallpaperGlThread(
                surfaceHolder = holder,
                initialWidth = width,
                initialHeight = height,
                renderer = renderer,
                initialPaused = !isEngineVisible,
                onBeforeFrame = ::stepBeforeFrame,
            )
            glThread = thread
            thread.start()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            if (width > 2) surfaceWidth = width
            glThread?.onResize(width, height)
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            glThread?.requestExitAndWait()
            glThread = null
            super.onSurfaceDestroyed(holder)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            isEngineVisible = visible
            if (visible) {
                renderer.forceImmediateAtmosphereRefresh()
                glThread?.setPaused(false)
                if (currentState.gyroMode != GyroMode.OFF) {
                    orientationController.start()
                }
                val now = SystemClock.elapsedRealtime()
                if (currentState.autoMode && now - lastWeatherFetchMs > 600_000L) {
                    startWeatherPolling()
                }
            } else {
                glThread?.setPaused(true)
                orientationController.stop()
            }
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int,
        ) {
            super.onOffsetsChanged(xOffset, yOffset, xOffsetStep, yOffsetStep, xPixelOffset, yPixelOffset)
            if (!xOffset.isFinite()) return
            val clamped = xOffset.coerceIn(0f, 1f)

            synchronized(panLock) {
                nativeOffset = clamped

                if (!isPreview && !lockOnlyEngine) {
                    val hasStepSupport = xOffsetStep.isFinite() && xOffsetStep > 0.001f
                    if (!hasStepSupport) {
                        // Launcher explicitly does not scroll wallpaper pages: stay on virtual paging
                        // centered on the user's chosen homeScreenIndex rather than snapping to xOffset=0.
                        hasNativeLauncherScroll = false
                        lastNativeOffset = null
                        nativeMoveCount = 0
                    } else {
                        val prevNative = lastNativeOffset
                        lastNativeOffset = clamped
                        if (prevNative != null) {
                            val delta = abs(clamped - prevNative)
                            if (delta > 0.003f) {
                                val nowMs = SystemClock.uptimeMillis()
                                lastNativeMoveMs = nowMs
                                if (delta < 0.45f || nativeMoveCount >= 1) {
                                    hasNativeLauncherScroll = true
                                }
                                nativeMoveCount++
                            }
                        }
                        if (hasNativeLauncherScroll) {
                            val curPages = effectivePageCount()
                            virtualPage = (clamped * (curPages - 1)).roundToInt().coerceIn(0, curPages - 1)
                            animatedOffset = clamped.toDouble()
                            targetVirtualOffset = clamped.toDouble()
                        }
                    }

                    val pages = if (xOffsetStep.isFinite()) {
                        when {
                            xOffsetStep > 0.001f && xOffsetStep < 0.99f ->
                                ((1.0f / xOffsetStep).roundToInt() + 1).coerceIn(2, 12)
                            xOffsetStep >= 0.99f -> 2
                            else -> null
                        }
                    } else {
                        null
                    }
                    if (pages != null && pages != detectedScreenCount) {
                        detectedScreenCount = pages
                        engineScope.launch {
                            prefsRepo.setDetectedScreenCount(pages)
                        }
                    }
                }

                updatePagePanningLocked()
            }
        }

        override fun onTouchEvent(event: MotionEvent) {
            super.onTouchEvent(event)
            synchronized(panLock) {
                if (lockOnlyEngine || currentState.scrollMode != WallpaperScrollMode.PANORAMA) {
                    return
                }
                if (hasNativeLauncherScroll) {
                    return
                }
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.x
                        downY = event.y
                        bestDx = 0f
                        bestDy = 0f
                        swipeConsumed = false
                        isLiveDragging = false
                        val pages = effectivePageCount()
                        dragStartOffset = virtualPage.toDouble() / (pages - 1).toDouble()
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (swipeConsumed) return
                        val dx = event.x - downX
                        val dy = event.y - downY
                        if (abs(dx) > abs(bestDx)) bestDx = dx
                        if (abs(dy) > abs(bestDy)) bestDy = dy
                        val widthPx = surfaceWidth.coerceAtLeast(320).toDouble()
                        val pages = effectivePageCount()
                        val atEdgeOverscroll = (virtualPage == 0 && dx > 0f) || (virtualPage >= pages - 1 && dx < 0f)
                        if (atEdgeOverscroll) {
                            return
                        }
                        val pageFracDelta = -(dx.toDouble() / widthPx) / (pages - 1).toDouble()
                        if (abs(dx) > abs(dy) * 1.15f && abs(dx) > 6f) {
                            isLiveDragging = true
                            val liveOffset = (dragStartOffset + pageFracDelta).coerceIn(0.0, 1.0)
                            animatedOffset = liveOffset
                            targetVirtualOffset = liveOffset
                            updatePagePanningLocked()
                        }
                        val moveThreshold = maxOf(touchSlop * 0.9f, 20f)
                        if (abs(dx) >= moveThreshold && abs(dx) > abs(dy) * 1.15f) {
                            swipeConsumed = true
                            isLiveDragging = false
                            stepVirtualPage(dx)
                        }
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        if (swipeConsumed) {
                            isLiveDragging = false
                            return
                        }
                        val dx = event.x - downX
                        val dy = event.y - downY
                        val effDx = if (abs(dx) >= abs(bestDx)) dx else bestDx
                        val effDy = if (abs(dy) >= abs(bestDy)) dy else bestDy
                        val pages = effectivePageCount()
                        val atEdgeOverscroll = (virtualPage == 0 && effDx > 0f) || (virtualPage >= pages - 1 && effDx < 0f)
                        // Launchers like MagicOS / One UI often intercept horizontal drags and send
                        // ACTION_CANCEL after ~8-14px; catch valid page swipes, but ignore left-feed / edge overscroll.
                        val endThreshold = if (event.actionMasked == MotionEvent.ACTION_CANCEL) {
                            maxOf(touchSlop * 0.35f, 8f)
                        } else {
                            maxOf(touchSlop * 0.65f, 14f)
                        }
                        if (!atEdgeOverscroll && abs(effDx) >= endThreshold && abs(effDx) > abs(effDy) * 1.1f) {
                            swipeConsumed = true
                            stepVirtualPage(effDx)
                        } else if (isLiveDragging) {
                            targetVirtualOffset = virtualPage.toDouble() / (pages - 1).toDouble()
                        }
                        isLiveDragging = false
                    }
                }
            }
        }

        private fun stepVirtualPage(dx: Float) {
            val pages = effectivePageCount()
            val deltaPage = if (dx < 0f) 1 else -1
            virtualPage = (virtualPage + deltaPage).coerceIn(0, pages - 1)
            targetVirtualOffset = virtualPage.toDouble() / (pages - 1).toDouble()
        }

        override fun onDestroy() {
            weatherJob?.cancel()
            prefsJob?.cancel()
            orientationController.stop()
            glThread?.requestExitAndWait()
            glThread = null
            engineScope.cancel()
            super.onDestroy()
        }
    }
}

private class WallpaperGlThread(
    private val surfaceHolder: SurfaceHolder,
    initialWidth: Int,
    initialHeight: Int,
    private val renderer: SeaRenderer,
    initialPaused: Boolean,
    private val onBeforeFrame: () -> Unit,
) : Thread("SeaWallpaperGlThread") {

    private val lock = Object()
    private var shouldExit = false
    private var exited = false
    private var paused = initialPaused
    private var width = initialWidth
    private var height = initialHeight
    private var sizeChanged = true
    private var initialFramesRemaining = 2

    fun setPaused(value: Boolean) {
        synchronized(lock) {
            paused = value
            lock.notifyAll()
        }
    }

    fun onResize(newWidth: Int, newHeight: Int) {
        synchronized(lock) {
            if (width != newWidth || height != newHeight) {
                width = newWidth
                height = newHeight
                sizeChanged = true
                if (initialFramesRemaining < 1) initialFramesRemaining = 1
                lock.notifyAll()
            }
        }
    }

    fun requestExitAndWait() {
        synchronized(lock) {
            shouldExit = true
            lock.notifyAll()
            while (!exited) {
                try {
                    lock.wait(200)
                    if (!isAlive) break
                } catch (_: InterruptedException) {
                    currentThread().interrupt()
                    break
                }
            }
        }
    }

    override fun run() {
        try {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_LESS_FAVORABLE)
        } catch (_: Throwable) {
        }
        var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
        var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE

        try {
            val surface = surfaceHolder.surface
            if (surface == null || !surface.isValid) {
                return
            }

            eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (eglDisplay == EGL14.EGL_NO_DISPLAY) {
                throw IllegalStateException("eglGetDisplay failed")
            }
            val version = IntArray(2)
            if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) {
                throw IllegalStateException("eglInitialize failed")
            }

            val configAttribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_NONE,
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(eglDisplay, configAttribs, 0, configs, 0, 1, numConfigs, 0) ||
                numConfigs[0] <= 0 ||
                configs[0] == null
            ) {
                throw IllegalStateException("eglChooseConfig failed")
            }
            val eglConfig = configs[0]!!

            val ctxAttribs = intArrayOf(
                EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
                EGL14.EGL_NONE,
            )
            eglContext = EGL14.eglCreateContext(eglDisplay, eglConfig, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            if (eglContext == EGL14.EGL_NO_CONTEXT) {
                throw IllegalStateException("eglCreateContext failed")
            }

            val surfAttribs = intArrayOf(EGL14.EGL_NONE)
            eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, eglConfig, surface, surfAttribs, 0)
            if (eglSurface == EGL14.EGL_NO_SURFACE) {
                throw IllegalStateException("eglCreateWindowSurface failed")
            }

            if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) {
                throw IllegalStateException("eglMakeCurrent failed")
            }
            EGL14.eglSwapInterval(eglDisplay, 1)

            GLES20.glClearColor(0.024f, 0.063f, 0.110f, 1.0f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
            EGL14.eglSwapBuffers(eglDisplay, eglSurface)

            renderer.onSurfaceCreated(null, null)

            while (true) {
                val curWidth: Int
                val curHeight: Int
                val doResize: Boolean
                synchronized(lock) {
                    // Always render initial frames before pausing so Lock Screen & preview surfaces
                    // display the real sea/sky immediately even before onVisibilityChanged(true).
                    while (!shouldExit && paused && initialFramesRemaining <= 0) {
                        try {
                            lock.wait()
                        } catch (_: InterruptedException) {
                            shouldExit = true
                        }
                    }
                    if (shouldExit) return
                    if (initialFramesRemaining > 0) {
                        initialFramesRemaining--
                    }
                    curWidth = width
                    curHeight = height
                    doResize = sizeChanged
                    sizeChanged = false
                }

                if (doResize && curWidth > 0 && curHeight > 0) {
                    renderer.onSurfaceChanged(null, curWidth, curHeight)
                }

                onBeforeFrame()
                renderer.onDrawFrame(null)
                if (!EGL14.eglSwapBuffers(eglDisplay, eglSurface)) {
                    val err = EGL14.eglGetError()
                    if (err == EGL14.EGL_CONTEXT_LOST) {
                        break
                    }
                }
            }
        } catch (t: Throwable) {
            renderer.reportExternalError(t.message ?: "EGL wallpaper initialization failed")
        } finally {
            if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(
                    eglDisplay,
                    EGL14.EGL_NO_SURFACE,
                    EGL14.EGL_NO_SURFACE,
                    EGL14.EGL_NO_CONTEXT,
                )
                if (eglSurface != EGL14.EGL_NO_SURFACE) {
                    EGL14.eglDestroySurface(eglDisplay, eglSurface)
                }
                if (eglContext != EGL14.EGL_NO_CONTEXT) {
                    EGL14.eglDestroyContext(eglDisplay, eglContext)
                }
                EGL14.eglTerminate(eglDisplay)
            }
            synchronized(lock) {
                exited = true
                lock.notifyAll()
            }
        }
    }
}

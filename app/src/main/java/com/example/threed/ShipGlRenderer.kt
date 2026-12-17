package com.example.threed

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.simulation.AtmosphereMath
import com.example.simulation.ColorProfile
import com.example.simulation.FrameParams
import com.example.simulation.ShipId
import com.example.simulation.ShipQuality
import com.example.simulation.ShipState
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

class ShipGlRenderer(private val context: Context?) {

    data class RenderResult(
        val hasShip: Boolean = false,
        val shipTex: Int = 0,
        val waterlineV: Float = 0.5f,
        val reflectAlpha: Float = 0f,
        val behindLighthouse: Boolean = false,
    )

    private class GpuSubMesh(
        val subMesh: SubMesh,
        val vboId: Int,
        val iboId: Int,
        val indexCount: Int,
    )

    private class GpuOar(
        val oar: OarPart,
        val gpuMesh: GpuSubMesh,
    )

    private class GpuModel(
        val meshes: List<GpuSubMesh>,
        val oars: List<GpuOar>,
        val silmarilLocal: FloatArray,
    )

    private class GpuTexTriple(
        val albedoId: Int,
        val normalId: Int,
        val roughAoId: Int,
    )

    private var program = 0
    private var shipFbo = 0
    private var shipTex = 0
    private var depthRb = 0
    private var fboWidth = 0
    private var fboHeight = 0

    private val uLoc = HashMap<String, Int>()
    private val models = HashMap<ShipId, GpuModel>()
    private val materialTextures = HashMap<MaterialType, GpuTexTriple>()
    private var loadedTexQuality: ShipQuality? = null
    private var initialized = false

    private val vpMat = FloatArray(16)
    private val shipModelMat = FloatArray(16)
    private val oarModelMat = FloatArray(16)
    private val tmpMat = FloatArray(16)
    private val silWorldPos = FloatArray(4)

    fun resetGlState() {
        initialized = false
        program = 0
        shipFbo = 0
        shipTex = 0
        depthRb = 0
        fboWidth = 0
        fboHeight = 0
        loadedTexQuality = null
        uLoc.clear()
        models.clear()
        materialTextures.clear()
    }

    fun initGl(forceReset: Boolean = false) {
        if (forceReset) {
            resetGlState()
        } else if (initialized) {
            return
        }
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, ShipShaders.VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, ShipShaders.FRAGMENT_SHADER)
        program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glBindAttribLocation(program, 0, "aPos")
        GLES20.glBindAttribLocation(program, 1, "aNormal")
        GLES20.glBindAttribLocation(program, 2, "aUV")
        GLES20.glBindAttribLocation(program, 3, "aTangent")
        GLES20.glBindAttribLocation(program, 4, "aClothWeight")
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            val err = GLES20.glGetProgramInfoLog(program)
            GLES20.glDeleteProgram(program)
            program = 0
            throw RuntimeException("Ship shader link error: $err")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)

        uLoc.clear()
        listOf(
            "uVP", "uModel", "uTime", "uWindStrength", "uIsSail",
            "uAlbedoMap", "uNormalMap", "uRoughAoMap",
            "uCameraPos", "uSunDir", "uSunColor", "uMoonDir", "uMoonColor",
            "uAmbientColor", "uFogColor", "uSkyZenith", "uSkyHorizon", "uOceanDeep",
            "uSunsetGlow", "uWaterGlint", "uCloudWarm", "uSunsetStr", "uNight", "uOvercast", "uVivid",
            "uSilmarilWorldPos", "uSilmarilGlow", "uWaterlineY", "uFogAmt",
            "uRoughness", "uMetallic", "uSpecular", "uEmissiveBoost",
        ).forEach { name -> uLoc[name] = GLES20.glGetUniformLocation(program, name) }

        val fbos = IntArray(1)
        GLES20.glGenFramebuffers(1, fbos, 0)
        shipFbo = fbos[0]

        val texs = IntArray(1)
        GLES20.glGenTextures(1, texs, 0)
        shipTex = texs[0]
        GLES20.glActiveTexture(GLES20.GL_TEXTURE5)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shipTex)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)

        val rbs = IntArray(1)
        GLES20.glGenRenderbuffers(1, rbs, 0)
        depthRb = rbs[0]

        models[ShipId.VINGILOT_LARGE] = uploadModel(VingilotRiggingBuilder.buildCompleteVingilot())
        models[ShipId.VINGILOT_MINI] = uploadModel(MiniVingilotBuilder.buildCompleteMiniVingilot())
        initialized = true
    }

    private fun Double.safeF(fallback: Float = 0f): Float {
        val f = toFloat()
        return if (f.isFinite()) f else fallback
    }

    private fun Float.safeF(fallback: Float = 0f): Float = if (isFinite()) this else fallback

    private fun ensureTextures(quality: ShipQuality) {
        if (loadedTexQuality == quality && materialTextures.isNotEmpty()) return
        loadedTexQuality = quality
        if (materialTextures.isNotEmpty()) {
            val ids = IntArray(materialTextures.size * 3)
            var idx = 0
            for (t in materialTextures.values) {
                ids[idx++] = t.albedoId
                ids[idx++] = t.normalId
                ids[idx++] = t.roughAoId
            }
            GLES20.glDeleteTextures(ids.size, ids, 0)
            materialTextures.clear()
        }

        val generated = ProceduralTextureGenerator.loadOrGenerateAll(context, quality.textureMaxSize)
        val fallbackWood = generated[MaterialType.NIMBRETHIL_WOOD]
        val fallbackGold = generated[MaterialType.GILDED_TRIM]
        val fallbackSilver = generated[MaterialType.SILVER_MITHRIL]

        for (mat in MaterialType.entries) {
            val texSet = generated[mat] ?: when (mat) {
                MaterialType.LANTERN_GLOW -> fallbackSilver
                MaterialType.SILMARIL_GEM -> fallbackGold
                else -> fallbackWood
            } ?: continue
            materialTextures[mat] = GpuTexTriple(
                albedoId = uploadBitmap(texSet.albedo),
                normalId = uploadBitmap(texSet.normal),
                roughAoId = uploadBitmap(texSet.roughAo),
            )
        }
        // Only recycle newly created bitmaps after GL upload
        val recycled = HashSet<Any>()
        for (texSet in generated.values) {
            if (recycled.add(texSet.albedo)) texSet.albedo.recycle()
            if (recycled.add(texSet.normal)) texSet.normal.recycle()
            if (recycled.add(texSet.roughAo)) texSet.roughAo.recycle()
        }
    }

    private fun ensureFboSize(width: Int, height: Int, quality: ShipQuality) {
        var targetW = max(2, (width * quality.fboScale).roundToInt())
        var targetH = max(2, (height * quality.fboScale).roundToInt())
        val maxShipEdge = when (quality) {
            ShipQuality.LOW -> 800
            ShipQuality.AUTO -> if (max(width, height) >= 2000) 1024 else 1280
            ShipQuality.GOOD -> 1440
            ShipQuality.BEST -> 1800
        }
        val longest = max(targetW, targetH)
        if (longest > maxShipEdge) {
            val k = maxShipEdge.toDouble() / longest.toDouble()
            targetW = max(2, (targetW * k).roundToInt())
            targetH = max(2, (targetH * k).roundToInt())
        }
        if (targetW == fboWidth && targetH == fboHeight) return
        fboWidth = targetW
        fboHeight = targetH

        GLES20.glActiveTexture(GLES20.GL_TEXTURE5)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shipTex)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA,
            fboWidth, fboHeight, 0,
            GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null,
        )
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)

        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, depthRb)
        GLES20.glRenderbufferStorage(GLES20.GL_RENDERBUFFER, GLES20.GL_DEPTH_COMPONENT16, fboWidth, fboHeight)

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, shipFbo)
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, shipTex, 0)
        GLES20.glFramebufferRenderbuffer(GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT, GLES20.GL_RENDERBUFFER, depthRb)
        val status = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER)
        if (status != GLES20.GL_FRAMEBUFFER_COMPLETE) {
            fboWidth = 0
            fboHeight = 0
        }
        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, 0)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
    }

    fun render(
        screenW: Int,
        screenH: Int,
        ship: ShipState?,
        shipOn: Boolean,
        shipQuality: ShipQuality,
        effectiveTiltX: Double,
        effectiveTiltY: Double,
        pit: Double,
        rollWave: Double,
        camY: Float,
        timeSec: Float,
        wind: Double,
        fog: Double,
        sunDir: DoubleArray,
        sunColor: DoubleArray,
        moonDir: DoubleArray,
        moonL: Double,
        ambientColor: DoubleArray,
        colorProfile: ColorProfile = ColorProfile.VIVID,
        params: FrameParams,
    ): RenderResult {
        if (!initialized) initGl()
        ensureTextures(shipQuality)
        ensureFboSize(screenW, screenH, shipQuality)

        if (fboWidth < 2 || fboHeight < 2 || ship == null || !shipOn || ship.z <= 14.0) {
            return RenderResult(hasShip = false, shipTex = shipTex, waterlineV = 0.5f, reflectAlpha = 0f)
        }

        val gpuModel = models[ship.shipId] ?: return RenderResult(hasShip = false, shipTex = shipTex)

        // Exact SeaShaders.kt camera position & projection matrix
        buildSeaVpMatrix(
            width = screenW,
            height = screenH,
            camY = camY,
            tiltX = effectiveTiltX,
            tiltY = effectiveTiltY,
            pit = pit,
            rl = rollWave,
            outMat = vpMat,
        )

        // Build right-handed orthonormal ship basis matching OverlayModels & wake ribbon
        val scale = if (ship.shipId == ShipId.VINGILOT_LARGE) 2.95f else 2.85f
        val cosP = cos(ship.psi)
        val sinP = sin(ship.psi)
        val cosPt = cos(ship.pitch)
        val sinPt = sin(ship.pitch)
        val cosH = cos(ship.heel)
        val sinH = sin(ship.heel)

        val fX = (sinP * cosPt).toFloat()
        val fY = sinPt.toFloat()
        val fZ = (cosP * cosPt).toFloat()

        val r0X = cosP.toFloat()
        val r0Y = 0f
        val r0Z = (-sinP).toFloat()

        // u0 = F x r0
        val u0X = fY * r0Z - fZ * r0Y
        val u0Y = fZ * r0X - fX * r0Z
        val u0Z = fX * r0Y - fY * r0X

        val rX = (r0X * cosH - u0X * sinH).toFloat()
        val rY = (r0Y * cosH - u0Y * sinH).toFloat()
        val rZ = (r0Z * cosH - u0Z * sinH).toFloat()

        val uX = (u0X * cosH + r0X * sinH).toFloat()
        val uY = (u0Y * cosH + r0Y * sinH).toFloat()
        val uZ = (u0Z * cosH + r0Z * sinH).toFloat()

        // Local y ~ 0.08 sits at mean waterline bob level
        val waterlineY = (0.04 + ship.bob).safeF(0.04f)
        val originY = waterlineY - 0.14f * scale

        shipModelMat[0] = rX * scale; shipModelMat[1] = rY * scale; shipModelMat[2] = rZ * scale; shipModelMat[3] = 0f
        shipModelMat[4] = uX * scale; shipModelMat[5] = uY * scale; shipModelMat[6] = uZ * scale; shipModelMat[7] = 0f
        shipModelMat[8] = fX * scale; shipModelMat[9] = fY * scale; shipModelMat[10] = fZ * scale; shipModelMat[11] = 0f
        shipModelMat[12] = ship.x.safeF(); shipModelMat[13] = originY; shipModelMat[14] = ship.z.safeF(40f); shipModelMat[15] = 1f

        // Projected waterline V for real-time water reflection
        val clipY = vpMat[1] * shipModelMat[12] + vpMat[5] * waterlineY + vpMat[9] * shipModelMat[14] + vpMat[13]
        val clipW = vpMat[3] * shipModelMat[12] + vpMat[7] * waterlineY + vpMat[11] * shipModelMat[14] + vpMat[15]
        val waterlineV = if (clipW > 0.1f && clipY.isFinite()) ((clipY / clipW) * 0.5f + 0.5f).coerceIn(0.05f, 0.92f) else 0.5f

        Matrix.multiplyMV(
            silWorldPos, 0,
            shipModelMat, 0,
            floatArrayOf(gpuModel.silmarilLocal[0], gpuModel.silmarilLocal[1], gpuModel.silmarilLocal[2], 1f), 0,
        )

        // Render 3D vessel to offscreen FBO with explicit clean GLES 2.0 state
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, shipFbo)
        GLES20.glViewport(0, 0, fboWidth, fboHeight)
        GLES20.glDisable(GLES20.GL_SCISSOR_TEST)
        GLES20.glDisable(GLES20.GL_STENCIL_TEST)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glColorMask(true, true, true, true)
        GLES20.glDepthMask(true)
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        // Because SeaShaders projection maps (+X,+Y,+Z) right-up-away, outward CCW triangles wind CW on screen
        GLES20.glFrontFace(GLES20.GL_CW)

        GLES20.glUseProgram(program)
        GLES20.glUniformMatrix4fv(uLoc.getValue("uVP"), 1, false, vpMat, 0)
        GLES20.glUniform1f(uLoc.getValue("uTime"), timeSec.safeF())
        GLES20.glUniform1f(uLoc.getValue("uWindStrength"), wind.safeF().coerceIn(0f, 1f))
        GLES20.glUniform3f(uLoc.getValue("uCameraPos"), 0f, camY, 0f)
        GLES20.glUniform3f(uLoc.getValue("uSunDir"), sunDir[0].safeF(), sunDir[1].safeF(0.3f), sunDir[2].safeF(0.95f))
        GLES20.glUniform3f(uLoc.getValue("uSunColor"), sunColor[0].safeF(), sunColor[1].safeF(), sunColor[2].safeF())
        GLES20.glUniform3f(uLoc.getValue("uMoonDir"), moonDir[0].safeF(), moonDir[1].safeF(0.45f), moonDir[2].safeF(0.89f))

        val nightF = params.night2.safeF().coerceIn(0f, 1f)
        val nightTone = (1.0f + params.nightShade.safeF() * 0.78f).coerceIn(0.24f, 1.85f)
        val ml = moonL.safeF().coerceAtLeast(0f)
        val spPal = params.sunsetPalette
        val sunStr = params.sunsetStrength.safeF().coerceIn(0f, 1f)
        val dayW = 1.0f - nightF
        val nightDim = dayW + nightF * nightTone

        GLES20.glUniform3f(
            uLoc.getValue("uMoonColor"),
            (0.14f * ml + 0.018f * nightF) * nightTone,
            (0.20f * ml + 0.028f * nightF) * nightTone,
            (0.34f * ml + 0.056f * nightF) * nightTone,
        )
        GLES20.glUniform3f(
            uLoc.getValue("uAmbientColor"),
            ambientColor[0].safeF(0.05f) * nightDim,
            ambientColor[1].safeF(0.05f) * nightDim,
            ambientColor[2].safeF(0.08f) * nightDim,
        )

        val horizonR = (ambientColor[0].safeF(0.05f) * 1.18f * nightDim + spPal.horizonGlow[0].safeF() * sunStr * 0.58f).coerceIn(0.006f, 1.8f)
        val horizonG = (ambientColor[1].safeF(0.05f) * 1.22f * nightDim + spPal.horizonGlow[1].safeF() * sunStr * 0.48f).coerceIn(0.008f, 1.8f)
        val horizonB = (ambientColor[2].safeF(0.08f) * 1.28f * nightDim + spPal.horizonGlow[2].safeF() * sunStr * 0.40f).coerceIn(0.016f, 1.8f)
        val zenithR = (horizonR * 0.45f + spPal.zenithTint[0].safeF() * sunStr * 0.35f).coerceIn(0.004f, 1.4f)
        val zenithG = (horizonG * 0.55f + spPal.zenithTint[1].safeF() * sunStr * 0.35f).coerceIn(0.006f, 1.4f)
        val zenithB = (horizonB * 0.80f + spPal.zenithTint[2].safeF() * sunStr * 0.40f).coerceIn(0.014f, 1.6f)

        val fogAmtSafe = fog.safeF().coerceIn(0f, 1f)
        val fogScale = (1.0f + fogAmtSafe * 0.42f) * (1.0f - 0.30f * nightF)
        val fogR = (horizonR * fogScale).coerceIn(0.006f, 1.8f)
        val fogG = (horizonG * fogScale).coerceIn(0.008f, 1.8f)
        val fogB = (horizonB * fogScale).coerceIn(0.016f, 1.9f)

        GLES20.glUniform3f(uLoc.getValue("uFogColor"), fogR, fogG, fogB)
        GLES20.glUniform3f(uLoc.getValue("uSkyZenith"), zenithR, zenithG, zenithB)
        GLES20.glUniform3f(uLoc.getValue("uSkyHorizon"), horizonR, horizonG, horizonB)
        GLES20.glUniform3f(
            uLoc.getValue("uOceanDeep"),
            0.003f * nightTone + 0.020f * dayW,
            0.006f * nightTone + 0.058f * dayW,
            0.014f * nightTone + 0.115f * dayW,
        )
        GLES20.glUniform3f(uLoc.getValue("uSunsetGlow"), spPal.horizonGlow[0].safeF(), spPal.horizonGlow[1].safeF(), spPal.horizonGlow[2].safeF())
        GLES20.glUniform3f(uLoc.getValue("uWaterGlint"), spPal.waterGlint[0].safeF(), spPal.waterGlint[1].safeF(), spPal.waterGlint[2].safeF())
        GLES20.glUniform3f(uLoc.getValue("uCloudWarm"), spPal.cloudWarm[0].safeF(), spPal.cloudWarm[1].safeF(), spPal.cloudWarm[2].safeF())
        GLES20.glUniform1f(uLoc.getValue("uSunsetStr"), sunStr)
        GLES20.glUniform1f(uLoc.getValue("uNight"), nightF)
        GLES20.glUniform1f(uLoc.getValue("uOvercast"), params.over.safeF().coerceIn(0f, 1f))
        GLES20.glUniform1f(uLoc.getValue("uVivid"), if (colorProfile == ColorProfile.VIVID) 1f else 0f)
        GLES20.glUniform3f(uLoc.getValue("uSilmarilWorldPos"), silWorldPos[0].safeF(), silWorldPos[1].safeF(12f), silWorldPos[2].safeF(40f))
        GLES20.glUniform1f(uLoc.getValue("uSilmarilGlow"), (0.24f + 1.24f * nightF + 0.42f * sunStr).coerceIn(0.24f, 1.65f))
        GLES20.glUniform1f(uLoc.getValue("uWaterlineY"), waterlineY)
        GLES20.glUniform1f(uLoc.getValue("uFogAmt"), fogAmtSafe)

        GLES20.glUniform1i(uLoc.getValue("uAlbedoMap"), 5)
        GLES20.glUniform1i(uLoc.getValue("uNormalMap"), 6)
        GLES20.glUniform1i(uLoc.getValue("uRoughAoMap"), 7)

        // Draw static hull, sails, rigging, lanterns, Silmaril, helmsman
        GLES20.glUniformMatrix4fv(uLoc.getValue("uModel"), 1, false, shipModelMat, 0)
        for (gm in gpuModel.meshes) {
            drawGpuSubMesh(gm)
        }

        // Draw wind-adaptive animated pure-gold oars (calm rowing vs stowed under wind)
        val deploy = ship.oarDeploy.safeF().coerceIn(0f, 1f)
        val phase = ship.oarPhase.safeF()
        for (go in gpuModel.oars) {
            val oar = go.oar
            val strokeAngle = phase + oar.index * 0.18f
            // Active rowing sweep (yaw) & dip (roll): blade dips during pull (sin>0), lifts & feathers during recovery
            val rowSweepYaw = -oar.side * (cos(strokeAngle) * 0.34f) * deploy
            val rowDipRoll = -oar.side * (sin(strokeAngle) * 0.24f) * deploy
            // Smooth unshipping lift as oars swing inboard over the rail
            val unshipLift = sin(deploy * PI.toFloat()).coerceAtLeast(0f) * 0.24f
            val stowT = 1f - deploy
            val totalYaw = rowSweepYaw + oar.stowYawRad * stowT
            val totalRoll = rowDipRoll + oar.side * (oar.stowRollRad * stowT + unshipLift)

            val ox = oar.pivot.x + oar.stowOffset.x * stowT
            val oy = oar.pivot.y + oar.stowOffset.y * stowT
            val oz = oar.pivot.z + oar.stowOffset.z * stowT

            Matrix.setIdentityM(tmpMat, 0)
            Matrix.translateM(tmpMat, 0, ox, oy, oz)
            Matrix.rotateM(tmpMat, 0, Math.toDegrees(totalYaw.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.rotateM(tmpMat, 0, Math.toDegrees(totalRoll.toDouble()).toFloat(), 0f, 0f, 1f)
            Matrix.multiplyMM(oarModelMat, 0, shipModelMat, 0, tmpMat, 0)

            GLES20.glUniformMatrix4fv(uLoc.getValue("uModel"), 1, false, oarModelMat, 0)
            drawGpuSubMesh(go.gpuMesh)
        }

        // Clean GL state restoration before Pass 1 & Pass 2 fullscreen quad passes
        GLES20.glDisableVertexAttribArray(1)
        GLES20.glDisableVertexAttribArray(2)
        GLES20.glDisableVertexAttribArray(3)
        GLES20.glDisableVertexAttribArray(4)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES20.glFrontFace(GLES20.GL_CCW)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)

        val calmReflect = (1.0f - wind.safeF() * 0.65f).coerceIn(0.28f, 0.85f) * (1.0f - fogAmtSafe * 0.72f)
        val shipDist = kotlin.math.hypot(ship.x, ship.z).toFloat()
        val farFade = 1.0f - ((shipDist - 460f) / 220f).coerceIn(0f, 1f)
        val behindLh = ship.mode == 5 || ship.mode == 6 || ship.z > 235.0
        return RenderResult(
            hasShip = true,
            shipTex = shipTex,
            waterlineV = waterlineV,
            reflectAlpha = calmReflect * 0.56f * farFade,
            behindLighthouse = behindLh,
        )
    }

    private fun drawGpuSubMesh(gm: GpuSubMesh) {
        val mat = gm.subMesh.material
        val tex = materialTextures[mat] ?: return

        if (mat.doubleSided) {
            GLES20.glDisable(GLES20.GL_CULL_FACE)
        } else {
            GLES20.glEnable(GLES20.GL_CULL_FACE)
            GLES20.glCullFace(GLES20.GL_BACK)
        }

        GLES20.glActiveTexture(GLES20.GL_TEXTURE5)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex.albedoId)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE6)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex.normalId)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE7)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex.roughAoId)

        GLES20.glUniform1f(uLoc.getValue("uRoughness"), mat.roughness)
        GLES20.glUniform1f(uLoc.getValue("uMetallic"), mat.metallic)
        GLES20.glUniform1f(uLoc.getValue("uSpecular"), mat.specular)
        GLES20.glUniform1f(uLoc.getValue("uEmissiveBoost"), mat.emissiveBoost)
        GLES20.glUniform1f(uLoc.getValue("uIsSail"), if (gm.subMesh.isSail) 1f else 0f)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, gm.vboId)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, gm.iboId)

        GLES20.glEnableVertexAttribArray(0)
        GLES20.glVertexAttribPointer(0, 3, GLES20.GL_FLOAT, false, SubMesh.STRIDE_BYTES, 0)
        GLES20.glEnableVertexAttribArray(1)
        GLES20.glVertexAttribPointer(1, 3, GLES20.GL_FLOAT, false, SubMesh.STRIDE_BYTES, 12)
        GLES20.glEnableVertexAttribArray(2)
        GLES20.glVertexAttribPointer(2, 2, GLES20.GL_FLOAT, false, SubMesh.STRIDE_BYTES, 24)
        GLES20.glEnableVertexAttribArray(3)
        GLES20.glVertexAttribPointer(3, 3, GLES20.GL_FLOAT, false, SubMesh.STRIDE_BYTES, 32)
        GLES20.glEnableVertexAttribArray(4)
        GLES20.glVertexAttribPointer(4, 1, GLES20.GL_FLOAT, false, SubMesh.STRIDE_BYTES, 44)

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, gm.indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
    }

    private fun buildSeaVpMatrix(
        width: Int,
        height: Int,
        camY: Float,
        tiltX: Double,
        tiltY: Double,
        pit: Double,
        rl: Double,
        outMat: FloatArray,
    ) {
        val k = 1.15f
        val normBase = AtmosphereMath.computeNormScale(width, height).toFloat()
        val scaleX = 2.0f * (normBase / width.coerceAtLeast(2).toFloat())
        val scaleY = 2.0f * (normBase / height.coerceAtLeast(2).toFloat())
        val cRl = cos(rl).toFloat()
        val sRl = sin(rl).toFloat()
        val txOff = (-tiltX * 0.12).safeF()
        val tyOff = (0.10 - tiltY * 0.12 - tan(pit) * 1.15).safeF()

        val near = 3.5f
        val far = 2000.0f
        val depthA = (far + near) / (far - near)
        val depthB = (-2.0f * far * near) / (far - near)

        // Column-major 4x4 matching SeaShaders.kt & OverlayCanvasRenderer.kt pixel-for-pixel
        outMat[0] = scaleX * cRl * k
        outMat[1] = scaleY * (-sRl * k)
        outMat[2] = 0f
        outMat[3] = 0f

        outMat[4] = scaleX * sRl * k
        outMat[5] = scaleY * (cRl * k)
        outMat[6] = 0f
        outMat[7] = 0f

        outMat[8] = scaleX * (cRl * txOff + sRl * tyOff)
        outMat[9] = scaleY * (-sRl * txOff + cRl * tyOff)
        outMat[10] = depthA
        outMat[11] = 1.0f

        outMat[12] = scaleX * (-sRl * k * camY)
        outMat[13] = scaleY * (-cRl * k * camY)
        outMat[14] = depthB
        outMat[15] = 0f
    }

    private fun uploadModel(model: VingilotModel): GpuModel {
        val gpuMeshes = model.subMeshes.map { uploadSubMesh(it) }
        val gpuOars = model.oars.map { GpuOar(it, uploadSubMesh(it.subMesh)) }
        return GpuModel(gpuMeshes, gpuOars, model.silmarilPos)
    }

    private fun uploadSubMesh(subMesh: SubMesh): GpuSubMesh {
        val bufs = IntArray(2)
        GLES20.glGenBuffers(2, bufs, 0)
        val vboId = bufs[0]
        val iboId = bufs[1]

        val vBuf = ByteBuffer.allocateDirect(subMesh.vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(subMesh.vertices)
        vBuf.position(0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, subMesh.vertices.size * 4, vBuf, GLES20.GL_STATIC_DRAW)

        val iBuf = ByteBuffer.allocateDirect(subMesh.indices.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .put(subMesh.indices)
        iBuf.position(0)

        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, subMesh.indices.size * 2, iBuf, GLES20.GL_STATIC_DRAW)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)

        return GpuSubMesh(subMesh, vboId, iboId, subMesh.indices.size)
    }

    private fun uploadBitmap(bmp: android.graphics.Bitmap): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glActiveTexture(GLES20.GL_TEXTURE5)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        return id
    }

    private fun compileShader(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        val st = IntArray(1)
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, st, 0)
        if (st[0] == 0) {
            val info = GLES20.glGetShaderInfoLog(s)
            GLES20.glDeleteShader(s)
            throw RuntimeException("Ship shader compile ($type): $info")
        }
        return s
    }
}

package com.example.ui

import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Sailing
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.simulation.AtmosphereMath
import com.example.simulation.MoonPathMode
import com.example.simulation.SeaRenderer
import com.example.simulation.SeaState
import com.example.simulation.ShipCatalog
import com.example.simulation.ShipState
import com.example.simulation.SunPathMode
import com.example.ui.theme.ChipBackground
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.SeaFoamInk
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SunAmber
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

private enum class HiddenTopic {
    SUN,
    MOON,
    SHIPS,
}

private val SHIP_MODE_COLORS = listOf(
    Color(0xFF38BDF8), // 0 diagonal
    Color(0xFFFBBF24), // 1 mid L->R
    Color(0xFFF472B6), // 2 mid R->L
    Color(0xFFC084FC), // 3 fade to horizon point
    Color(0xFF34D399), // 4 emerge from horizon point
    Color(0xFFFB7185), // 5 far behind lighthouse L->R
    Color(0xFF22D3EE), // 6 far behind lighthouse R->L
)

private val SHIP_MODE_LABELS = listOf(
    "0 · Диагональ",
    "1 · Горизонт →",
    "2 · Горизонт ←",
    "3 · Уход в точку",
    "4 · Выход из точки",
    "5 · За маяком →",
    "6 · За маяком ←",
)

private fun azToCompassDeg(azRad: Double): Double =
    (((azRad / AtmosphereMath.D + 180.0) % 360.0) + 360.0) % 360.0

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HiddenTrajectoriesTab(
    uiState: SeaUiState,
    liveShipProvider: () -> SeaRenderer.LiveShipSnapshot,
    modifier: Modifier = Modifier,
) {
    var expandedTopic by remember { mutableStateOf<HiddenTopic?>(null) }
    var liveTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(320L)
            liveTick++
        }
    }

    val s = uiState.seaState
    val liveShip = remember(liveTick) { liveShipProvider() }
    val camEff = if (liveShip.camEff.isFinite()) liveShip.camEff else s.cam
    val nowMs = remember(liveTick) { System.currentTimeMillis() }

    val sunNow = AtmosphereMath.solarAdjusted(
        h = s.t,
        lat = s.lat,
        doy = s.doy,
        sunPathMode = s.sunPathMode,
        sunsetWaterPos = s.sunsetWaterPos,
        camDeg = s.cam,
    )
    val sunTimesToday = AtmosphereMath.sunTimes(s.lat, s.doy)
    val moonNow = AtmosphereMath.moonAdjusted(
        h = s.t,
        lat = s.lat,
        doy = s.doy,
        nowMs = nowMs,
        scenicMoon = s.scenicMoon,
        autoMode = s.autoMode,
        moonPathMode = s.moonPathMode,
        moonWaterPos = s.moonWaterPos,
        camDeg = s.cam,
    )

    val sunSubtitle = "${if (s.sunPathMode == SunPathMode.ANCHORED) "Портретный фокус" else "Естественный"} · ${azToCompassDeg(sunNow.az).roundToInt()}° / ${"%.1f".format(sunNow.el / AtmosphereMath.D)}°"
    val sunCaption = "Суточная дуга солнца, точка захода относительно маяка (268°), рамки 9:16 и 16:9. Сейчас ${AtmosphereMath.formatHours(s.t)} · восход ~${AtmosphereMath.formatHours(sunTimesToday.sunriseHours)}, закат ~${AtmosphereMath.formatHours(sunTimesToday.sunsetHours)}."

    val moonSubtitle = "${if (s.scenicMoon && !s.autoMode) "Художественная" else "Астрономическая"} · ${azToCompassDeg(moonNow.az).roundToInt()}° / ${"%.1f".format(moonNow.el / AtmosphereMath.D)}°"
    val moonCaption = "Живая траектория луны (${if (s.moonPathMode == MoonPathMode.ANCHORED) "привязка к воде" else "естественный ход"}), фаза ${(moonNow.phase * 100).roundToInt()}% и положение относительно луча маяка."

    val shipSubtitle = if (liveShip.active) {
        "В море: маршрут ${liveShip.mode} · ${liveShip.z.roundToInt()} м${if (liveShip.behindLighthouse) " (за маяком)" else ""}"
    } else {
        "Схема 7 маршрутов (0–6) относительно маяка"
    }
    val shipCaption = "Вид сверху: 0–2 ближний и средний ход, 3 и 4 — уход и выход из точки на горизонте (до 700 м), 5 и 6 — дальний проход (½ маяка) за островом с уходом вдаль."

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SunAmber.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, SunAmber.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = SunAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Скрытый радар траекторий (живое превью)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = SeaFoamInk,
                    )
                }
                Text(
                    text = "Все 3 схемы пересчитываются в реальном времени для камеры ${camEff.roundToInt()}°, текущих координат и погоды. Нажмите на карточку, чтобы увеличить.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SeaFoamInk.copy(alpha = 0.78f),
                )
            }
        }

        TrajectoryPreviewCard(
            topic = HiddenTopic.SUN,
            title = "Траектория солнца",
            subtitle = sunSubtitle,
            caption = sunCaption,
            icon = Icons.Rounded.WbSunny,
            iconTint = SunAmber,
            seaState = s,
            liveShip = liveShip,
            nowMs = nowMs,
            onClick = { expandedTopic = HiddenTopic.SUN },
        )

        TrajectoryPreviewCard(
            topic = HiddenTopic.MOON,
            title = "Траектория луны",
            subtitle = moonSubtitle,
            caption = moonCaption,
            icon = Icons.Rounded.DarkMode,
            iconTint = SkyCyan,
            seaState = s,
            liveShip = liveShip,
            nowMs = nowMs,
            onClick = { expandedTopic = HiddenTopic.MOON },
        )

        TrajectoryPreviewCard(
            topic = HiddenTopic.SHIPS,
            title = "Маршруты кораблей (0–6)",
            subtitle = shipSubtitle,
            caption = shipCaption,
            icon = Icons.Rounded.Sailing,
            iconTint = Color(0xFF34D399),
            seaState = s,
            liveShip = liveShip,
            nowMs = nowMs,
            onClick = { expandedTopic = HiddenTopic.SHIPS },
        )
    }

    val activeTopic = expandedTopic
    if (activeTopic != null) {
        val (title, subtitle, caption) = when (activeTopic) {
            HiddenTopic.SUN -> Triple("Траектория солнца", sunSubtitle, sunCaption)
            HiddenTopic.MOON -> Triple("Траектория луны", moonSubtitle, moonCaption)
            HiddenTopic.SHIPS -> Triple("Маршруты кораблей (0–6)", shipSubtitle, shipCaption)
        }
        Dialog(
            onDismissRequest = { expandedTopic = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .heightIn(max = 680.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SeaFoamInk,
                            )
                            Text(
                                text = "$subtitle · Камера ${camEff.roundToInt()}°",
                                style = MaterialTheme.typography.labelSmall,
                                color = SkyCyan,
                            )
                        }
                        IconButton(onClick = { expandedTopic = null }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Закрыть",
                                tint = SeaFoamInk,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(310.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF040C18)),
                        ) {
                            when (activeTopic) {
                                HiddenTopic.SUN -> drawSkyTrajectory(
                                    isSun = true,
                                    seaState = s,
                                    liveShip = liveShip,
                                    nowMs = nowMs,
                                    detailed = true,
                                )
                                HiddenTopic.MOON -> drawSkyTrajectory(
                                    isSun = false,
                                    seaState = s,
                                    liveShip = liveShip,
                                    nowMs = nowMs,
                                    detailed = true,
                                )
                                HiddenTopic.SHIPS -> drawShipsTrajectory(
                                    seaState = s,
                                    liveShip = liveShip,
                                    detailed = true,
                                )
                            }
                        }

                        Text(
                            text = caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = SeaFoamInk.copy(alpha = 0.85f),
                        )

                        if (activeTopic == HiddenTopic.SHIPS) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SHIP_MODE_LABELS.forEachIndexed { idx, lbl ->
                                    val active = liveShip.active && liveShip.mode == idx
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (active) Color.White.copy(alpha = 0.16f) else ChipBackground,
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) Color.White.copy(alpha = 0.6f) else GlassBorder,
                                        ),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(SHIP_MODE_COLORS[idx]),
                                            )
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                color = SeaFoamInk,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrajectoryPreviewCard(
    topic: HiddenTopic,
    title: String,
    subtitle: String,
    caption: String,
    icon: ImageVector,
    iconTint: Color,
    seaState: SeaState,
    liveShip: SeaRenderer.LiveShipSnapshot,
    nowMs: Long,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ChipBackground,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(Color(0xFF040C18)),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    when (topic) {
                        HiddenTopic.SUN -> drawSkyTrajectory(
                            isSun = true,
                            seaState = seaState,
                            liveShip = liveShip,
                            nowMs = nowMs,
                            detailed = false,
                        )
                        HiddenTopic.MOON -> drawSkyTrajectory(
                            isSun = false,
                            seaState = seaState,
                            liveShip = liveShip,
                            nowMs = nowMs,
                            detailed = false,
                        )
                        HiddenTopic.SHIPS -> drawShipsTrajectory(
                            seaState = seaState,
                            liveShip = liveShip,
                            detailed = false,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xCC050E1B),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = null,
                            tint = SeaFoamInk,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "Увеличить",
                            style = MaterialTheme.typography.labelSmall,
                            color = SeaFoamInk,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SeaFoamInk,
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = SkyCyan,
                )
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = SeaFoamInk.copy(alpha = 0.78f),
                )
            }
        }
    }
}

private fun DrawScope.drawSkyTrajectory(
    isSun: Boolean,
    seaState: SeaState,
    liveShip: SeaRenderer.LiveShipSnapshot,
    nowMs: Long,
    detailed: Boolean,
) {
    val camEff = if (liveShip.camEff.isFinite()) liveShip.camEff else seaState.cam
    val aspect = liveShip.aspect.toDouble().coerceIn(0.4, 2.2)

    val minEl = -14.0
    val maxEl = 54.0
    val spanAz = if (detailed) 240.0 else 190.0
    val padL = if (detailed) 38.dp.toPx() else 8.dp.toPx()
    val padR = if (detailed) 14.dp.toPx() else 8.dp.toPx()
    val padT = if (detailed) 22.dp.toPx() else 8.dp.toPx()
    val padB = if (detailed) 24.dp.toPx() else 10.dp.toPx()
    val plotW = (size.width - padL - padR).coerceAtLeast(12f)
    val plotH = (size.height - padT - padB).coerceAtLeast(12f)

    fun toX(compassDeg: Double): Float {
        val rel = AtmosphereMath.wrapDeg(compassDeg - camEff)
        return padL + (((rel + spanAz * 0.5) / spanAz).toFloat()) * plotW
    }

    fun toY(elDeg: Double): Float {
        val t = (elDeg - minEl) / (maxEl - minEl)
        return padT + ((1.0 - t).toFloat()) * plotH
    }

    val horY = toY(0.0)

    drawRect(
        brush = Brush.verticalGradient(
            colors = if (isSun) {
                listOf(Color(0xFF0A1932), Color(0xFF183459), Color(0xFF4C384F))
            } else {
                listOf(Color(0xFF050D1C), Color(0xFF0D1E3A), Color(0xFF193254))
            },
            startY = padT,
            endY = horY,
        ),
        topLeft = Offset(padL, padT),
        size = Size(plotW, (horY - padT).coerceAtLeast(0f)),
    )

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0B2238), Color(0xFF040C18)),
            startY = horY,
            endY = padT + plotH,
        ),
        topLeft = Offset(padL, horY),
        size = Size(plotW, (padT + plotH - horY).coerceAtLeast(0f)),
    )

    clipRect(padL, padT, padL + plotW, padT + plotH) {
        val pLeft = toX(camEff - 33.7)
        val pRight = toX(camEff + 33.7)
        val lLeft = toX(camEff - 50.0)
        val lRight = toX(camEff + 50.0)

        drawRect(
            color = Color(0x1238BDF8),
            topLeft = Offset(lLeft, padT),
            size = Size(lRight - lLeft, plotH),
        )
        drawRect(
            color = Color(0x18FBBF24),
            topLeft = Offset(pLeft, padT),
            size = Size(pRight - pLeft, plotH),
        )

        for (elTick in doubleArrayOf(15.0, 30.0, 45.0)) {
            val yy = toY(elTick)
            drawLine(Color.White.copy(alpha = 0.08f), Offset(padL, yy), Offset(padL + plotW, yy), 1.dp.toPx())
        }

        val normAspect = AtmosphereMath.clamp((aspect - 0.85) / 0.65, 0.0, 1.0)
        val halfFovV = atan((0.5 * (1.0 + normAspect * 0.1)) / 1.15) / AtmosphereMath.D
        val topVisibleEl = AtmosphereMath.clamp(seaState.camPitch + halfFovV - 4.5, 10.0, 48.0)
        val topVisY = toY(topVisibleEl)
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        drawLine(Color(0x5594A3B8), Offset(pLeft, topVisY), Offset(pRight, topVisY), 1.dp.toPx(), pathEffect = dashEffect)
        drawLine(Color(0x77FBBF24), Offset(pLeft, padT), Offset(pLeft, padT + plotH), 1.dp.toPx(), pathEffect = dashEffect)
        drawLine(Color(0x77FBBF24), Offset(pRight, padT), Offset(pRight, padT + plotH), 1.dp.toPx(), pathEffect = dashEffect)
        drawLine(Color(0x5538BDF8), Offset(lLeft, padT), Offset(lLeft, padT + plotH), 1.dp.toPx(), pathEffect = dashEffect)
        drawLine(Color(0x5538BDF8), Offset(lRight, padT), Offset(lRight, padT + plotH), 1.dp.toPx(), pathEffect = dashEffect)

        drawLine(Color(0x997DD3FC), Offset(padL, horY), Offset(padL + plotW, horY), 1.5.dp.toPx())

        // Lighthouse at 268°
        val lhX = toX(268.0)
        val lhTopY = toY(5.6)
        val lhBaseY = toY(-0.5)
        val lhH = (lhBaseY - lhTopY).coerceAtLeast(10f)
        val lhW = (lhH * 0.28f).coerceAtLeast(4f)
        if (seaState.lhOn) {
            val coneLen = if (detailed) 72.dp.toPx() else 34.dp.toPx()
            val conePath = Path().apply {
                moveTo(lhX, lhTopY + 2f)
                lineTo(lhX + coneLen, lhTopY - lhH * 0.35f)
                lineTo(lhX + coneLen, lhTopY + lhH * 0.28f)
                close()
            }
            drawPath(
                path = conePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0x5CFDE047), Color(0x00FDE047)),
                    startX = lhX,
                    endX = lhX + coneLen,
                ),
            )
        }
        val towerPath = Path().apply {
            moveTo(lhX - lhW * 0.5f, lhBaseY)
            lineTo(lhX - lhW * 0.3f, lhTopY + 2f)
            lineTo(lhX + lhW * 0.3f, lhTopY + 2f)
            lineTo(lhX + lhW * 0.5f, lhBaseY)
            close()
        }
        drawPath(towerPath, Color(0xFFE2E8F0))
        drawCircle(if (seaState.lhOn) Color(0xFFFDE047) else Color(0xFF64748B), if (detailed) 3.dp.toPx() else 2.dp.toPx(), Offset(lhX, lhTopY + 2f))

        // Anchored water target line
        val isAnchored = if (isSun) seaState.sunPathMode == SunPathMode.ANCHORED else seaState.moonPathMode == MoonPathMode.ANCHORED
        if (isAnchored) {
            val anchorPos = if (isSun) seaState.sunsetWaterPos else seaState.moonWaterPos
            val anchorCompass = seaState.cam + (AtmosphereMath.clamp(anchorPos, 0.0, 1.0) - 0.5) * 22.0
            val ax = toX(anchorCompass)
            drawLine(
                color = if (isSun) Color(0xBBFB923C) else Color(0xBB93C5FD),
                start = Offset(ax, horY - 6.dp.toPx()),
                end = Offset(ax, horY + 6.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
            )
        }

        // 24h path samples
        data class SkySample(val az: Double, val el: Double, val solEl: Double)
        val samples = ArrayList<SkySample>(97)
        for (i in 0..96) {
            val hVal = i / 96.0 * 24.0
            val solRaw = AtmosphereMath.solar(hVal, seaState.lat, seaState.doy)
            val az: Double
            val el: Double
            if (isSun) {
                val p = AtmosphereMath.solarAdjusted(hVal, seaState.lat, seaState.doy, seaState.sunPathMode, seaState.sunsetWaterPos, seaState.cam)
                az = azToCompassDeg(p.az)
                el = p.el / AtmosphereMath.D
            } else {
                val p = AtmosphereMath.moonAdjusted(hVal, seaState.lat, seaState.doy, nowMs, seaState.scenicMoon, seaState.autoMode, seaState.moonPathMode, seaState.moonWaterPos, seaState.cam)
                az = azToCompassDeg(p.az)
                el = p.el / AtmosphereMath.D
            }
            samples.add(SkySample(az, el, solRaw.el / AtmosphereMath.D))
        }

        val belowDash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        for (i in 1 until samples.size) {
            val a = samples[i - 1]
            val b = samples[i]
            val dAz = abs(AtmosphereMath.wrapDeg(b.az - a.az))
            val relA = AtmosphereMath.wrapDeg(a.az - camEff)
            val relB = AtmosphereMath.wrapDeg(b.az - camEff)
            if (dAz > 40.0 || abs(relB - relA) > 120.0) continue
            val p1 = Offset(toX(a.az), toY(a.el))
            val p2 = Offset(toX(b.az), toY(b.el))
            val midEl = (a.el + b.el) * 0.5
            val midSol = (a.solEl + b.solEl) * 0.5

            val (col, strokePx, eff) = if (isSun) {
                when {
                    midEl < 0.0 -> Triple(Color(0x6B64748B), if (detailed) 1.5.dp.toPx() else 1.1.dp.toPx(), belowDash)
                    midEl < 12.0 -> Triple(Color(0xFFFB923C), if (detailed) 3.dp.toPx() else 2.2.dp.toPx(), null)
                    else -> Triple(Color(0xFFFDE047), if (detailed) 2.5.dp.toPx() else 1.8.dp.toPx(), null)
                }
            } else {
                when {
                    midEl < 0.0 -> Triple(Color(0x5564748B), if (detailed) 1.5.dp.toPx() else 1.1.dp.toPx(), belowDash)
                    midSol > 4.0 -> Triple(Color(0x7094A3B8), if (detailed) 1.7.dp.toPx() else 1.2.dp.toPx(), belowDash)
                    else -> Triple(Color(0xFF93C5FD), if (detailed) 3.dp.toPx() else 2.2.dp.toPx(), null)
                }
            }
            drawLine(col, p1, p2, strokePx, cap = StrokeCap.Round, pathEffect = eff)
        }

        // Current body marker
        val curAz: Double
        val curEl: Double
        if (isSun) {
            val p = AtmosphereMath.solarAdjusted(seaState.t, seaState.lat, seaState.doy, seaState.sunPathMode, seaState.sunsetWaterPos, seaState.cam)
            curAz = azToCompassDeg(p.az)
            curEl = p.el / AtmosphereMath.D
        } else {
            val p = AtmosphereMath.moonAdjusted(seaState.t, seaState.lat, seaState.doy, nowMs, seaState.scenicMoon, seaState.autoMode, seaState.moonPathMode, seaState.moonWaterPos, seaState.cam)
            curAz = azToCompassDeg(p.az)
            curEl = p.el / AtmosphereMath.D
        }
        val cx = toX(curAz)
        val cy = toY(curEl)
        val glowR = if (detailed) 16.dp.toPx() else 10.dp.toPx()
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isSun) listOf(Color(0xF2FFF0A0), Color(0x88FB923C), Color.Transparent)
                else listOf(Color(0xF2E0F2FE), Color(0x7760A5FA), Color.Transparent),
                center = Offset(cx, cy),
                radius = glowR,
            ),
            radius = glowR,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = if (isSun) Color(0xFFFEF08A) else Color(0xFFE0F2FE),
            radius = if (detailed) 5.5.dp.toPx() else 4.dp.toPx(),
            center = Offset(cx, cy),
        )
    }

    drawRect(Color.White.copy(alpha = 0.16f), Offset(padL, padT), Size(plotW, plotH), style = Stroke(1.dp.toPx()))

    if (detailed) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFFCBD5E1).toArgb()
            textSize = 10.dp.toPx()
        }
        textPaint.textAlign = Paint.Align.RIGHT
        for (elTick in doubleArrayOf(0.0, 15.0, 30.0, 45.0)) {
            drawContext.canvas.nativeCanvas.drawText("${elTick.toInt()}°", padL - 5.dp.toPx(), toY(elTick) + 3.dp.toPx(), textPaint)
        }
        textPaint.textAlign = Paint.Align.CENTER
        for (rel in intArrayOf(-90, -45, 0, 45, 90)) {
            val comp = (((camEff + rel) % 360.0) + 360.0) % 360.0
            val xx = toX(comp)
            if (xx >= padL + 16.dp.toPx() && xx <= padL + plotW - 16.dp.toPx()) {
                drawContext.canvas.nativeCanvas.drawText("${comp.roundToInt()}°", xx, padT + plotH + 15.dp.toPx(), textPaint)
            }
        }
        textPaint.color = Color(0xFFFDE047).toArgb()
        val lhX = toX(268.0).coerceIn(padL + 36.dp.toPx(), padL + plotW - 36.dp.toPx())
        drawContext.canvas.nativeCanvas.drawText("Маяк 268°", lhX, padT + 13.dp.toPx(), textPaint)
    }
}

private fun DrawScope.drawShipsTrajectory(
    seaState: SeaState,
    liveShip: SeaRenderer.LiveShipSnapshot,
    detailed: Boolean,
) {
    val camEff = if (liveShip.camEff.isFinite()) liveShip.camEff else seaState.cam
    val padL = if (detailed) 42.dp.toPx() else 8.dp.toPx()
    val padR = if (detailed) 14.dp.toPx() else 8.dp.toPx()
    val padT = if (detailed) 18.dp.toPx() else 8.dp.toPx()
    val padB = if (detailed) 24.dp.toPx() else 10.dp.toPx()
    val plotW = (size.width - padL - padR).coerceAtLeast(12f)
    val plotH = (size.height - padT - padB).coerceAtLeast(12f)

    val xMax = 240.0
    val zMax = 720.0
    fun toX(x: Double): Float = padL + (((x + xMax) / (2.0 * xMax)).toFloat()) * plotW
    fun toY(z: Double): Float = padT + ((1.0 - z / zMax).toFloat()) * plotH

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF040C18), Color(0xFF091B30), Color(0xFF0C2744)),
            startY = padT,
            endY = padT + plotH,
        ),
        topLeft = Offset(padL, padT),
        size = Size(plotW, plotH),
    )

    clipRect(padL, padT, padL + plotW, padT + plotH) {
        val ringDash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        val rings = listOf(
            Triple(100.0, Color(0x2A94A3B8), "100 м"),
            Triple(290.0, Color(0x66FB7185), "290 м · ½ маяка"),
            Triple(460.0, Color(0x44A78BFA), "460 м · растворение"),
            Triple(680.0, Color(0x6638BDF8), "680 м · горизонт"),
        )
        val ringText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9.dp.toPx()
        }
        for ((zr, col, label) in rings) {
            val yy = toY(zr)
            drawLine(col, Offset(padL, yy), Offset(padL + plotW, yy), if (zr == 290.0) 1.3.dp.toPx() else 1.dp.toPx(), pathEffect = ringDash)
            if (detailed) {
                ringText.color = col.copy(alpha = 0.92f).toArgb()
                drawContext.canvas.nativeCanvas.drawText(label, padL + 6.dp.toPx(), yy - 3.dp.toPx(), ringText)
            }
        }

        // Camera FOV cones
        val cx0 = toX(0.0)
        val cz0 = toY(0.0)
        val dx16 = tan(50.0 * AtmosphereMath.D) * zMax
        drawPath(
            path = Path().apply {
                moveTo(cx0, cz0)
                lineTo(toX(-dx16), toY(zMax))
                lineTo(toX(dx16), toY(zMax))
                close()
            },
            color = Color(0x1038BDF8),
        )
        val dx9 = tan(33.7 * AtmosphereMath.D) * zMax
        drawPath(
            path = Path().apply {
                moveTo(cx0, cz0)
                lineTo(toX(-dx9), toY(zMax))
                lineTo(toX(dx9), toY(zMax))
                close()
            },
            color = Color(0x18FBBF24),
        )
        drawLine(Color(0x55FBBF24), Offset(cx0, cz0), Offset(toX(-dx9), toY(zMax)), 1.dp.toPx(), pathEffect = ringDash)
        drawLine(Color(0x55FBBF24), Offset(cx0, cz0), Offset(toX(dx9), toY(zMax)), 1.dp.toPx(), pathEffect = ringDash)

        // Lighthouse island & behind-shadow wedge at 268°
        val lhRelDeg = AtmosphereMath.wrapDeg(268.0 - camEff)
        if (abs(lhRelDeg) < 72.0) {
            val lhTan = tan(lhRelDeg * AtmosphereMath.D)
            val lhZ = 225.0
            val lhX = lhTan * lhZ
            val lx = toX(lhX)
            val ly = toY(lhZ)

            drawPath(
                path = Path().apply {
                    moveTo(lx - 4.dp.toPx(), ly)
                    lineTo(lx + 4.dp.toPx(), ly)
                    lineTo(toX(lhTan * zMax + 26.0), toY(zMax))
                    lineTo(toX(lhTan * zMax - 26.0), toY(zMax))
                    close()
                },
                color = Color(0x16FDE047),
            )
            drawLine(Color(0x77FDE047), Offset(cx0, cz0), Offset(lx, ly), 1.dp.toPx(), pathEffect = ringDash)
            drawCircle(Color(0xFFFDE047), if (detailed) 5.5.dp.toPx() else 3.8.dp.toPx(), Offset(lx, ly))
            if (detailed) {
                ringText.color = Color(0xFFFEF08A).toArgb()
                ringText.textAlign = Paint.Align.CENTER
                drawContext.canvas.nativeCanvas.drawText("Маяк 268°", lx, ly - 8.dp.toPx(), ringText)
                ringText.textAlign = Paint.Align.LEFT
            }
        }

        // All 7 simulated ship routes
        for (m in 0 until 7) {
            val pts = ShipState.simulateRoute(m, seaState.wind, seaState.fastShip)
            if (pts.size < 2) continue
            val active = liveShip.active && liveShip.mode == m
            val col = SHIP_MODE_COLORS[m].copy(alpha = if (active) 1f else 0.72f)
            val path = Path().apply {
                pts.forEachIndexed { idx, (px, pz) ->
                    val sx = toX(px)
                    val sy = toY(pz)
                    if (idx == 0) moveTo(sx, sy) else lineTo(sx, sy)
                }
            }
            drawPath(
                path = path,
                color = col,
                style = Stroke(width = if (active) (if (detailed) 2.8.dp.toPx() else 2.dp.toPx()) else (if (detailed) 1.7.dp.toPx() else 1.2.dp.toPx()), cap = StrokeCap.Round),
            )
            // Start dot & arrow
            drawCircle(col, if (detailed) 2.6.dp.toPx() else 1.8.dp.toPx(), Offset(toX(pts.first().first), toY(pts.first().second)))
            val arrowIdx = ((pts.size * 0.72).toInt()).coerceIn(1, pts.size - 1)
            val pA = pts[arrowIdx - 1]
            val pB = pts[arrowIdx]
            val sxA = toX(pA.first)
            val syA = toY(pA.second)
            val sxB = toX(pB.first)
            val syB = toY(pB.second)
            val ang = atan2((syB - syA).toDouble(), (sxB - sxA).toDouble())
            val aLen = if (detailed) 6.dp.toPx() else 4.dp.toPx()
            drawLine(col, Offset(sxB, syB), Offset(sxB - (cos(ang - 0.5) * aLen).toFloat(), syB - (sin(ang - 0.5) * aLen).toFloat()), 1.6.dp.toPx())
            drawLine(col, Offset(sxB, syB), Offset(sxB - (cos(ang + 0.5) * aLen).toFloat(), syB - (sin(ang + 0.5) * aLen).toFloat()), 1.6.dp.toPx())
        }

        // Live active ship position + heading
        if (liveShip.active) {
            val sx = toX(liveShip.x)
            val sy = toY(liveShip.z)
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = if (detailed) 8.5.dp.toPx() else 5.5.dp.toPx(),
                center = Offset(sx, sy),
                style = Stroke(1.5.dp.toPx()),
            )
            val rotDeg = Math.toDegrees(atan2(sin(liveShip.psi), -cos(liveShip.psi))).toFloat()
            rotate(degrees = rotDeg, pivot = Offset(sx, sy)) {
                val r = if (detailed) 5.5.dp.toPx() else 3.8.dp.toPx()
                val shipTri = Path().apply {
                    moveTo(sx, sy - r)
                    lineTo(sx + r * 0.65f, sy + r * 0.75f)
                    lineTo(sx - r * 0.65f, sy + r * 0.75f)
                    close()
                }
                drawPath(shipTri, Color.White)
            }
            if (detailed) {
                val shipName = ShipCatalog.entryFor(liveShip.shipId).title
                ringText.color = Color.White.toArgb()
                ringText.textAlign = if (sx > padL + plotW * 0.65f) Paint.Align.RIGHT else Paint.Align.LEFT
                val tx = if (sx > padL + plotW * 0.65f) sx - 11.dp.toPx() else sx + 11.dp.toPx()
                drawContext.canvas.nativeCanvas.drawText(
                    "$shipName · x=${liveShip.x.roundToInt()}м z=${liveShip.z.roundToInt()}м",
                    tx,
                    sy.coerceIn(padT + 14.dp.toPx(), padT + plotH - 6.dp.toPx()),
                    ringText,
                )
            }
        }

        drawCircle(Color(0xFF38BDF8), if (detailed) 4.dp.toPx() else 2.5.dp.toPx(), Offset(cx0, cz0 - 2.dp.toPx()))
    }

    drawRect(Color.White.copy(alpha = 0.16f), Offset(padL, padT), Size(plotW, plotH), style = Stroke(1.dp.toPx()))

    if (detailed) {
        val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFFCBD5E1).toArgb()
            textSize = 9.5.dp.toPx()
        }
        axisPaint.textAlign = Paint.Align.RIGHT
        for (zTick in doubleArrayOf(0.0, 290.0, 460.0, 680.0)) {
            drawContext.canvas.nativeCanvas.drawText("${zTick.toInt()}м", padL - 4.dp.toPx(), toY(zTick) + 3.dp.toPx(), axisPaint)
        }
        axisPaint.textAlign = Paint.Align.CENTER
        for (xTick in doubleArrayOf(-200.0, -100.0, 0.0, 100.0, 200.0)) {
            drawContext.canvas.nativeCanvas.drawText("${xTick.toInt()}м", toX(xTick), padT + plotH + 14.dp.toPx(), axisPaint)
        }
    }
}

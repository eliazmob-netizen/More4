package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tablet
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.simulation.CustomPresetSlot
import com.example.simulation.PresetId
import com.example.ui.theme.ChipBackground
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MutedSeaInk
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.SeaFoamInk
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SunAmber

private data class MainPresetItem(
    val id: PresetId,
    val number: String,
    val title: String,
    val caption: String,
    val badge: String,
    val accent: Color,
    val icon: ImageVector,
)

private val MAIN_PRESET_ITEMS = listOf(
    MainPresetItem(
        id = PresetId.AUTO_FULL,
        number = "1",
        title = "Авторежим",
        caption = "Реальное время и погода за окном по GPS",
        badge = "Автопогода, реальное время, один экран",
        accent = SkyCyan,
        icon = Icons.Rounded.Explore,
    ),
    MainPresetItem(
        id = PresetId.AUTO_CLEAR_TIME,
        number = "2",
        title = "Свежий бриз",
        caption = "Живой ход суток с лёгкими облаками и ясным небом.",
        badge = "Реальное время. Только ясная погода, один экран",
        accent = Color(0xFF4CD4B0),
        icon = Icons.Rounded.Schedule,
    ),
    MainPresetItem(
        id = PresetId.CLEAR_NOON,
        number = "3",
        title = "Ясный полдень",
        caption = "Вечный полдень (12:00), лёгкий ветер с редкими облаками и лазурная вода.",
        badge = "Всегда 12 часов дня. Ясная погода. Один экран",
        accent = SunAmber,
        icon = Icons.Rounded.WbSunny,
    ),
    MainPresetItem(
        id = PresetId.DAILY_SUNSET,
        number = "4",
        title = "Симфония заката",
        caption = "Непрерывный закат — каждый цикл открывает новую палитру неба",
        badge = "Всегда закат. Каждые 24 часа новый. Один экран",
        accent = Color(0xFFFF8F5A),
        icon = Icons.Rounded.WbTwilight,
    ),
)

@Composable
fun PresetsDialog(
    activePresetId: PresetId,
    customSlots: List<CustomPresetSlot>,
    onDismiss: () -> Unit,
    onSelectPreset: (PresetId) -> Unit,
    onSaveCustomSlot: (PresetId) -> Unit,
    onRenameCustomSlot: (PresetId, String) -> Unit,
    onOpenGuide: () -> Unit,
) {
    var editingSlotId by remember { mutableStateOf<PresetId?>(null) }
    var draftName by remember { mutableStateOf("") }
    var recentlySavedSlotId by remember { mutableStateOf<PresetId?>(null) }

    LaunchedEffect(recentlySavedSlotId) {
        if (recentlySavedSlotId != null) {
            delay(2200L)
            recentlySavedSlotId = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .padding(14.dp)
                .widthIn(max = 780.dp)
                .fillMaxWidth()
                .heightIn(max = 760.dp)
                .testTag("presets_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, GlassBorder),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GlassSurfaceElevated)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = SunAmber,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Море и небо — выберите сценарий",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = SeaFoamInk,
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Нажмите на нужный режим, откройте ручную настройку или сохраните свой пресет.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSeaInk,
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(40.dp)
                            .background(ChipBackground, CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Закрыть",
                            tint = SeaFoamInk,
                        )
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                ) {
                    val isTabletWide = maxWidth >= 560.dp
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // 1–4 Presets
                        if (isTabletWide) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                MAIN_PRESET_ITEMS.chunked(2).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        rowItems.forEach { item ->
                                            PresetMainCard(
                                                item = item,
                                                selected = activePresetId == item.id,
                                                onClick = { onSelectPreset(item.id) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                MAIN_PRESET_ITEMS.forEach { item ->
                                    PresetMainCard(
                                        item = item,
                                        selected = activePresetId == item.id,
                                        onClick = { onSelectPreset(item.id) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }

                        // 5 Manual Mode
                        Surface(
                            onClick = { onSelectPreset(PresetId.MANUAL) },
                            shape = RoundedCornerShape(18.dp),
                            color = if (activePresetId == PresetId.MANUAL) Color(0xFF152C4A) else Color(0xFF0E2036),
                            border = BorderStroke(
                                1.dp,
                                if (activePresetId == PresetId.MANUAL) SunAmber else SkyCyan.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SunAmber.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "5",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SunAmber,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Ручная настройка",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SeaFoamInk,
                                    )
                                    Text(
                                        text = "Полный контроль над светом, ночью, камерой, погодой и кораблями",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSeaInk,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = SunAmber,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        // 6–8 Custom Slots
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF0A1729),
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "6–8 · Мои пресеты",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SeaFoamInk,
                                    )
                                    val savedBannerSlot = customSlots.firstOrNull { it.id == recentlySavedSlotId }
                                    if (savedBannerSlot != null) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF10B981).copy(alpha = 0.25f),
                                            border = BorderStroke(1.dp, Color(0xFF34D399)),
                                        ) {
                                            Text(
                                                text = "Сохранено: ${savedBannerSlot.name} ✓",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF6EE7B7),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "Нажмите ✏️ для переименования",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedSeaInk,
                                        )
                                    }
                                }

                                if (isTabletWide) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        customSlots.forEachIndexed { idx, slot ->
                                            CustomPresetCard(
                                                number = "${6 + idx}",
                                                slot = slot,
                                                selected = activePresetId == slot.id,
                                                justSaved = recentlySavedSlotId == slot.id,
                                                isEditing = editingSlotId == slot.id,
                                                draftName = draftName,
                                                onDraftChange = { draftName = it },
                                                onBeginEdit = {
                                                    editingSlotId = slot.id
                                                    draftName = slot.name
                                                },
                                                onCommitEdit = {
                                                    onRenameCustomSlot(slot.id, draftName)
                                                    editingSlotId = null
                                                },
                                                onSelect = { onSelectPreset(slot.id) },
                                                onSave = {
                                                    onSaveCustomSlot(slot.id)
                                                    recentlySavedSlotId = slot.id
                                                },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        customSlots.forEachIndexed { idx, slot ->
                                            CustomPresetCard(
                                                number = "${6 + idx}",
                                                slot = slot,
                                                selected = activePresetId == slot.id,
                                                justSaved = recentlySavedSlotId == slot.id,
                                                isEditing = editingSlotId == slot.id,
                                                draftName = draftName,
                                                onDraftChange = { draftName = it },
                                                onBeginEdit = {
                                                    editingSlotId = slot.id
                                                    draftName = slot.name
                                                },
                                                onCommitEdit = {
                                                    onRenameCustomSlot(slot.id, draftName)
                                                    editingSlotId = null
                                                },
                                                onSelect = { onSelectPreset(slot.id) },
                                                onSave = {
                                                    onSaveCustomSlot(slot.id)
                                                    recentlySavedSlotId = slot.id
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 9 Guide
                        Surface(
                            onClick = onOpenGuide,
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF0C2422),
                            border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF10B981).copy(alpha = 0.24f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "9",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF6EE7B7),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.MenuBook,
                                            contentDescription = null,
                                            tint = Color(0xFF6EE7B7),
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Гид по приложению",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = SeaFoamInk,
                                        )
                                    }
                                    Text(
                                        text = "Примеры настройки обоев, жестов камеры и экономии батареи",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFA7F3D0),
                                    )
                                }
                                Text(
                                    text = "Открыть",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6EE7B7),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetMainCard(
    item: MainPresetItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) Color(0xFF132A4A) else Color(0xFF0C1A2E),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) SunAmber else GlassBorder,
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(item.accent.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = item.number,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = item.accent,
                        )
                    }
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = SeaFoamInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = item.accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = item.caption,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = SeaFoamInk.copy(alpha = 0.92f),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = SunAmber.copy(alpha = 0.92f),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (selected) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SunAmber,
                    ) {
                        Text(
                            text = "Активно",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0A1220),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomPresetCard(
    number: String,
    slot: CustomPresetSlot,
    selected: Boolean,
    justSaved: Boolean,
    isEditing: Boolean,
    draftName: String,
    onDraftChange: (String) -> Unit,
    onBeginEdit: () -> Unit,
    onCommitEdit: () -> Unit,
    onSelect: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            justSaved -> Color(0xFF0E2B26)
            selected -> Color(0xFF142946)
            else -> Color(0xFF0F2038)
        },
        border = BorderStroke(
            width = if (justSaved) 1.5.dp else 1.dp,
            color = when {
                justSaved -> Color(0xFF34D399)
                selected -> SunAmber
                else -> GlassBorder
            },
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = SunAmber,
                )
                if (!isEditing) {
                    IconButton(
                        onClick = onBeginEdit,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Переименовать",
                            tint = SeaFoamInk,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (isEditing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { if (it.length <= 28) onDraftChange(it) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SunAmber,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = SeaFoamInk,
                            unfocusedTextColor = SeaFoamInk,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onCommitEdit,
                        modifier = Modifier
                            .size(34.dp)
                            .background(SunAmber, RoundedCornerShape(8.dp)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Сохранить имя",
                            tint = Color(0xFF0A1220),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            } else {
                Text(
                    text = slot.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SeaFoamInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = when {
                    justSaved -> "Сцена сохранена! Нажмите «Выбрано» или сверните окно."
                    slot.saved -> "Ваша сохранённая сцена — нажмите для запуска или ✏️ для имени"
                    else -> "Пока пусто — настройте вид и нажмите «Сохранить»"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (justSaved) Color(0xFF6EE7B7) else MutedSeaInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Button(
                    onClick = onSelect,
                    enabled = slot.saved,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) SunAmber else OceanBlue,
                        contentColor = if (selected) Color(0xFF0A1220) else Color.White,
                        disabledContainerColor = ChipBackground,
                        disabledContentColor = MutedSeaInk.copy(alpha = 0.5f),
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = if (selected) "Выбрано" else "Включить",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                OutlinedButton(
                    onClick = onSave,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (justSaved) Color(0xFF34D399) else SkyCyan.copy(alpha = 0.5f),
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = if (justSaved) Icons.Rounded.Check else Icons.Rounded.Bookmark,
                        contentDescription = null,
                        tint = if (justSaved) Color(0xFF6EE7B7) else SkyCyan,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (justSaved) "Сохранено!" else "Сохранить",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (justSaved) FontWeight.Bold else FontWeight.Medium,
                        color = if (justSaved) Color(0xFF6EE7B7) else SkyCyan,
                    )
                }
            }
        }
    }
}

@Composable
fun GuideDialog(
    onDismiss: () -> Unit,
    onOpenPresets: () -> Unit,
    isCheckingUpdates: Boolean = false,
    updateStatusText: String? = null,
    updateApkUrl: String? = null,
    onCheckUpdates: () -> Unit = {},
    onDownloadUpdate: (String) -> Unit = {},
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .padding(14.dp)
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .heightIn(max = 760.dp)
                .testTag("guide_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, GlassBorder),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GlassSurfaceElevated)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = Color(0xFF6EE7B7),
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Подробный гид по приложению",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = SeaFoamInk,
                            )
                            Text(
                                text = "Пресеты, фиксация ключевого кадра, экономия батареи и планшеты",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSeaInk,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(40.dp)
                            .background(ChipBackground, CircleShape),
                    ) {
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
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Diagram 1: 50/50 Horizon & 4th quarter lighthouse
                    GuideSectionCard(
                        icon = Icons.Rounded.Explore,
                        iconTint = SkyCyan,
                        title = "1. Композиция Экрана 1: горизонт 50/50 и маяк в 4-й четверти",
                        body = "В готовых режимах «Авторежим», «Свежий бриз», «Ясный полдень» и «Симфония заката» камера выставлена на 260.5° с наклоном +5°: вода занимает ровно нижнюю половину экрана, а маяк находится справа в четвёртой четверти. Корабли из всей флотилии периодически проходят по горизонту.",
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        ) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color(0xFF173A66),
                                    0.49f to Color(0xFFE78947),
                                    0.5f to Color(0xFF0A2B4C),
                                    1f to Color(0xFF061526),
                                ),
                            )
                            val midY = size.height * 0.5f
                            drawLine(
                                color = Color.White.copy(alpha = 0.4f),
                                start = Offset(0f, midY),
                                end = Offset(size.width, midY),
                                strokeWidth = 2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                            )
                            val lhX = size.width * 0.82f
                            drawRect(
                                color = Color(0xFFF3ECE2),
                                topLeft = Offset(lhX - 6f, midY - 34f),
                                size = Size(12f, 34f),
                            )
                            drawCircle(
                                color = Color(0xFFFFD178),
                                radius = 7f,
                                center = Offset(lhX, midY - 36f),
                            )
                            drawRect(
                                color = SunAmber.copy(alpha = 0.7f),
                                topLeft = Offset(size.width * 0.75f, 8f),
                                size = Size(size.width * 0.23f, size.height - 16f),
                                style = Stroke(width = 2.5f),
                            )
                        }
                    }

                    // Diagram 2: Key Screen Lock vs Temporary Explore
                    GuideSectionCard(
                        icon = Icons.Rounded.Lock,
                        iconTint = SunAmber,
                        title = "2. Ключевой кадр и безопасный осмотр после «×»",
                        body = "После закрытия меню кнопкой «×» вы можете свободно поворачивать сцену пальцем, чтобы полюбоваться небом или волнами. При следующем запуске или двойном нажатии на экран откроется именно ваш сохранённый ключевой кадр, а не временный поворот. Изменить сам ключевой кадр можно через кнопку «Выставить кадр пальцем».",
                    )

                    // Diagram 3: Sunset Symphony
                    GuideSectionCard(
                        icon = Icons.Rounded.WbTwilight,
                        iconTint = Color(0xFFFF8F5A),
                        title = "3. «Симфония заката» — смена палитр после сумерек",
                        body = "В этом режиме солнце плавно опускается к горизонту и уходит в глубокие сумерки, после чего цикл автоматически открывает следующий закат по порядку: Золотой горизонт → Коралловый бриз → Алый закат → Пастельный персик → Сиреневые сумерки.",
                    )

                    // Diagram 4: Single-Screen GPU & Battery Optimization
                    GuideSectionCard(
                        icon = Icons.Rounded.BatteryChargingFull,
                        iconTint = Color(0xFF6EE7B7),
                        title = "4. Экономия заряда на одном экране (Секторный рендер)",
                        body = "Когда выбран режим «Неподвижные (1 экран)», программа не просчитывает лишние участки неба за пределами 360°-панорамы: карта рассеяния света запекается только для видимого сектора, уменьшается число шагов трассировки дальних волн и пропускается отрисовка объектов за кадром.",
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF081424)),
                        ) {
                            val center = Offset(size.width * 0.5f, size.height * 0.78f)
                            val radius = size.height * 0.62f
                            drawCircle(
                                color = Color.White.copy(alpha = 0.16f),
                                radius = radius,
                                center = center,
                                style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))),
                            )
                            drawArc(
                                color = Color(0xFF34D399).copy(alpha = 0.38f),
                                startAngle = -125f,
                                sweepAngle = 70f,
                                useCenter = true,
                                topLeft = Offset(center.x - radius, center.y - radius),
                                size = Size(radius * 2f, radius * 2f),
                            )
                            drawArc(
                                color = Color(0xFF6EE7B7),
                                startAngle = -125f,
                                sweepAngle = 70f,
                                useCenter = true,
                                topLeft = Offset(center.x - radius, center.y - radius),
                                size = Size(radius * 2f, radius * 2f),
                                style = Stroke(width = 3f),
                            )
                        }
                    }

                    // Diagram 5: Tablets & Night Shade
                    GuideSectionCard(
                        icon = Icons.Rounded.Tablet,
                        iconTint = SkyCyan,
                        title = "5. Планшеты, альбомный экран и оттенок ночи",
                        body = "Проекция камеры автоматически подстраивается под вытянутые смартфоны и широкие планшеты в любой ориентации, сохраняя естественный масштаб солнца, луны и парусов. На вкладке «Обои» доступен ползунок «Оттенок ночи» (от OLED-темноты до светлой видимости волн).",
                    )

                    // Section 6: Solar & Lunar trajectories & horizon anchor sliders
                    GuideSectionCard(
                        icon = Icons.Rounded.WbSunny,
                        iconTint = SunAmber,
                        title = "6. Траектория солнца и луны — точка у маяка",
                        body = "Из-за смены сезонов и фаз настоящие солнце и луна могут уходить далеко за край кадра. Чтобы закат и луна всегда оставались рядом с маяком в третьей четверти экрана (вкладка «Небо»):\n" +
                            "• «Точка заката на воде» и «Точка луны на воде» (включены по умолчанию на 66%) фиксируют положение солнца и луны по горизонтали прямо слева от маяка в 3-й четверти, сохраняя солнечную и лунную дорожку на воде.\n" +
                            "• Ползунки «Вход в воду» и «Положение луны» (0–100%) позволяют вручную сдвинуть светило в любую точку вдоль воды (0% — левый край, 50% — центр, 66% — у маяка, 83% — прямо за башней маяка).\n" +
                            "• «Естественная (по сезону / по фазе)» возвращает реальный астрономический азимут для вашей широты и даты.",
                    )

                    // Section 7: Panorama & Lock Screen
                    GuideSectionCard(
                        icon = Icons.Rounded.Lock,
                        iconTint = Color(0xFFFF8F5A),
                        title = "7. Листание экранов (панорама) и экран блокировки",
                        body = "На вкладке «Обои» в блоке «Поведение на рабочем столе» выберите «Двигаются при листании», укажите число столов и номер центрального (главного) экрана. Нажмите «Выставить кадр пальцем» и сохраните центральный вид — после этого рабочие столы будут плавно сдвигаться относительно выбранного центра (включая Honor MagicOS и Samsung One UI).\n" +
                            "При установке обоев выберите «Главный экран и экран блокировки» (или откройте системный список / Google «Обои»). На экране блокировки сервис автоматически показывает центр главного стола и не мешает свайпу разблокировки. Важно: прошивки Honor MagicOS (например, Honor 200 Pro) на уровне системы ограничивают сторонние живые обои только рабочими столами, оставляя на блокировке встроенный «Журнал / Темы» — на Pixel, Xiaomi, Samsung, Motorola и Nothing блокировка работает штатно.",
                    )

                    // Section 8: Complete Settings Reference (item by item)
                    GuideSectionCard(
                        icon = Icons.Rounded.Tune,
                        iconTint = SkyCyan,
                        title = "8. Справочник по каждому пункту настроек",
                        body = "• Быстрые кнопки на экране (HUD): «Пресеты», «Живые обои», «Гироскоп» и «Настройки» (двойной тап по настройкам — счётчик к/с).\n" +
                            "• Пресеты 1–4: «Авторежим» (GPS-погода + реальное время, 1 экран), «Свежий бриз» (реальное время, ясная погода), «Ясный полдень» (12:00), «Симфония заката» (непрерывный закат со сменой палитр). Виджет погоды на обоях по умолчанию отключён.\n" +
                            "• Пресеты 5–8: «Ручная настройка» (открывает панель вкладок), «Мои пресеты 6–8» (сохранение своей сцены кнопкой «Сохранить» и переименование через ✏️).\n" +
                            "• Вкладка «Небо»: готовые сцены («Закат и маяк», «Закат + луна», «Август и маяк», «Облачная ночь», «Ночь и маяк», «Радуга»), время суток («Рассвет»–«Ночь», ползунок «Время», «Время по часам», «Сутки за минуту»), палитры заката («По погоде» / «Случайный ↻» и 5 вариантов), «Траектория солнца» и «Траектория луны» («Луна в кадре», «Показать луну на небе»).\n" +
                            "• Вкладка «Погода»: «Авто: погода и время» (GPS), поиск города по названию, быстрая погода (Ясно–Туман), ползунки (Ветер, Облака, Дождь, Туман), Чайки и Капли на экране.\n" +
                            "• Вкладка «Корабли»: выбор судна (Большой трёхмачтовый Вингилот с 7 парами вёсел или Малый однопарусный), переключатель «Показывать корабли», мгновенный запуск «Вызвать сейчас», быстрый режим, ротация всего флота и качество 3D-детализации.\n" +
                            "• Вкладка «Маяки»: вкл/выкл маяка, выбор из 9 архитектур («Маяк с домиком», «Полосатый», «Каменный», «Портленд-Хед», «Эддистоун», «Пети-Мину», «Фанади-Хед», «Цитадель Драконьего Огня», «Часовня Святого Климента») и скорость вращения луча («Неподвижно», «Медленно», «Быстро»).\n" +
                            "• Вкладка «Обои»: установка живых обоев, камера («Выставить кадр пальцем», «Взгляд», режим гироскопа «Выкл / По горизонту / Полный 3D», «Качка на волнах» с регулятором интенсивности 0–100%), панорама рабочих столов, «Погода на обоях» и «Высота инфо», профиль «Красота / Реальные цвета», «Оттенок ночи», качество графики (Авто / Эконом 30 к/с / Максимум) и счётчик к/с.",
                    )

                    GuideSectionCard(
                        icon = Icons.Rounded.PhoneAndroid,
                        iconTint = Color(0xFF34D399),
                        title = "9. Обновления приложения (до публикации в Google Play)",
                        body = "В приложение встроен лёгкий проверщик новых версий через JSON-манифест. Нажав кнопку ниже, приложение проверит доступность нового APK и предложит скачать его прямо в браузере (с установкой поверх текущей версии и сохранением всех настроек).",
                        visual = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!updateStatusText.isNullOrBlank()) {
                                    Text(
                                        text = updateStatusText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SkyCyan,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = onCheckUpdates,
                                        enabled = !isCheckingUpdates,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.5f)),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_check_updates),
                                            color = SkyCyan,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    if (!updateApkUrl.isNullOrBlank()) {
                                        Button(
                                            onClick = { onDownloadUpdate(updateApkUrl) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF10B981),
                                                contentColor = Color.White,
                                            ),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                text = "Скачать APK",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenPresets()
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = "К выбору пресетов", color = SkyCyan, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OceanBlue, contentColor = Color.White),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = "Понятно, к морю", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideSectionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    body: String,
    visual: (@Composable () -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0C1A2E),
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = SeaFoamInk,
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSeaInk,
            )
            if (visual != null) {
                visual()
            }
        }
    }
}

data class WallpaperPlacementStatus(
    val homeActive: Boolean,
    val lockActive: Boolean,
    val supportsSeparateCheck: Boolean,
)

fun readWallpaperPlacementStatus(context: Context): WallpaperPlacementStatus {
    return try {
        val wm = WallpaperManager.getInstance(context)
        val pkg = context.packageName
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val sysInfo = wm.getWallpaperInfo(WallpaperManager.FLAG_SYSTEM)
            val lockInfo = wm.getWallpaperInfo(WallpaperManager.FLAG_LOCK)
            WallpaperPlacementStatus(
                homeActive = sysInfo?.packageName == pkg,
                lockActive = lockInfo?.packageName == pkg,
                supportsSeparateCheck = true,
            )
        } else {
            val active = wm.wallpaperInfo?.packageName == pkg
            WallpaperPlacementStatus(
                homeActive = active,
                lockActive = active,
                supportsSeparateCheck = false,
            )
        }
    } catch (_: Exception) {
        WallpaperPlacementStatus(homeActive = false, lockActive = false, supportsSeparateCheck = false)
    }
}

@Composable
fun WallpaperSetupDialog(
    status: WallpaperPlacementStatus,
    onDismiss: () -> Unit,
    onOpenDirectPicker: () -> Unit,
    onOpenLiveChooser: () -> Unit,
    onOpenSystemWallpaperChooser: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .padding(14.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .heightIn(max = 700.dp)
                .testTag("wallpaper_setup_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, GlassBorder),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GlassSurfaceElevated)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wallpaper,
                            contentDescription = null,
                            tint = SkyCyan,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Живые обои на экранах",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = SeaFoamInk,
                            )
                            Text(
                                text = "Основной рабочий стол и экран блокировки",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSeaInk,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(40.dp)
                            .background(ChipBackground, CircleShape),
                    ) {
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
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Status badges for Home and Lock screen
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        WallpaperStatusBadge(
                            icon = Icons.Rounded.PhoneAndroid,
                            title = "Рабочие столы",
                            value = if (status.homeActive) "Активны" else "Не выбраны",
                            active = status.homeActive,
                            modifier = Modifier.weight(1f),
                        )
                        WallpaperStatusBadge(
                            icon = Icons.Rounded.Lock,
                            title = "Экран блокировки",
                            value = when {
                                status.supportsSeparateCheck && status.lockActive -> "Активны"
                                status.supportsSeparateCheck -> "Другие обои"
                                status.homeActive -> "Если выбраны оба"
                                else -> "Не выбраны"
                            },
                            active = status.supportsSeparateCheck && status.lockActive,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0C1A2E),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Как включить и на заблокированном экране",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = SunAmber,
                            )
                            Text(
                                text = "1. Нажмите кнопку ниже и выберите «Главный экран и экран блокировки» — на блокировке всегда будет основной рабочий стол.\n" +
                                    "2. Honor (MagicOS, включая Honor 200 Pro): прошивка Honor на уровне системы разрешает сторонним живым обоям работать только на рабочих столах (экран блокировки зарезервирован за «Темы» / «Разблокировка Журнал»).\n" +
                                    "3. Samsung (One UI) / Xiaomi / Pixel: если в прямом окне нет пункта блокировки, нажмите «Список живых обоев» или «Выбор обоев устройства» (через Google «Обои») и отключите «Динамический экран блокировки».",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSeaInk,
                            )
                        }
                    }

                    Button(
                        onClick = onOpenDirectPicker,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OceanBlue,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallpaper_picker_direct_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wallpaper,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Установить на рабочий стол и блокировку",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenLiveChooser,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallpaper_picker_list_button"),
                    ) {
                        Text(
                            text = "Открыть системный список живых обоев",
                            style = MaterialTheme.typography.labelLarge,
                            color = SkyCyan,
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenSystemWallpaperChooser,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallpaper_picker_system_button"),
                    ) {
                        Text(
                            text = "Выбор обоев устройства (Samsung / Google Обои)",
                            style = MaterialTheme.typography.labelLarge,
                            color = SeaFoamInk,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperStatusBadge(
    icon: ImageVector,
    title: String,
    value: String,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) Color(0xFF0E2B26) else Color(0xFF0C1A2E),
        border = BorderStroke(
            1.dp,
            if (active) Color(0xFF34D399).copy(alpha = 0.6f) else GlassBorder,
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) Color(0xFF6EE7B7) else SunAmber,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSeaInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (active) Color(0xFF6EE7B7) else SeaFoamInk,
            )
        }
    }
}

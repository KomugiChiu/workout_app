package com.komugi.workout.ui.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.komugi.workout.data.SessionSummary
import com.komugi.workout.ui.components.LedgerCard
import com.komugi.workout.ui.components.LedgerControlShape
import com.komugi.workout.ui.components.LedgerStampShape
import com.komugi.workout.ui.theme.LocalAccentColor
import com.komugi.workout.ui.theme.LedgerDisplayFont
import com.komugi.workout.ui.theme.LedgerInk
import com.komugi.workout.ui.theme.onAccentColor
import com.komugi.workout.util.Holidays
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/** 課程帳本（class_calendar）的課程色盤，訓練紀錄沿用同一組色碼。 */
private val CAL_COLORS = listOf(
    Color(0xFFE86A2C), // burnt orange
    Color(0xFF0E9594), // teal
    Color(0xFF3E7CB1), // steel blue
    Color(0xFFC9971C), // ochre brass
    Color(0xFF9C5AA8), // plum
    Color(0xFF5F8F3E), // olive
    Color(0xFFC24D5A), // brick
    Color(0xFF6D7F8F)  // slate
)

private val WEEKDAYS = listOf("一", "二", "三", "四", "五", "六", "日")
private val MONTH_EN = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")

/** 穩定挑選色碼，讓同一份菜單在月曆上永遠是同一色。 */
internal fun calendarColorIndex(key: String): Int {
    val n = CAL_COLORS.size
    return ((key.hashCode() % n) + n) % n
}

internal fun calendarColor(index: Int): Color = CAL_COLORS[((index % CAL_COLORS.size) + CAL_COLORS.size) % CAL_COLORS.size]

internal fun calendarOnColor(color: Color): Color = if (color.luminance() > 0.42f) LedgerInk else Color.White

internal fun calendarSessionKey(name: String?): String = name?.trim().takeUnless { it.isNullOrBlank() } ?: "自由訓練"

private fun isWeekend(date: LocalDate): Boolean = date.dayOfWeek.value >= 6

private fun monthZh(month: Int): String = "${month}月"

private data class DayStamp(val label: String, val colorIndex: Int, val hasNote: Boolean)

private fun shortName(name: String, max: Int): String {
    val clean = name.trim().replace(Regex("\\s+"), " ")
    return if (clean.length <= max) clean else clean.take(max)
}

/**
 * 課程帳本風月曆：月份標題（Barlow Condensed）、今天按鈕、週末／國定假日紅字、
 * 逐日格線、紀錄色章與圖例；保留左右滑動換月與點擊選日。
 */
@Composable
fun MonthCalendar(
    selectedEpochDay: Long,
    summaries: List<SessionSummary>,
    holidays: Holidays,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val card = MaterialTheme.colorScheme.surface
    val ink = if (dark) Color(0xFFEEF1F0) else Color(0xFF161A1E)
    val textDim = if (dark) Color(0xFF95A3AB) else Color(0xFF5C666D)
    val line = if (dark) Color(0xFF3D4A54) else LedgerInk
    val lineSoft = if (dark) Color(0xFF2C363E) else Color(0xFFD3DAD9)
    val gridLine = if (dark) Color(0xFF2B353D) else Color(0xFFD6DDDC)
    val danger = MaterialTheme.colorScheme.error
    val accent = LocalAccentColor.current
    val onAccent = onAccentColor(accent)

    val selectedDate = LocalDate.ofEpochDay(selectedEpochDay)
    val today = remember { LocalDate.now() }
    var monthKey by rememberSaveable { mutableStateOf(YearMonth.from(selectedDate).toString()) }
    val month = remember(monthKey) { YearMonth.parse(monthKey) }

    LaunchedEffect(selectedEpochDay) {
        val target = YearMonth.from(LocalDate.ofEpochDay(selectedEpochDay))
        if (target.toString() != monthKey) monthKey = target.toString()
    }

    val stampsByDay = remember(summaries) {
        summaries.groupBy { it.session.dateEpochDay }.mapValues { (_, list) ->
            list.map { summary ->
                val key = summary.session.menuName?.takeIf { it.isNotBlank() } ?: "自由訓練"
                DayStamp(
                    label = shortName(key, 4),
                    colorIndex = calendarColorIndex(key),
                    hasNote = summary.session.note?.isNotBlank() == true
                )
            }
        }
    }

    val swipeThreshold = with(LocalDensity.current) { 48.dp.toPx() }

    LedgerCard(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(monthKey) {
                var dragAmount = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dragAmount = 0f },
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        dragAmount += amount
                    },
                    onDragEnd = {
                        if (dragAmount > swipeThreshold) {
                            monthKey = month.minusMonths(1).toString()
                        } else if (dragAmount < -swipeThreshold) {
                            monthKey = month.plusMonths(1).toString()
                        }
                        dragAmount = 0f
                    },
                    onDragCancel = { dragAmount = 0f }
                )
            }
    ) {
        // ── 月份標題列 ─────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = String.format(Locale.US, "%d.%02d", month.year, month.monthValue),
                    style = TextStyle(
                        fontFamily = LedgerDisplayFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp,
                        lineHeight = 30.sp
                    ),
                    color = ink,
                    maxLines = 1
                )
                Text(
                    text = "${MONTH_EN[(month.monthValue - 1).coerceIn(0, 11)]} · ${monthZh(month.monthValue)}",
                    style = TextStyle(
                        fontFamily = LedgerDisplayFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        letterSpacing = 1.6.sp
                    ),
                    color = textDim,
                    maxLines = 1
                )
            }
            val viewingTodayMonth = month == YearMonth.from(today)
            CalendarIconButton(
                icon = Icons.Default.KeyboardArrowLeft,
                contentDescription = "上個月",
                onClick = { monthKey = month.minusMonths(1).toString() },
                borderColor = lineSoft,
                container = card,
                tint = ink
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(LedgerControlShape)
                    .background(if (viewingTodayMonth) card else accent)
                    .border(
                        1.5.dp,
                        if (viewingTodayMonth) line else Color(0xFF161A1E).copy(alpha = 0.9f),
                        LedgerControlShape
                    )
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        monthKey = YearMonth.from(today).toString()
                        onSelect(today.toEpochDay())
                    }
                    .padding(horizontal = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "今天",
                    style = TextStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    ),
                    color = if (viewingTodayMonth) ink else onAccent
                )
            }
            Spacer(Modifier.width(6.dp))
            CalendarIconButton(
                icon = Icons.Default.KeyboardArrowRight,
                contentDescription = "下個月",
                onClick = { monthKey = month.plusMonths(1).toString() },
                borderColor = lineSoft,
                container = card,
                tint = ink
            )
        }

        // ── 星期列（一～日） ───────────────────────────────────────────────
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            WEEKDAYS.forEachIndexed { i, label ->
                Box(
                    Modifier.weight(1f).height(26.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = TextStyle(
                            fontFamily = LedgerDisplayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.sp
                        ),
                        color = if (i >= 5) danger else textDim
                    )
                }
            }
        }

        // ── 日期格線 ───────────────────────────────────────────────────────
        val first = month.atDay(1)
        val leading = first.dayOfWeek.value - 1
        val cellCount = ((leading + month.lengthOfMonth() + 6) / 7) * 7
        val start = first.minusDays(leading.toLong())
        val weeks = cellCount / 7
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            for (w in 0 until weeks) {
                Row(Modifier.fillMaxWidth().height(56.dp)) {
                    for (d in 0 until 7) {
                        val date = start.plusDays((w * 7 + d).toLong())
                        val inMonth = date.monthValue == month.monthValue && date.year == month.year
                        val holidayNames = if (inMonth) holidays.names(date) else emptyList()
                        val stamps = if (inMonth) stampsByDay[date.toEpochDay()].orEmpty() else emptyList()
                        CalendarDayCell(
                            date = date,
                            inMonth = inMonth,
                            isToday = date == today,
                            isSelected = date == selectedDate,
                            holidayNames = holidayNames,
                            stamps = stamps,
                            dark = dark,
                            ink = ink,
                            textDim = textDim,
                            danger = danger,
                            accent = accent,
                            onAccent = onAccent,
                            gridLine = gridLine,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onClick = {
                                if (!inMonth) monthKey = YearMonth.from(date).toString()
                                onSelect(date.toEpochDay())
                            }
                        )
                    }
                }
            }
        }

        // ── 圖例 ───────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            CalendarLegendItem(accent, "今天", textDim)
            CalendarLegendItem(ink, "訓練紀錄", textDim)
            Spacer(Modifier.weight(1f))
            Text(
                text = "紅字＝週末／國定假日",
                style = TextStyle(fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 0.3.sp),
                color = danger,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CalendarIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    borderColor: Color,
    container: Color,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(LedgerControlShape)
            .background(container)
            .border(1.5.dp, borderColor, LedgerControlShape)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun CalendarLegendItem(color: Color, label: String, textDim: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 12.dp, height = 9.dp)
                .clip(LedgerStampShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = TextStyle(fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 0.3.sp),
            color = textDim,
            maxLines = 1
        )
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    holidayNames: List<String>,
    stamps: List<DayStamp>,
    dark: Boolean,
    ink: Color,
    textDim: Color,
    danger: Color,
    accent: Color,
    onAccent: Color,
    gridLine: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val red = isWeekend(date) || holidayNames.isNotEmpty()
    val numberColor = when {
        !inMonth -> ink.copy(alpha = 0.28f)
        red -> danger
        else -> ink
    }
    val selectedBg = if (dark) accent.copy(alpha = 0.13f) else ink.copy(alpha = 0.06f)
    val selectedLine = if (dark) accent else ink

    Box(
        modifier = modifier
            .background(if (isSelected) selectedBg else Color.Transparent)
            .border(0.75.dp, gridLine)
            .then(if (isSelected) Modifier.border(2.dp, selectedLine) else Modifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 2.5.dp, vertical = 1.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 22.dp, height = 18.dp)
                        .clip(LedgerStampShape)
                        .background(if (isToday) accent else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = TextStyle(
                            fontFamily = LedgerDisplayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            lineHeight = 18.sp
                        ),
                        color = if (isToday) onAccent else numberColor,
                        maxLines = 1
                    )
                }
                if (inMonth && stamps.any { it.hasNote }) {
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(if (dark) accent else ink)
                    )
                }
            }
            if (inMonth) {
                holidayNames.take(2).forEach { name ->
                    Text(
                        text = name,
                        style = TextStyle(
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            lineHeight = 10.5.sp,
                            letterSpacing = 0.sp
                        ),
                        color = danger,
                        maxLines = if (holidayNames.size == 1) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 0.5.dp)
                    )
                }
                if (stamps.isNotEmpty()) {
                    // Keep two lines for holidays and one line for the stamp or its count.
                    val slots = if (holidayNames.isEmpty()) 3 else 1
                    Spacer(Modifier.height(1.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        val overflow = stamps.size > slots
                        val shown = if (overflow) slots - 1 else stamps.size
                        stamps.take(shown).forEach { stamp ->
                            CalendarStampChip(stamp, dark)
                        }
                        if (overflow) {
                            Text(
                                text = "+${stamps.size - shown}",
                                style = TextStyle(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 8.sp,
                                    lineHeight = 10.sp,
                                    letterSpacing = 0.2.sp
                                ),
                                color = textDim,
                                maxLines = 1,
                                modifier = Modifier.padding(start = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarStampChip(stamp: DayStamp, dark: Boolean) {
    val base = calendarColor(stamp.colorIndex)
    val bg = if (dark) lerp(base, Color.White, 0.14f) else base
    val fg = calendarOnColor(base)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(11.dp)
            .clip(LedgerStampShape)
            .background(bg),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = stamp.label,
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                letterSpacing = 0.1.sp
            ),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.padding(horizontal = 2.5.dp)
        )
    }
}

package com.example.dayline

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val calendarLocale = Locale.forLanguageTag("ru")
private val calendarDayFormat = DateTimeFormatter.ofPattern("d MMMM yyyy", calendarLocale)
private val calendarHeadingFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM", calendarLocale)

internal fun monthDays(month: YearMonth): List<LocalDate> {
    val first = month.atDay(1)
    val start = first.minusDays((first.dayOfWeek.value - 1).toLong())
    return List(42) { start.plusDays(it.toLong()) }
}

@Composable
internal fun MonthCalendarScreen(
    month: YearMonth,
    selectedDate: LocalDate,
    entries: List<TaskEntity>,
    onMonthChange: (YearMonth) -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onOpen: (TaskEntity) -> Unit,
    onAdd: () -> Unit,
    onCalendarClick: () -> Unit,
    onSettingsClick: () -> Unit = {}
) {
    val today = LocalDate.now()
    val changeMonth by rememberUpdatedState(onMonthChange)
    val swipeThreshold = with(LocalDensity.current) { 48.dp.toPx() }
    val dayEntries = remember(entries, selectedDate) {
        entries.filter { it.occursOn(selectedDate) }.sortedWith(entryOrder)
    }
    Column(Modifier.fillMaxSize().background(Color.White).safeDrawingPadding().padding(horizontal = 24.dp)) {
        LazyColumn(Modifier.weight(1f)) {
            item(key = "calendar") {
                Column {
                    Spacer(Modifier.height(24.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Text(month.month.getDisplayName(TextStyle.FULL_STANDALONE, calendarLocale).replaceFirstChar { it.uppercase() },
                                fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Ink)
                            Spacer(Modifier.width(9.dp))
                            Box(Modifier.size(18.dp).background(Coral, CircleShape))
                        }
                        TextButton(onClick = { onMonthChange(month.minusMonths(1)) }, modifier = Modifier.size(42.dp).semantics { contentDescription = "Предыдущий месяц" }, contentPadding = PaddingValues(0.dp)) {
                            Text("‹", color = Ink, fontSize = 30.sp)
                        }
                        TextButton(onClick = { onMonthChange(month.plusMonths(1)) }, modifier = Modifier.size(42.dp).semantics { contentDescription = "Следующий месяц" }, contentPadding = PaddingValues(0.dp)) {
                            Text("›", color = Ink, fontSize = 30.sp)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(month.year.toString(), Modifier.weight(1f), color = DarkGray, fontSize = 18.sp)
                        TextButton(onClick = { onDateSelected(today) }, modifier = Modifier.background(CardGray, RoundedCornerShape(50)), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp)) {
                            Text("Сегодня", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth()) {
                        listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС").forEach { label ->
                            Box(Modifier.weight(1f).height(32.dp), contentAlignment = Alignment.Center) {
                                Text(label, fontSize = 11.sp, color = DarkGray, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Column(Modifier.pointerInput(month, swipeThreshold) {
                        var distance = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { distance = 0f },
                            onDragCancel = { distance = 0f },
                            onDragEnd = {
                                when {
                                    distance <= -swipeThreshold -> changeMonth(month.plusMonths(1))
                                    distance >= swipeThreshold -> changeMonth(month.minusMonths(1))
                                }
                                distance = 0f
                            },
                            onHorizontalDrag = { change, amount ->
                                change.consume()
                                distance += amount
                            }
                        )
                    }) {
                        AnimatedContent(
                            targetState = month,
                            transitionSpec = {
                                val direction = if (targetState > initialState) AnimatedContentTransitionScope.SlideDirection.Left
                                    else AnimatedContentTransitionScope.SlideDirection.Right
                                slideIntoContainer(direction, tween(250)) togetherWith slideOutOfContainer(direction, tween(250))
                            }, label = "month"
                        ) { shownMonth ->
                            val shownDays = remember(shownMonth) { monthDays(shownMonth) }
                            val shownCounts = remember(shownDays, entries) {
                                val dated = entries.map { it to LocalDate.parse(it.date) }
                                shownDays.associateWith { day -> dated.count { (entry, start) -> entry.occursOn(day, start) } }
                            }
                            Column {
                                shownDays.chunked(7).forEach { week ->
                                    Row(Modifier.fillMaxWidth()) {
                                        week.forEach { day ->
                                            val chosen = day == selectedDate
                                            val inMonth = YearMonth.from(day) == shownMonth
                                            val count = shownCounts.getValue(day)
                                            Box(Modifier.weight(1f).height(48.dp).padding(2.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(if (chosen) Ink else Color.Transparent)
                                                .border(if (day == today && !chosen) 1.dp else 0.dp,
                                                    if (day == today && !chosen) LightGray else Color.Transparent, RoundedCornerShape(16.dp))
                                                .clickable { onDateSelected(day) }
                                                .semantics {
                                                    selected = chosen
                                                    contentDescription = "${day.format(calendarDayFormat)}, записей: $count"
                                                }, contentAlignment = Alignment.Center) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(day.dayOfMonth.toString(), fontSize = 18.sp,
                                                        color = when { chosen -> Color.White; inMonth -> Ink; else -> LightGray },
                                                        fontWeight = if (inMonth || chosen) FontWeight.Bold else FontWeight.Normal)
                                                    Row(Modifier.height(8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        repeat(count.coerceAtMost(3)) {
                                                            Box(Modifier.size(3.dp).background(if (chosen) Color.White else if (inMonth) Coral else LightGray, CircleShape))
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
                    Spacer(Modifier.height(36.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(selectedDate.format(calendarHeadingFormat).replaceFirstChar { it.uppercase() },
                            Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text("${dayEntries.size} ${entryWord(dayEntries.size)}", Modifier.padding(start = 8.dp), color = DarkGray, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
            if (dayEntries.isEmpty()) {
                item { Text("На этот день пока нет дел", color = DarkGray, fontSize = 16.sp) }
            }
            items(dayEntries, key = { it.id }) { item ->
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (item.allDay || item.kind == "special") "Весь\nдень" else item.time.ifBlank { "—" },
                        Modifier.width(62.dp), color = DarkGray, fontSize = 14.sp)
                    Row(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(CardGray)
                        .clickable { onOpen(item) }.heightIn(min = 58.dp).padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        PlannerIcon(when (item.kind) {
                            "event" -> R.drawable.ic_calendar
                            "special" -> R.drawable.ic_alerts
                            else -> if (item.isCompleted) R.drawable.ic_completed else R.drawable.ic_checkbox
                        })
                        Spacer(Modifier.width(14.dp))
                        Text(item.title, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                            color = if (item.isCompleted) DarkGray else Ink,
                            textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None)
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
        BottomPanel(onAddClick = onAdd, onCalendarClick = onCalendarClick, monthView = true, onSettingsClick = onSettingsClick)
    }
}

private fun entryWord(count: Int): String = when {
    count % 100 in 11..14 -> "записей"
    count % 10 == 1 -> "запись"
    count % 10 in 2..4 -> "записи"
    else -> "записей"
}

@Preview(showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun MonthCalendarPreview() {
    androidx.compose.material3.MaterialTheme {
        MonthCalendarScreen(YearMonth.of(2026, 11), LocalDate.of(2026, 11, 19), listOf(
            TaskEntity(title = "Дизайн-крит", date = "2026-11-19", time = "10:00", note = "", reminderMinutes = 0, kind = "event"),
            TaskEntity(title = "Стрижка", date = "2026-11-19", time = "13:00", note = "", reminderMinutes = 0, kind = "event")
        ), {}, {}, {}, {}, {})
    }
}

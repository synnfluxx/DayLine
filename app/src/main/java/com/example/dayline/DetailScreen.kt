package com.example.dayline

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.time.Duration
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun DetailScreen(
    item: TaskEntity,
    day: LocalDate,
    subtasks: List<SubtaskEntity>,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onComplete: (Boolean) -> Unit,
    onAddSubtask: (String) -> Unit,
    onCheckSubtask: (SubtaskEntity, Boolean) -> Unit,
    onDeleteSubtask: (SubtaskEntity) -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var subtaskName by rememberSaveable { mutableStateOf("") }
    val locale = Locale.forLanguageTag("ru")
    val isSpecial = item.kind == "special"
    val isEvent = item.kind == "event"
    val date = if (item.occursOn(day)) day else LocalDate.parse(item.date)
    fun format(pattern: String) = date.format(DateTimeFormatter.ofPattern(pattern, locale))
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize().background(Color.White).safeDrawingPadding().padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
                Text("‹", color = Ink, fontSize = 32.sp)
                Spacer(Modifier.width(12.dp))
                Text(if (date == LocalDate.now()) "Сегодня" else format("d MMMM"), color = Ink, fontSize = 18.sp)
            }
            Spacer(Modifier.weight(1f))
            Box {
                TextButton(onClick = { menu = true }, modifier = Modifier.semantics { contentDescription = "Меню записи" }) {
                    Text("•••", color = Ink, fontSize = 18.sp)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (isSpecial) {
                        //DropdownMenuItem(text = { Text("Редактировать") }, onClick = { menu = false; onEdit() })
                        DropdownMenuItem(text = { Text("Удалить", color = Coral) }, onClick = { menu = false; confirmDelete = true })
                    } else {
                        DropdownMenuItem(
                            text = { Text("Редактировать") },
                            onClick = { menu = false; onEdit() })
                        DropdownMenuItem(
                            text = { Text("Удалить", color = Coral) },
                            onClick = { menu = false; confirmDelete = true })
                    }
                    }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isSpecial) { PlannerIcon(R.drawable.ic_alerts); Spacer(Modifier.width(12.dp)) }
                Text(when (item.kind) { "event" -> "СОБЫТИЕ"; "special" -> "ВАЖНАЯ ДАТА"; else -> "ЗАДАЧА" },
                    fontSize = 10.sp, color = DarkGray, fontWeight = FontWeight.Bold)
                if (!isSpecial) {
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(6.dp).background(Coral, RoundedCornerShape(50)))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(item.title, fontSize = 38.sp, lineHeight = 44.sp, color = Ink, fontWeight = FontWeight.Bold)
            if (isEvent) {
                if (item.place.isNotBlank()) Text(item.place, Modifier.padding(top = 8.dp), color = DarkGray, fontSize = 16.sp)
                Spacer(Modifier.height(26.dp))
                DetailValue("Дата", format("EEEE, d MMMM"), format("yyyy"), R.drawable.ic_calendar)
                val duration = if (!item.allDay && item.time.isNotEmpty() && item.timeEnd.isNotEmpty()) {
                    val minutes = Duration.between(LocalTime.parse(item.time), LocalTime.parse(item.timeEnd)).toMinutes()
                    if (minutes > 0) "$minutes мин." else ""
                } else ""
                DetailValue("Время", if (item.allDay) "Весь день" else "${item.time} – ${item.timeEnd}", duration, R.drawable.ic_clock)
                if (item.repeatOption != 0) DetailValue("Повторение", if (item.repeatOption == 1) "Каждую неделю" else "Каждый день")
            } else if (isSpecial) {
                Row(Modifier.fillMaxWidth().padding(top = 34.dp, bottom = 30.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(format("d"), color = Coral, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(20.dp))
                    Column(Modifier.weight(1f)) {
                        Text(format("LLLL yyyy").replaceFirstChar { it.uppercase() }, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        Text(format("EEEE").replaceFirstChar { it.uppercase() }, color = DarkGray, fontSize = 16.sp)
                    }
                    Text("Весь день", color = DarkGray, fontSize = 13.sp)
                }
                DottedDivider()
                Spacer(Modifier.height(20.dp))
                DetailValue("Повторение", if (item.repeatYearly) "Каждый год" else "Не повторяется", format("d MMMM"))
                DetailValue("Напоминание", when(item.reminderOption) { 1 -> "За день"; 2 -> "За неделю"; else -> "В этот день" }, "09:00")
            } else {
                if (item.time.isNotEmpty()) DetailValue("Время", item.time)
            }
            if (!isSpecial && item.reminderMinutes > 0) DetailValue("Напоминание", "За ${item.reminderMinutes} мин.")
            Spacer(Modifier.height(34.dp))
            Text("Заметки", fontWeight = FontWeight.Bold, fontSize = 19.sp)
            Spacer(Modifier.height(12.dp))
            Text(item.note.ifBlank { "Нет заметок" }, color = DarkGray, fontSize = 16.sp, lineHeight = 24.sp)
            if (!isSpecial) {
                Spacer(Modifier.height(52.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isEvent) "Чек-лист" else "Подзадачи", Modifier.weight(1f), fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("${subtasks.count { it.isCompleted }} из ${subtasks.size}", color = DarkGray, fontSize = 14.sp)
                }
                Spacer(Modifier.height(10.dp))
                subtasks.forEach { subtask ->
                    Row(Modifier.fillMaxWidth().toggleable(subtask.isCompleted, role = Role.Checkbox, onValueChange = { onCheckSubtask(subtask, it) }).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        CompletionIcon(subtask.isCompleted)
                        Spacer(Modifier.width(12.dp))
                        Text(subtask.title, Modifier.weight(1f), fontSize = 16.sp,
                            color = if (subtask.isCompleted) DarkGray else Ink,
                            textDecoration = if (subtask.isCompleted) TextDecoration.LineThrough else TextDecoration.None)
                        TextButton(onClick = { onDeleteSubtask(subtask) }, modifier = Modifier.size(48.dp).semantics { contentDescription = "Удалить подзадачу ${subtask.title}" }, contentPadding = PaddingValues(0.dp)) {
                            Text("×", color = Gray, fontSize = 20.sp)
                        }
                    }
                    DottedDivider()
                }
                TextButton(onClick = { adding = true }, contentPadding = PaddingValues(vertical = 12.dp)) {
                    Text("＋   Добавить подзадачу", color = Color(0xFFB65348), fontSize = 16.sp)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { if (isSpecial) onEdit() else onComplete(!item.isCompleted) },
                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = CardGray, contentColor = Ink)) {
                if (!isSpecial) { CompletionIcon(item.isCompleted); Spacer(Modifier.width(12.dp)) }
                Text(if (isSpecial) "Изменить дату" else if (item.isCompleted) "Вернуть в дела" else "Отметить выполненным", fontSize = 15.sp)
            }
            if (isEvent) {
                FilledTonalButton(onClick = onEdit, modifier = Modifier.size(52.dp).semantics { contentDescription = "Редактировать" },
                    contentPadding = PaddingValues(0.dp), colors = ButtonDefaults.filledTonalButtonColors(containerColor = CardGray)) {
                    Text("✎", color = Ink, fontSize = 25.sp)
                }
            }
        }
    }
    if (adding) AlertDialog(onDismissRequest = { adding = false }, title = { Text("Новая подзадача") },
        text = { OutlinedTextField(subtaskName, { subtaskName = it }, label = { Text("Название") }, singleLine = true) },
        confirmButton = { TextButton(enabled = subtaskName.isNotBlank(), onClick = { onAddSubtask(subtaskName.trim()); subtaskName = ""; adding = false }) { Text("Добавить") } },
        dismissButton = { TextButton(onClick = { adding = false }) { Text("Отмена") } })
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("Удалить запись?") },
        text = { Text("Запись и её подзадачи будут удалены.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Удалить", color = Coral) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Отмена") } })
}

@Composable
private fun DetailValue(label: String, value: String, trailing: String = "", icon: Int? = null) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                PlannerIcon(icon)
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(label, Modifier.padding(top = 16.dp), fontSize = 13.sp, color = DarkGray)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(value, Modifier.weight(1f), fontSize = 18.sp, color = Ink)
                    if (trailing.isNotBlank()) Text(trailing, Modifier.padding(start = 12.dp), fontSize = 13.sp, color = DarkGray)
                }
            }
        }
        DottedDivider()
    }
}

@Composable
internal fun CompletionIcon(completed: Boolean) {
    PlannerIcon(if (completed) R.drawable.ic_completed else R.drawable.ic_checkbox)
}

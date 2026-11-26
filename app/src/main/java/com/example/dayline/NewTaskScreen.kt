package com.example.dayline

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.dayline.ui.theme.DayLineTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun NewTaskScreen(
    initialDate: LocalDate,
    onCancel: () -> Unit,
    onCreate: (TaskEntity) -> Unit,
    initial: TaskEntity? = null,
    saving: Boolean = false
) {
    val item = initial ?: TaskEntity(date = initialDate.toString())
    var name by rememberSaveable { mutableStateOf(item.title) }
    var dateText by rememberSaveable { mutableStateOf(item.date) }
    var time by rememberSaveable { mutableStateOf(item.time) }
    var note by rememberSaveable { mutableStateOf(item.note) }
    var reminder by rememberSaveable { mutableIntStateOf(item.reminderMinutes) }
    val context = LocalContext.current
    val noTime = stringResource(R.string.no_time)
    val date = LocalDate.parse(dateText)
    val dateLabel = if (date == LocalDate.now()) stringResource(R.string.today)
        else date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("ru")))

    FormScreen(
        title = if (initial == null) stringResource(R.string.new_task) else "Изменить задачу",
        saveLabel = if (initial == null) stringResource(R.string.create_task) else "Сохранить",
        canSave = name.isNotBlank(), saving = saving, onCancel = onCancel,
        onSave = { onCreate(item.copy(title = name.trim(), date = dateText, time = time,
            note = note.trim(), reminderMinutes = reminder)) }
    ) {
        FieldLabel(stringResource(R.string.task_name))
        Spacer(Modifier.height(8.dp))
        FormInput(name, { name = it }, stringResource(R.string.task_name_hint), bold = true)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ChoiceCard(stringResource(R.string.task_date), dateLabel, Modifier.weight(1f)) {
                context.pickDate(date) { dateText = it.toString() }
            }
            ChoiceCard(stringResource(R.string.task_time), time.ifEmpty { noTime }, Modifier.weight(1f),
                optional = true, muted = time.isEmpty()) {
                context.pickTime(if (time.isEmpty()) LocalTime.now() else LocalTime.parse(time),
                    clearLabel = noTime, onClear = { time = "" }) { time = it.toString() }
            }
        }
        Spacer(Modifier.height(12.dp))
        ReminderPicker(reminder, listOf(0, 5, 15, 30, 60)) { reminder = it }
        Spacer(Modifier.height(18.dp))
        FieldLabel(stringResource(R.string.note), optional = true)
        Spacer(Modifier.height(8.dp))
        FormInput(note, { note = it }, stringResource(R.string.note_hint))
        Spacer(Modifier.height(18.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun NewTaskScreenPreview() {
    DayLineTheme { NewTaskScreen(LocalDate.now(), {}, {}) }
}

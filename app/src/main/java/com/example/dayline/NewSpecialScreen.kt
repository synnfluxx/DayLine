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
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun NewSpecialScreen(
    initialDate: LocalDate,
    onCancel: () -> Unit,
    onCreate: (TaskEntity) -> Unit,
    initial: TaskEntity? = null,
    saving: Boolean = false
) {
    val item = initial ?: TaskEntity(date = initialDate.toString(), kind = "special", repeatYearly = true)
    var name by rememberSaveable { mutableStateOf(item.title) }
    var dateText by rememberSaveable { mutableStateOf(item.date) }
    var repeatYearly by rememberSaveable { mutableStateOf(item.repeatYearly) }
    var reminderOption by rememberSaveable { mutableIntStateOf(item.reminderOption) }
    var note by rememberSaveable { mutableStateOf(item.note) }
    val context = LocalContext.current
    val date = LocalDate.parse(dateText)
    val dateLabel = date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ru")))

    FormScreen(
        title = if (initial == null) stringResource(R.string.new_special_date) else "Изменить дату",
        saveLabel = "Сохранить дату", canSave = name.isNotBlank(), saving = saving, onCancel = onCancel,
        onSave = { onCreate(item.copy(title = name.trim(), date = dateText, repeatYearly = repeatYearly,
            reminderOption = reminderOption, note = note.trim())) }
    ) {
        FieldLabel(stringResource(R.string.task_name))
        Spacer(Modifier.height(8.dp))
        FormInput(name, { name = it }, stringResource(R.string.demo_daria_birthday), bold = true)
        Spacer(Modifier.height(24.dp))
        SwitchCard(dateLabel, { context.pickDate(date) { dateText = it.toString() } },
            stringResource(R.string.repeat_yearly), repeatYearly, { repeatYearly = it })
        Spacer(Modifier.height(24.dp))
        FieldLabel(stringResource(R.string.remind))
        Spacer(Modifier.height(8.dp))
        SegmentedSelector(listOf(stringResource(R.string.remind_on_day), stringResource(R.string.remind_day_before),
            stringResource(R.string.remind_week_before)), reminderOption, { reminderOption = it })
        Spacer(Modifier.height(24.dp))
        FieldLabel("Заметки")
        Spacer(Modifier.height(8.dp))
        FormInput(note, { note = it }, "Добавить заметку")
        Spacer(Modifier.height(24.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun NewSpecialScreenPreview() {
    DayLineTheme { NewSpecialScreen(LocalDate.now(), {}, {}) }
}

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

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Composable
internal fun NewEventScreen(
    initialDate: LocalDate,
    onCancel: () -> Unit,
    onCreate: (TaskEntity) -> Unit,
    initial: TaskEntity? = null,
    saving: Boolean = false
) {
    val item = initial ?: TaskEntity(date = initialDate.toString(), kind = "event", reminderMinutes = 10)
    var name by rememberSaveable { mutableStateOf(item.title) }
    var dateText by rememberSaveable { mutableStateOf(item.date) }
    var allDay by rememberSaveable { mutableStateOf(item.allDay) }
    var timeStart by rememberSaveable { mutableStateOf(item.time.ifEmpty { "10:00" }) }
    var timeEnd by rememberSaveable { mutableStateOf(item.timeEnd.ifEmpty { "11:00" }) }
    var place by rememberSaveable { mutableStateOf(item.place) }
    var repeatOption by rememberSaveable { mutableIntStateOf(item.repeatOption) }
    var reminder by rememberSaveable { mutableIntStateOf(item.reminderMinutes) }
    var note by rememberSaveable { mutableStateOf(item.note) }
    val context = LocalContext.current
    val date = LocalDate.parse(dateText)
    val validTime = allDay || timeEnd > timeStart
    val dateLabel = if (date == LocalDate.now()) stringResource(R.string.today)
        else date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ru")))

    FormScreen(
        title = if (initial == null) stringResource(R.string.new_event) else "Изменить событие",
        saveLabel = if (initial == null) stringResource(R.string.create_event) else "Сохранить",
        canSave = name.isNotBlank() && validTime, saving = saving, onCancel = onCancel,
        onSave = { onCreate(item.copy(title = name.trim(), date = dateText, allDay = allDay,
            time = if (allDay) "" else timeStart, timeEnd = if (allDay) "" else timeEnd,
            place = place.trim(), repeatOption = repeatOption, reminderMinutes = reminder, note = note.trim())) }
    ) {
        FieldLabel(stringResource(R.string.event_name))
        Spacer(Modifier.height(8.dp))
        FormInput(name, { name = it }, stringResource(R.string.demo_design_crit), bold = true)
        Spacer(Modifier.height(18.dp))
        SwitchCard(dateLabel, { context.pickDate(date) { dateText = it.toString() } },
            stringResource(R.string.event_all_day), allDay, { allDay = it })
        if (!allDay) {
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChoiceCard(stringResource(R.string.event_start), timeStart, Modifier.weight(1f)) {
                    context.pickTime(LocalTime.parse(timeStart)) { timeStart = it.toString() }
                }
                ChoiceCard(stringResource(R.string.event_end), timeEnd, Modifier.weight(1f)) {
                    context.pickTime(LocalTime.parse(timeEnd)) { timeEnd = it.toString() }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        EventPlaceCard(place, { place = it }, stringResource(R.string.event_place_hint))
        Spacer(Modifier.height(18.dp))
        FieldLabel(stringResource(R.string.event_repeat))
        SegmentedSelector(listOf(stringResource(R.string.repeat_never), stringResource(R.string.repeat_weekly), "Каждый день"),
            repeatOption, { repeatOption = it })
        Spacer(Modifier.height(18.dp))
        ReminderPicker(reminder, listOf(0, 5, 10, 15, 30, 60)) { reminder = it }
        Spacer(Modifier.height(18.dp))
        FieldLabel("Заметки")
        Spacer(Modifier.height(8.dp))
        FormInput(note, { note = it }, "Добавить заметку")
        if (!validTime) Text("Окончание должно быть позже начала", color = Coral)
        Spacer(Modifier.height(24.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun NewEventScreenPreview() {
    DayLineTheme { NewEventScreen(LocalDate.now(), {}, {}) }
}

@Composable
private fun EventPlaceCard(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardGray)
            .padding(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.event_place), Modifier.weight(1f), color = DarkGray, fontSize = 15.sp)
            Text(stringResource(R.string.optional), color = DarkGray, fontSize = 12.sp)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Normal),
                modifier = Modifier.weight(1f),
                decorationBox = { input ->
                    Box {
                        if (value.isEmpty()) {
                            Text(hint, color = DarkGray, fontSize = 16.sp)
                        }
                        input()
                    }
                }
            )
            Text("›", Modifier.padding(start = 8.dp), color = Gray, fontSize = 22.sp)
        }
    }
}


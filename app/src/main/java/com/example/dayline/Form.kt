package com.example.dayline

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import android.content.Context
import android.content.DialogInterface
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults

@Composable
internal fun FormScreen(
    title: String, saveLabel: String, canSave: Boolean, saving: Boolean,
    onCancel: () -> Unit, onSave: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler(onBack = onCancel)
    Column(Modifier.fillMaxSize().background(Color.White).safeDrawingPadding().imePadding().padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel), color = DarkGray, fontSize = 15.sp) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), content = content)
        Box(
            Modifier.padding(vertical = 12.dp).fillMaxWidth().height(48.dp)
                .clip(RoundedCornerShape(16.dp)).background(Ink)
                .clickable(enabled = canSave && !saving, onClick = onSave),
            contentAlignment = Alignment.Center
        ) {
            Text(if (saving) "Сохранение…" else saveLabel, color = if (canSave) Color.White else Gray,
                fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun FieldLabel(text: String, optional: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), color = DarkGray, fontSize = 15.sp)
        if (optional) Text(stringResource(R.string.optional), color = DarkGray, fontSize = 12.sp)
    }
}

@Composable
internal fun FormInput(value: String, onChange: (String) -> Unit, hint: String, bold: Boolean = false) {
    val size = if (bold) 20.sp else 15.sp
    val weight = if (bold) FontWeight.Bold else FontWeight.Normal
    BasicTextField(
        value, onChange, singleLine = bold,
        textStyle = TextStyle(color = Ink, fontSize = size, fontWeight = weight),
        modifier = Modifier.fillMaxWidth().heightIn(min = if (bold) 54.dp else 108.dp)
            .background(CardGray, RoundedCornerShape(16.dp)).padding(14.dp),
        decorationBox = { input ->
            Box {
                if (value.isEmpty()) Text(hint, color = DarkGray, fontSize = size, fontWeight = weight)
                input()
            }
        }
    )
}

@Composable
internal fun ChoiceCard(
    label: String, value: String, modifier: Modifier = Modifier,
    muted: Boolean = false, optional: Boolean = false, onClick: () -> Unit
) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(CardGray).clickable(onClick = onClick).padding(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), color = DarkGray, fontSize = 15.sp)
            if (optional) Text(stringResource(R.string.optional), color = DarkGray, fontSize = 9.sp)
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, Modifier.weight(1f), color = if (muted) DarkGray else Ink, fontSize = 16.sp)
            Text("›", color = Gray, fontSize = 22.sp)
        }
    }
}

@Composable
internal fun SwitchCard(
    dateLabel: String, onDateClick: () -> Unit,
    switchLabel: String, checked: Boolean, onChecked: (Boolean) -> Unit
) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CardGray)) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onDateClick).padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.task_date), Modifier.weight(1f), color = Ink, fontSize = 17.sp)
            Text(dateLabel, color = Ink, fontSize = 17.sp)
            Text("›", Modifier.padding(start = 12.dp), color = Gray, fontSize = 22.sp)
        }
        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = Color(0xFFE0E0E0))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(switchLabel, Modifier.weight(1f), color = Ink, fontSize = 17.sp)
            Switch(checked, onChecked, colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White, checkedTrackColor = Ink, checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = Color.White, uncheckedTrackColor = Color(0xFFE0E0E0), uncheckedBorderColor = Color.Transparent
            ))
        }
    }
}

@Composable
internal fun SegmentedSelector(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(CardGray).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEachIndexed { i, title ->
            val on = i == selected
            Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                .background(if (on) Ink else Color.Transparent)
                .clickable { onSelect(i) }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                Text(title, color = if (on) Color.White else Ink, fontSize = 13.sp,
                    fontWeight = if (on) FontWeight.Medium else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun reminderLabel(m: Int) =
    if (m == 0) stringResource(R.string.none) else stringResource(R.string.minutes_before, m)

@Composable
internal fun ReminderPicker(minutes: Int, options: List<Int>, onChange: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(CardGray)
        .clickable { open = true }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.reminder), Modifier.weight(1f), color = Ink, fontSize = 15.sp)
        Text(reminderLabel(minutes), color = DarkGray, fontSize = 15.sp)
        Text("›", Modifier.padding(start = 14.dp), color = Gray, fontSize = 22.sp)
    }
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(stringResource(R.string.reminder)) },
        text = { Column { options.forEach { m ->
            TextButton(onClick = { onChange(m); open = false }) { Text(reminderLabel(m)) }
        } } },
        confirmButton = {}
    )
}

internal fun Context.pickDate(date: LocalDate, onPick: (LocalDate) -> Unit) =
    DatePickerDialog(this, { _, y, m, d -> onPick(LocalDate.of(y, m + 1, d)) },
        date.year, date.monthValue - 1, date.dayOfMonth).show()

internal fun Context.pickTime(
    initial: LocalTime, clearLabel: String? = null, onClear: () -> Unit = {}, onPick: (LocalTime) -> Unit
) = TimePickerDialog(this, { _, h, m -> onPick(LocalTime.of(h, m)) }, initial.hour, initial.minute, true)
    .apply { clearLabel?.let { setButton(DialogInterface.BUTTON_NEUTRAL, it) { _, _ -> onClear() } } }
    .show()

package com.example.dayline

import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.os.Build
import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.Job
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import android.widget.Toast
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private const val DAY_START = 3640
private const val DAY_COUNT = DAY_START * 2 + 1

private val RU = Locale.forLanguageTag("ru")
private val dayFmt = DateTimeFormatter.ofPattern("EEE", RU)
private val dateFmt = DateTimeFormatter.ofPattern("d MMMM'\n'yyyy", RU)

@Composable
internal fun PlannerScreen(storageDao: TaskDao? = null) {
    val today = remember { LocalDate.now() }
    val scope = rememberCoroutineScope()
    var showAddSheet by remember { mutableStateOf(false) }
    var monthView by rememberSaveable { mutableStateOf(false) }
    var calendarDate by rememberSaveable { mutableStateOf(today.toString()) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var editor by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    var selectedId by rememberSaveable { mutableStateOf((context as? Activity)?.intent?.getLongExtra("entryId", -1)?.takeIf { it > 0 }) }
    var saving by remember { mutableStateOf(false) }
    val dao = remember(context, storageDao) { storageDao ?: AppStorage.getInstance(context).taskDao() }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (!allowed) Toast.makeText(context, "Уведомления выключены. Их можно разрешить в настройках приложения", Toast.LENGTH_LONG).show()
    }
    val entries by remember(dao) { dao.observeTasks() }.collectAsState(initial = emptyList())
    val selected = entries.find { it.id == selectedId }

    LaunchedEffect(dao) {
        if (storageDao == null) dao.getTasks().forEach { Reminders.schedule(context, it) }
    }

    fun write(action: suspend () -> Unit) {
        scope.launch {
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                Toast.makeText(context, "Не удалось сохранить. Попробуйте ещё раз", Toast.LENGTH_LONG).show()
            }
        }
    }

    val dayPager = rememberPagerState(DAY_START) { DAY_COUNT }
    var dateScrollJob by remember { mutableStateOf<Job?>(null) }
    val swipeThreshold = with(LocalDensity.current) { 48.dp.toPx() }

    fun dateOf(dayPage: Int) = today.plusDays((dayPage - DAY_START).toLong())
    val selectedDate = if (monthView) LocalDate.parse(calendarDate) else dateOf(dayPager.settledPage)

    fun goToDate(date: LocalDate, animate: Boolean = true) {
        val target = (DAY_START + ChronoUnit.DAYS.between(today, date)).coerceIn(0, (DAY_COUNT - 1).toLong()).toInt()
        dateScrollJob?.cancel()
        dateScrollJob = scope.launch {
            if (animate) dayPager.animateScrollToPage(target, animationSpec = tween(250))
            else dayPager.scrollToPage(target)
        }
    }

    fun showDate(date: LocalDate) {
        calendarDate = date.toString()
        goToDate(date, animate = false)
    }

    fun save(item: TaskEntity) {
        if (saving) return
        saving = true
        write {
            try {
                val saved = if (item.id == 0L) item.copy(id = dao.insert(item))
                    else item.also { dao.update(it) }
                if (storageDao == null) Reminders.schedule(context, saved)
                editor = null
                showDate(LocalDate.parse(item.date))
                if (storageDao == null && Build.VERSION.SDK_INT >= 33 && item.nextReminder() != null) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            } finally { saving = false }
        }
    }

    fun complete(item: TaskEntity, completed: Boolean) = write {
        dao.setCompleted(item.id, completed)
        if (storageDao == null) Reminders.schedule(context, item.copy(isCompleted = completed))
    }

    if (editor != null) {
        val cancel = { if (!saving) editor = null }
        key(editor, selectedId) {
            when (editor) {
                "task" -> NewTaskScreen(selectedDate, cancel, ::save, selected, saving)
                "event" -> NewEventScreen(selectedDate, cancel, ::save, selected, saving)
                "special" -> NewSpecialScreen(selectedDate, cancel, ::save, selected, saving)
            }
        }
        return
    }

    if (selected != null) {
        key(selected.id) {
            val subtasks by remember(dao, selected.id) { dao.observeSubtasks(selected.id) }
                .collectAsState(initial = emptyList())
            DetailScreen(
                selected, selectedDate, subtasks,
                onBack = { selectedId = null },
                onEdit = { editor = selected.kind },
                onDelete = { write { dao.delete(selected.id); Reminders.cancel(context, selected.id); selectedId = null } },
                onComplete = { complete(selected, it) },
                onAddSubtask = { title -> write { dao.insertSubtask(SubtaskEntity(taskId = selected.id, title = title)) } },
                onCheckSubtask = { subtask, completed -> write { dao.setSubtaskCompleted(subtask.id, completed) } },
                onDeleteSubtask = { subtask -> write { dao.deleteSubtask(subtask.id) } }
            )
        }
        return
    }

    if (showAddSheet) {
        AddNewSheet(
            onDismiss = { showAddSheet = false },
            onSelect = { type ->
                selectedId = null
                when (type) {
                    AddType.Task -> editor = "task"
                    AddType.Event -> editor = "event"
                    AddType.Special -> editor = "special"
                    AddType.Habit -> {}
                }
            }
        )
    }

    fun closeCalendar() {
        showDate(LocalDate.parse(calendarDate))
        monthView = false
    }

    BackHandler(enabled = monthView && !showAddSheet) { closeCalendar() }

    if (showSettings) {
        BackHandler { showSettings = false }
        SettingsScreen()
        return
    }

    if (monthView) {
        MonthCalendarScreen(
            month = YearMonth.from(selectedDate),
            selectedDate = selectedDate,
            entries = entries,
            onMonthChange = { month ->
                calendarDate = month.atDay(minOf(selectedDate.dayOfMonth, month.lengthOfMonth())).toString()
            },
            onDateSelected = { calendarDate = it.toString() },
            onOpen = { selectedId = it.id },
            onAdd = { showAddSheet = true },
            onCalendarClick = { closeCalendar() },
            onSettingsClick = { showSettings = true }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(30.dp))
        Header(selectedDate)
        Spacer(Modifier.height(26.dp))

        // Дата берётся только из dayPager: неделя больше не прокручивает его в ответ.
        val weekStart = selectedDate.with(DayOfWeek.MONDAY)
        AnimatedContent(
            targetState = weekStart,
            transitionSpec = {
                val direction = if (targetState > initialState)
                    androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Left
                else androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Right
                slideIntoContainer(direction, tween(250)) togetherWith slideOutOfContainer(direction, tween(250))
            },
            modifier = Modifier.fillMaxWidth().pointerInput(selectedDate, swipeThreshold) {
                var distance = 0f
                detectHorizontalDragGestures(
                    onDragStart = { distance = 0f },
                    onDragEnd = {
                        if (distance <= -swipeThreshold) goToDate(selectedDate.plusWeeks(1))
                        else if (distance >= swipeThreshold) goToDate(selectedDate.minusWeeks(1))
                    },
                    onHorizontalDrag = { change, amount -> change.consume(); distance += amount }
                )
            }, label = "week"
        ) { week ->
            WeekStrip(week, selectedDate, onDateSelected = { goToDate(it) })
        }

        Spacer(Modifier.height(28.dp))

        HorizontalPager(state = dayPager, modifier = Modifier.weight(1f)) { page ->
            val date = dateOf(page)
            DayTasks(
                date, entries,
                onOpen = { selectedId = it.id },
                onComplete = ::complete
            )
        }

        BottomPanel(
            onAddClick = { showAddSheet = true },
            onCalendarClick = {
                calendarDate = selectedDate.toString()
                monthView = true
            },
            onSettingsClick = {
                showSettings = true
            }
        )
    }
}

@Composable
private fun DayTasks(
    date: LocalDate,
    entries: List<TaskEntity>,
    onOpen: (TaskEntity) -> Unit,
    onComplete: (TaskEntity, Boolean) -> Unit
) {
    val dayEntries = remember(entries, date) { entries.filter { it.occursOn(date) }.sortedWith(entryOrder) }
    LazyColumn(Modifier.fillMaxSize()) {
        if (dayEntries.isEmpty()) {
            item { Text("На этот день пока нет дел", Modifier.padding(vertical = 32.dp), color = DarkGray, fontSize = 17.sp) }
        }
        items(dayEntries, key = { it.id }) { item ->
            TaskRow(
                title = item.title,
                icon = when (item.kind) { "event" -> R.drawable.ic_calendar; "special" -> R.drawable.ic_alerts; else -> R.drawable.ic_checkbox },
                time = when { item.kind == "special" -> ""; item.allDay -> "Весь день"; item.kind == "event" -> "${item.time}–${item.timeEnd}"; else -> item.time },
                completed = item.isCompleted,
                onCompletionChange = if (item.kind == "task") { { onComplete(item, it) } } else null,
                onOpen = { onOpen(item) }
            )
        }
    }
}

@Composable
private fun Header(date: LocalDate) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = date.format(dayFmt).replaceFirstChar { it.uppercase() },
            color = Ink,
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .size(18.dp)
                .background(Coral, CircleShape)
        )

        Spacer(Modifier.weight(1f))

        Text(
            text = date.format(dateFmt),
            color = Gray,
            fontSize = 18.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun WeekStrip(
    monday: LocalDate,
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit
) {
    Row(Modifier.fillMaxWidth()) {
        repeat(7) { i ->
            val date = monday.plusDays(i.toLong())
            val selected = date == selectedDate

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onDateSelected(date) },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .width(42.dp)
                        .border(
                            1.dp,
                            if (selected) SelectedBorder else Color.Transparent,
                            RoundedCornerShape(16.dp)
                        )
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        color = if (selected) Ink else Gray,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(3.dp))

                    Text(
                        text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, RU).uppercase(RU),
                        color = if (selected) Coral else DarkGray,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskRow(
    title: String,
    icon: Int,
    time: String,
    completed: Boolean = false,
    onCompletionChange: ((Boolean) -> Unit)? = null,
    onOpen: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 70.dp)
                .clickable(onClick = onOpen)
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onCompletionChange != null) {
                Box(Modifier.size(40.dp).toggleable(completed, role = Role.Checkbox, onValueChange = onCompletionChange), contentAlignment = Alignment.Center) {
                    CompletionIcon(completed)
                }
            } else {
                PlannerIcon(icon)
            }

            Spacer(Modifier.width(14.dp))

            Text(
                text = title,
                modifier = Modifier.weight(1f),
                color = if (completed) Gray else Ink,
                fontSize = 18.sp,
                fontWeight = if (completed) FontWeight.Normal else FontWeight.Bold,
                textDecoration = if (completed)
                    TextDecoration.LineThrough else TextDecoration.None
            )

            if (time.isNotEmpty()) {
                Spacer(Modifier.width(12.dp))
                Text(text = time, color = Gray, fontSize = 16.sp)
            }
        }

        DottedDivider()
    }
}

@Composable
internal fun BottomPanel(onAddClick: () -> Unit, onCalendarClick: () -> Unit, monthView: Boolean = false, onSettingsClick: () -> Unit = {}) {
    val addDescription = stringResource(R.string.add)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier.size(48.dp).clickable(onClick = onCalendarClick)
                .semantics { contentDescription = if (monthView) "К списку дня" else "Открыть календарь" },
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PlannerIcon(R.drawable.ic_calendar_active)
            Spacer(Modifier.height(6.dp))
        }

        Box(
            modifier = Modifier
                .size(width = 72.dp, height = 44.dp)
                .background(Color(0xFFF4F4F4), RoundedCornerShape(50))
                .clickable(onClick = onAddClick)
                .semantics { contentDescription = addDescription },
            contentAlignment = Alignment.Center
        ) {
            PlannerIcon(R.drawable.ic_plus)
        }

        Column(
            Modifier.size(48.dp).clickable(onClick = onSettingsClick),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PlannerIcon(R.drawable.ic_settings)
            Spacer(Modifier.height(6.dp))
        }

    }
}

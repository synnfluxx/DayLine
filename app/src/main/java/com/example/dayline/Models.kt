package com.example.dayline

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index
import java.time.LocalDate

internal enum class AddType(
    @StringRes val title: Int,
    @StringRes val subtitle: Int,
    @DrawableRes val icon: Int
) {
    Task(R.string.type_task, R.string.type_task_sub, R.drawable.ic_checkbox),
    Event(R.string.type_event, R.string.type_event_sub, R.drawable.ic_calendar),
    Special(R.string.type_special, R.string.type_special_sub, R.drawable.ic_alerts),
    Habit(R.string.type_habit, R.string.type_habit_sub, R.drawable.ic_habit)
}

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String = "",
    val date: String, // Например, "2026-11-23"
    val time: String = "",
    val note: String = "",
    val reminderMinutes: Int = 0,
    val isCompleted: Boolean = false,
    @ColumnInfo(defaultValue = "'task'") val kind: String = "task",
    @ColumnInfo(defaultValue = "''") val timeEnd: String = "",
    @ColumnInfo(defaultValue = "0") val allDay: Boolean = false,
    @ColumnInfo(defaultValue = "''") val place: String = "",
    @ColumnInfo(defaultValue = "0") val repeatOption: Int = 0,
    @ColumnInfo(defaultValue = "0") val repeatYearly: Boolean = false,
    @ColumnInfo(defaultValue = "0") val reminderOption: Int = 0
)

@Entity(
    tableName = "subtasks",
    foreignKeys = [ForeignKey(entity = TaskEntity::class, parentColumns = ["id"],
        childColumns = ["taskId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("taskId")]
)
data class SubtaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val title: String,
    val isCompleted: Boolean = false
)

internal fun TaskEntity.occursOn(day: LocalDate, start: LocalDate = LocalDate.parse(date)): Boolean {
    if (day < start) return false
    return when {
        kind == "special" && repeatYearly -> start.withYear(day.year) == day
        kind == "event" && repeatOption == 1 -> start.dayOfWeek == day.dayOfWeek
        kind == "event" && repeatOption == 2 -> true // Каждый день
        else -> start == day
    }
}

internal val entryOrder = compareBy<TaskEntity> { it.isCompleted }
    .thenBy { it.allDay || it.kind == "special" || it.time.isBlank() }
    .thenBy { if (it.allDay || it.kind == "special") "" else it.time }
    .thenBy { it.id }

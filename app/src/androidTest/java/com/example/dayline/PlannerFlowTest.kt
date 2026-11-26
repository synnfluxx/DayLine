package com.example.dayline

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import java.io.File
import java.time.LocalDate

class PlannerFlowTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var db: AppStorage
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val today = LocalDate.now().toString()

    @Before fun setup() { db = Room.inMemoryDatabaseBuilder(context, AppStorage::class.java).build() }
    @After fun close() { db.close() }
    @Test fun detailsEditingAndChecklist() = runBlocking {
        val dao = db.taskDao()
        val taskId = dao.insert(TaskEntity(title = "Отжимания ×100", date = today, time = "", note = "Четыре подхода по 25. Следите за техникой и отдыхайте между подходами.", reminderMinutes = 0))
        val eventId = dao.insert(TaskEntity(title = "Дизайн-крит", date = today, time = "10:00", timeEnd = "11:00", note = "Посмотреть новые экраны, поделиться обратной связью и согласовать следующие шаги.", reminderMinutes = 0, kind = "event", place = "Работа · Дизайн"))
        dao.insert(TaskEntity(title = "20-летие Дарьи", date = today, time = "", note = "Купить цветы и открытку. Позвонить Дарье утром.", reminderMinutes = 0, kind = "special", repeatYearly = true, reminderOption = 1))
        repeat(4) { dao.insertSubtask(SubtaskEntity(taskId = taskId, title = "Подход ${it + 1} · 25 отжиманий")) }
        dao.insertSubtask(SubtaskEntity(taskId = eventId, title = "Собрать референсы", isCompleted = true))
        dao.insertSubtask(SubtaskEntity(taskId = eventId, title = "Подготовить новые экраны"))
        dao.insertSubtask(SubtaskEntity(taskId = eventId, title = "Записать вопросы"))
        compose.setContent { androidx.compose.material3.MaterialTheme { PlannerScreen(dao) } }
        compose.waitUntil { compose.onAllNodesWithText("Отжимания ×100").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Отжимания ×100").performClick()
        compose.onNodeWithText("Подзадачи").assertExists()
        capture("task-detail")
        compose.onNodeWithText("Подход 1 · 25 отжиманий").performScrollTo().performClick()
        compose.waitUntil { runBlocking { dao.observeSubtasks(taskId).first().first().isCompleted } }
        compose.onNodeWithText("1 из 4").assertExists()
        compose.onNodeWithText("Отметить выполненным").performClick()
        compose.waitUntil { runBlocking { dao.observeTasks().first().find { it.id == taskId }!!.isCompleted } }
        compose.onNodeWithContentDescription("Меню записи").performClick()
        compose.onNodeWithText("Редактировать").performClick()
        compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("Отжимания ×80")
        compose.onNodeWithText("Сохранить").performClick()
        compose.waitUntil { runBlocking { dao.observeTasks().first().any { it.title == "Отжимания ×80" } } }
        compose.onNodeWithText("Сегодня").performClick()
        compose.onNodeWithText("Дизайн-крит").performClick()
        capture("event-detail")
        compose.onNodeWithText("Сегодня").performClick()
        compose.onNodeWithText("20-летие Дарьи").performClick()
        capture("special-detail")
        compose.onNodeWithText("Изменить дату").performClick()
        compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("День рождения Дарьи")
        compose.onNodeWithText("Сохранить дату").performClick()
        compose.waitUntil { runBlocking { dao.observeTasks().first().any { it.title == "День рождения Дарьи" } } }
        compose.onNodeWithContentDescription("Меню записи").performClick()
        compose.onNodeWithText("Удалить").performClick()
        compose.onNodeWithText("Удалить запись?").assertExists()
        compose.onNodeWithText("Удалить").performClick()
        compose.waitUntil { runBlocking { dao.observeTasks().first().size == 2 } }
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        File(context.cacheDir, "$name.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test fun createsAllThreeTypes() = runBlocking {
        val dao = db.taskDao()
        compose.setContent { androidx.compose.material3.MaterialTheme { PlannerScreen(dao) } }
        listOf("Задача" to "Создать задачу", "Событие" to "Создать событие", "Особая дата" to "Сохранить дату").forEachIndexed { index, (type, button) ->
            compose.onNodeWithContentDescription("Добавить").performClick()
            compose.onNodeWithText(type).performClick()
            compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("Запись $index")
            compose.onNodeWithText(button).performClick()
            compose.waitUntil { runBlocking { dao.observeTasks().first().size == index + 1 } }
            compose.onNodeWithText("Запись $index").assertExists()
        }
        assertEquals(setOf("task", "event", "special"), dao.observeTasks().first().map { it.kind }.toSet())
    }

    @Test fun migrationAndPersistence() = runBlocking {
        val name = "migration-test.db"
        context.deleteDatabase(name)
        val file = context.getDatabasePath(name)
        file.parentFile!!.mkdirs()
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(file, null).use {
            it.execSQL("CREATE TABLE tasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, date TEXT NOT NULL, time TEXT NOT NULL, note TEXT NOT NULL, reminderMinutes INTEGER NOT NULL, isCompleted INTEGER NOT NULL)")
            it.execSQL("INSERT INTO tasks VALUES (1, 'Старая задача', '$today', '', '', 0, 1)")
            it.version = 1
        }
        fun open() = Room.databaseBuilder(context, AppStorage::class.java, name).addMigrations(AppStorage.MIGRATION_1_2).build()
        var storage = open()
        try {
            val dao = storage.taskDao()
            assertTrue(dao.observeTasks().first().single().isCompleted)
            dao.insertSubtask(SubtaskEntity(taskId = 1, title = "Сохранённая подзадача"))
            dao.insert(TaskEntity(title = "Событие", date = today, time = "10:00", note = "Заметка", reminderMinutes = 0, kind = "event"))
        } finally { storage.close() }
        storage = open()
        try {
            val dao = storage.taskDao()
            assertEquals(2, dao.observeTasks().first().size)
            assertEquals("Сохранённая подзадача", dao.observeSubtasks(1).first().single().title)
            dao.delete(1)
            assertTrue(dao.observeSubtasks(1).first().isEmpty())
        } finally { storage.close() }
        context.deleteDatabase(name)
    }
}

package com.example

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class LifeOSViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: LifeOSRepository

    // Active Screen Tab
    var activeTab by mutableStateOf("DASHBOARD")

    // General App Alert/Notification String (for backup success, etc)
    var appNotification by mutableStateOf<String?>(null)

    // Observables
    val tasks: StateFlow<List<Task>>
    val projects: StateFlow<List<Project>>
    val quickIdeas: StateFlow<List<QuickIdea>>
    val contentItems: StateFlow<List<ContentItem>>
    val habits: StateFlow<List<Habit>>
    val goals: StateFlow<List<Goal>>
    val notes: StateFlow<List<Note>>

    // Task Filters & States
    var taskSearchQuery by mutableStateOf("")
    var selectedTaskCategoryFilter by mutableStateOf("الكل")
    var selectedTaskPriorityFilter by mutableStateOf("الكل")
    var isAddingTask by mutableStateOf(false)
    var editingTask by mutableStateOf<Task?>(null)

    // Project States
    var projectSearchQuery by mutableStateOf("")
    var isAddingProject by mutableStateOf(false)
    var editingProject by mutableStateOf<Project?>(null)

    // Idea States
    var ideaSearchQuery by mutableStateOf("")
    var selectedIdeaCategoryFilter by mutableStateOf("الكل")
    var isAddingIdea by mutableStateOf(false)
    var editingIdea by mutableStateOf<QuickIdea?>(null)

    // Content States
    var contentSearchQuery by mutableStateOf("")
    var selectedContentPlatformFilter by mutableStateOf("الكل")
    var selectedContentStatusFilter by mutableStateOf("الكل")
    var isAddingContent by mutableStateOf(false)
    var editingContent by mutableStateOf<ContentItem?>(null)

    // Habit States
    var isAddingHabit by mutableStateOf(false)
    var editingHabit by mutableStateOf<Habit?>(null)

    // Goal States
    var isAddingGoal by mutableStateOf(false)
    var editingGoal by mutableStateOf<Goal?>(null)

    // Note States
    var noteSearchQuery by mutableStateOf("")
    var selectedNoteCategoryFilter by mutableStateOf("الكل")
    var isAddingNote by mutableStateOf(false)
    var editingNote by mutableStateOf<Note?>(null)

    // Selected Date for Calendar Screen (defaults to today)
    var calendarSelectedDate by mutableStateOf(getTodayDateString())

    init {
        val database = AppDatabase.getDatabase(application)
        repository = LifeOSRepository(database.lifeOSDao())

        tasks = repository.allTasks.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        projects = repository.allProjects.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        quickIdeas = repository.allQuickIdeas.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        contentItems = repository.allContentItems.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        habits = repository.allHabits.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        goals = repository.allGoals.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        notes = repository.allNotes.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    // Helper: Format Dates
    fun getTodayDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
    }

    // --- TASK ACTIONS ---
    fun saveTask(
        title: String,
        priority: String,
        dueDate: String,
        dueTime: String,
        category: String,
        isRecurring: Boolean,
        recurrenceInterval: String,
        projectId: Int?,
        id: Int = 0
    ) {
        viewModelScope.launch {
            val task = Task(
                id = id,
                title = title,
                priority = priority,
                dueDate = dueDate,
                dueTime = dueTime,
                category = category,
                isCompleted = if (id != 0) (tasks.value.find { it.id == id }?.isCompleted ?: false) else false,
                isRecurring = isRecurring,
                recurrenceInterval = recurrenceInterval,
                projectId = projectId
            )
            repository.insertTask(task)
            triggerNotification("تم حفظ المهمة: $title")
        }
    }

    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            val updated = task.copy(isCompleted = !task.isCompleted)
            repository.insertTask(updated)
            if (updated.isCompleted) {
                triggerNotification("أحسنت! أكملت مهمة: ${task.title}")
                // If recurring task, recreate for next occurrence
                if (task.isRecurring && task.recurrenceInterval.isNotEmpty()) {
                    val nextDate = calculateNextOccurrence(task.dueDate, task.recurrenceInterval)
                    val recurringTask = task.copy(
                        id = 0,
                        dueDate = nextDate,
                        isCompleted = false
                    )
                    repository.insertTask(recurringTask)
                }
            }
        }
    }

    private fun calculateNextOccurrence(currentDateStr: String, interval: String): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
        return try {
            val date = sdf.parse(currentDateStr) ?: Date()
            val cal = Calendar.getInstance()
            cal.time = date
            if (interval == "يومي") {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            } else if (interval == "أسبوعي") {
                cal.add(Calendar.WEEK_OF_YEAR, 1)
            }
            sdf.format(cal.time)
        } catch (e: Exception) {
            getTodayDateString()
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
            triggerNotification("تم حذف المهمة: ${task.title}")
        }
    }

    // --- PROJECT ACTIONS ---
    fun saveProject(
        title: String,
        description: String,
        startDate: String,
        endDate: String,
        isArchived: Boolean = false,
        notes: String = "",
        id: Int = 0
    ) {
        viewModelScope.launch {
            val project = Project(
                id = id,
                title = title,
                description = description,
                startDate = startDate,
                endDate = endDate,
                isArchived = isArchived,
                notes = notes
            )
            repository.insertProject(project)
            triggerNotification("تم حفظ المشروع: $title")
        }
    }

    fun deleteProject(project: Project) {
        viewModelScope.launch {
            repository.deleteProject(project)
            triggerNotification("تم حذف المشروع: ${project.title}")
        }
    }

    // --- QUICK IDEA ACTIONS ---
    fun saveQuickIdea(
        title: String,
        description: String,
        category: String,
        tags: String,
        id: Int = 0
    ) {
        viewModelScope.launch {
            val idea = QuickIdea(
                id = id,
                title = title,
                description = description,
                category = category,
                tags = tags
            )
            repository.insertQuickIdea(idea)
            triggerNotification("تم حفظ الفكرة: $title")
        }
    }

    fun deleteQuickIdea(idea: QuickIdea) {
        viewModelScope.launch {
            repository.deleteQuickIdea(idea)
            triggerNotification("تم حذف الفكرة: ${idea.title}")
        }
    }

    // --- CONTENT PLANNER ACTIONS ---
    fun saveContentItem(
        title: String,
        platform: String,
        status: String,
        publishDate: String,
        notes: String = "",
        id: Int = 0
    ) {
        viewModelScope.launch {
            val item = ContentItem(
                id = id,
                title = title,
                platform = platform,
                status = status,
                publishDate = publishDate,
                notes = notes
            )
            repository.insertContentItem(item)
            triggerNotification("تم حفظ المحتوى: $title")
        }
    }

    fun deleteContentItem(item: ContentItem) {
        viewModelScope.launch {
            repository.deleteContentItem(item)
            triggerNotification("تم حذف المحتوى: ${item.title}")
        }
    }

    // --- HABIT TRACKER ACTIONS ---
    fun saveHabit(
        title: String,
        frequency: String,
        id: Int = 0
    ) {
        viewModelScope.launch {
            val habit = Habit(
                id = id,
                title = title,
                frequency = frequency
            )
            repository.insertHabit(habit)
            triggerNotification("تم حفظ العادة: $title")
        }
    }

    fun toggleHabitCompletion(habit: Habit) {
        viewModelScope.launch {
            val todayStr = getTodayDateString()
            val isCurrentlyCompleted = habit.isCompletedToday
            
            val updated = if (!isCurrentlyCompleted) {
                // Mark Completed
                val currentStreak = habit.streak
                val lastDate = habit.lastCompletedDate
                
                val newStreak = when {
                    lastDate.isEmpty() -> 1
                    isYesterday(lastDate) -> currentStreak + 1
                    lastDate == todayStr -> currentStreak // Same day, keep streak
                    else -> 1 // Streak broken
                }
                
                val newHistory = if (habit.history.isEmpty()) todayStr else "${habit.history},$todayStr"
                
                habit.copy(
                    isCompletedToday = true,
                    streak = newStreak,
                    lastCompletedDate = todayStr,
                    history = newHistory
                )
            } else {
                // Unmark Completed
                val previousStreak = (habit.streak - 1).coerceAtLeast(0)
                val newHistory = habit.history.split(",").filter { it != todayStr }.joinToString(",")
                
                habit.copy(
                    isCompletedToday = false,
                    streak = previousStreak,
                    lastCompletedDate = if (newHistory.isEmpty()) "" else newHistory.split(",").last(),
                    history = newHistory
                )
            }
            
            repository.insertHabit(updated)
            if (updated.isCompletedToday) {
                triggerNotification("رائع! أحرزت تقدماً في عادة: ${habit.title}")
            }
        }
    }

    private fun isYesterday(dateStr: String): Boolean {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
        return try {
            val date = sdf.parse(dateStr) ?: return false
            val cal = Calendar.getInstance()
            cal.time = date
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val dayAfter = sdf.format(cal.time)
            dayAfter == getTodayDateString()
        } catch (e: Exception) {
            false
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            repository.deleteHabit(habit)
            triggerNotification("تم حذف العادة: ${habit.title}")
        }
    }

    // --- GOAL ACTIONS ---
    fun saveGoal(
        title: String,
        description: String,
        timeframe: String,
        targetDate: String,
        progress: Float,
        indicators: String = "",
        id: Int = 0
    ) {
        viewModelScope.launch {
            val goal = Goal(
                id = id,
                title = title,
                description = description,
                timeframe = timeframe,
                targetDate = targetDate,
                progress = progress,
                indicators = indicators
            )
            repository.insertGoal(goal)
            triggerNotification("تم حفظ الهدف: $title")
        }
    }

    fun deleteGoal(goal: Goal) {
        viewModelScope.launch {
            repository.deleteGoal(goal)
            triggerNotification("تم حذف الهدف: ${goal.title}")
        }
    }

    // --- NOTE ACTIONS ---
    fun saveNote(
        title: String,
        content: String,
        category: String,
        isPinned: Boolean = false,
        isArchived: Boolean = false,
        id: Int = 0
    ) {
        viewModelScope.launch {
            val note = Note(
                id = id,
                title = title,
                content = content,
                category = category,
                isPinned = isPinned,
                isArchived = isArchived,
                timestamp = if (id != 0) (notes.value.find { it.id == id }?.timestamp ?: System.currentTimeMillis()) else System.currentTimeMillis()
            )
            repository.insertNote(note)
            triggerNotification("تم حفظ الملاحظة: $title")
        }
    }

    fun toggleNotePin(note: Note) {
        viewModelScope.launch {
            val updated = note.copy(isPinned = !note.isPinned)
            repository.insertNote(updated)
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            repository.deleteNote(note)
            triggerNotification("تم حذف الملاحظة: ${note.title}")
        }
    }


    // --- NOTIFICATION UTILS ---
    private fun triggerNotification(message: String) {
        viewModelScope.launch {
            appNotification = message
        }
    }

    fun dismissNotification() {
        appNotification = null
    }

    // --- BACKUP & RESTORE ---
    fun generateBackupString(): String {
        val root = JSONObject()
        try {
            // Tasks
            val tasksArr = JSONArray()
            tasks.value.forEach {
                val obj = JSONObject()
                    .put("title", it.title)
                    .put("priority", it.priority)
                    .put("dueDate", it.dueDate)
                    .put("dueTime", it.dueTime)
                    .put("category", it.category)
                    .put("isCompleted", it.isCompleted)
                    .put("isRecurring", it.isRecurring)
                    .put("recurrenceInterval", it.recurrenceInterval)
                tasksArr.put(obj)
            }
            root.put("tasks", tasksArr)

            // Projects
            val projectsArr = JSONArray()
            projects.value.forEach {
                val obj = JSONObject()
                    .put("title", it.title)
                    .put("description", it.description)
                    .put("startDate", it.startDate)
                    .put("endDate", it.endDate)
                    .put("isArchived", it.isArchived)
                    .put("notes", it.notes)
                projectsArr.put(obj)
            }
            root.put("projects", projectsArr)

            // Ideas
            val ideasArr = JSONArray()
            quickIdeas.value.forEach {
                val obj = JSONObject()
                    .put("title", it.title)
                    .put("description", it.description)
                    .put("category", it.category)
                    .put("tags", it.tags)
                ideasArr.put(obj)
            }
            root.put("quick_ideas", ideasArr)

            // Content
            val contentArr = JSONArray()
            contentItems.value.forEach {
                val obj = JSONObject()
                    .put("title", it.title)
                    .put("platform", it.platform)
                    .put("status", it.status)
                    .put("publishDate", it.publishDate)
                    .put("notes", it.notes)
                contentArr.put(obj)
            }
            root.put("content_items", contentArr)

            // Habits
            val habitsArr = JSONArray()
            habits.value.forEach {
                val obj = JSONObject()
                    .put("title", it.title)
                    .put("streak", it.streak)
                    .put("lastCompletedDate", it.lastCompletedDate)
                    .put("isCompletedToday", it.isCompletedToday)
                    .put("frequency", it.frequency)
                    .put("history", it.history)
                habitsArr.put(obj)
            }
            root.put("habits", habitsArr)

            // Goals
            val goalsArr = JSONArray()
            goals.value.forEach {
                val obj = JSONObject()
                    .put("title", it.title)
                    .put("description", it.description)
                    .put("timeframe", it.timeframe)
                    .put("targetDate", it.targetDate)
                    .put("progress", it.progress.toDouble())
                    .put("indicators", it.indicators)
                goalsArr.put(obj)
            }
            root.put("goals", goalsArr)

            // Notes
            val notesArr = JSONArray()
            notes.value.forEach {
                val obj = JSONObject()
                    .put("title", it.title)
                    .put("content", it.content)
                    .put("category", it.category)
                    .put("isPinned", it.isPinned)
                    .put("isArchived", it.isArchived)
                notesArr.put(obj)
            }
            root.put("notes", notesArr)

            root.put("backupTime", System.currentTimeMillis())
            triggerNotification("تم إنشاء رمز النسخة الاحتياطية بنجاح!")
            return root.toString()
        } catch (e: Exception) {
            triggerNotification("خطأ أثناء إنشاء النسخة الاحتياطية")
            return ""
        }
    }

    fun restoreFromBackupString(backupStr: String): Boolean {
        if (backupStr.trim().isEmpty()) {
            triggerNotification("رمز النسخة الاحتياطية فارغ")
            return false
        }
        return try {
            val root = JSONObject(backupStr)
            viewModelScope.launch {
                // Delete everything first (or insert replaces conflict, but let's clear to reset cleanly)
                tasks.value.forEach { repository.deleteTask(it) }
                projects.value.forEach { repository.deleteProject(it) }
                quickIdeas.value.forEach { repository.deleteQuickIdea(it) }
                contentItems.value.forEach { repository.deleteContentItem(it) }
                habits.value.forEach { repository.deleteHabit(it) }
                goals.value.forEach { repository.deleteGoal(it) }
                notes.value.forEach { repository.deleteNote(it) }

                // Restore Tasks
                val tasksArr = root.optJSONArray("tasks")
                if (tasksArr != null) {
                    for (i in 0 until tasksArr.length()) {
                        val obj = tasksArr.getJSONObject(i)
                        repository.insertTask(
                            Task(
                                title = obj.getString("title"),
                                priority = obj.getString("priority"),
                                dueDate = obj.getString("dueDate"),
                                dueTime = obj.optString("dueTime", ""),
                                category = obj.getString("category"),
                                isCompleted = obj.optBoolean("isCompleted", false),
                                isRecurring = obj.optBoolean("isRecurring", false),
                                recurrenceInterval = obj.optString("recurrenceInterval", "")
                            )
                        )
                    }
                }

                // Restore Projects
                val projectsArr = root.optJSONArray("projects")
                if (projectsArr != null) {
                    for (i in 0 until projectsArr.length()) {
                        val obj = projectsArr.getJSONObject(i)
                        repository.insertProject(
                            Project(
                                title = obj.getString("title"),
                                description = obj.optString("description", ""),
                                startDate = obj.getString("startDate"),
                                endDate = obj.getString("endDate"),
                                isArchived = obj.optBoolean("isArchived", false),
                                notes = obj.optString("notes", "")
                            )
                        )
                    }
                }

                // Restore Ideas
                val ideasArr = root.optJSONArray("quick_ideas")
                if (ideasArr != null) {
                    for (i in 0 until ideasArr.length()) {
                        val obj = ideasArr.getJSONObject(i)
                        repository.insertQuickIdea(
                            QuickIdea(
                                title = obj.getString("title"),
                                description = obj.optString("description", ""),
                                category = obj.getString("category"),
                                tags = obj.optString("tags", "")
                            )
                        )
                    }
                }

                // Restore Content
                val contentArr = root.optJSONArray("content_items")
                if (contentArr != null) {
                    for (i in 0 until contentArr.length()) {
                        val obj = contentArr.getJSONObject(i)
                        repository.insertContentItem(
                            ContentItem(
                                title = obj.getString("title"),
                                platform = obj.getString("platform"),
                                status = obj.getString("status"),
                                publishDate = obj.getString("publishDate"),
                                notes = obj.optString("notes", "")
                            )
                        )
                    }
                }

                // Restore Habits
                val habitsArr = root.optJSONArray("habits")
                if (habitsArr != null) {
                    for (i in 0 until habitsArr.length()) {
                        val obj = habitsArr.getJSONObject(i)
                        repository.insertHabit(
                            Habit(
                                title = obj.getString("title"),
                                streak = obj.optInt("streak", 0),
                                lastCompletedDate = obj.optString("lastCompletedDate", ""),
                                isCompletedToday = obj.optBoolean("isCompletedToday", false),
                                frequency = obj.optString("frequency", "يومي"),
                                history = obj.optString("history", "")
                            )
                        )
                    }
                }

                // Restore Goals
                val goalsArr = root.optJSONArray("goals")
                if (goalsArr != null) {
                    for (i in 0 until goalsArr.length()) {
                        val obj = goalsArr.getJSONObject(i)
                        repository.insertGoal(
                            Goal(
                                title = obj.getString("title"),
                                description = obj.optString("description", ""),
                                timeframe = obj.getString("timeframe"),
                                targetDate = obj.getString("targetDate"),
                                progress = obj.optDouble("progress", 0.0).toFloat(),
                                indicators = obj.optString("indicators", "")
                            )
                        )
                    }
                }

                // Restore Notes
                val notesArr = root.optJSONArray("notes")
                if (notesArr != null) {
                    for (i in 0 until notesArr.length()) {
                        val obj = notesArr.getJSONObject(i)
                        repository.insertNote(
                            Note(
                                title = obj.getString("title"),
                                content = obj.getString("content"),
                                category = obj.optString("category", "عام"),
                                isPinned = obj.optBoolean("isPinned", false),
                                isArchived = obj.optBoolean("isArchived", false)
                            )
                        )
                    }
                }

                triggerNotification("تم استعادة جميع البيانات بنجاح!")
            }
            true
        } catch (e: Exception) {
            triggerNotification("فشل الاستعادة: كود غير صالح")
            false
        }
    }
}

package com.example.data

import kotlinx.coroutines.flow.Flow

class LifeOSRepository(private val dao: LifeOSDao) {

    // --- Tasks ---
    val allTasks: Flow<List<Task>> = dao.getAllTasks()
    suspend fun insertTask(task: Task) = dao.insertTask(task)
    suspend fun deleteTask(task: Task) = dao.deleteTask(task)
    suspend fun deleteTaskById(id: Int) = dao.deleteTaskById(id)

    // --- Projects ---
    val allProjects: Flow<List<Project>> = dao.getAllProjects()
    suspend fun getProjectById(id: Int) = dao.getProjectById(id)
    suspend fun insertProject(project: Project) = dao.insertProject(project)
    suspend fun deleteProject(project: Project) = dao.deleteProject(project)
    suspend fun deleteProjectById(id: Int) = dao.deleteProjectById(id)

    // --- Quick Ideas ---
    val allQuickIdeas: Flow<List<QuickIdea>> = dao.getAllQuickIdeas()
    suspend fun insertQuickIdea(idea: QuickIdea) = dao.insertQuickIdea(idea)
    suspend fun deleteQuickIdea(idea: QuickIdea) = dao.deleteQuickIdea(idea)
    suspend fun deleteQuickIdeaById(id: Int) = dao.deleteQuickIdeaById(id)

    // --- Content Items ---
    val allContentItems: Flow<List<ContentItem>> = dao.getAllContentItems()
    suspend fun insertContentItem(contentItem: ContentItem) = dao.insertContentItem(contentItem)
    suspend fun deleteContentItem(contentItem: ContentItem) = dao.deleteContentItem(contentItem)
    suspend fun deleteContentItemById(id: Int) = dao.deleteContentItemById(id)

    // --- Habits ---
    val allHabits: Flow<List<Habit>> = dao.getAllHabits()
    suspend fun insertHabit(habit: Habit) = dao.insertHabit(habit)
    suspend fun deleteHabit(habit: Habit) = dao.deleteHabit(habit)
    suspend fun deleteHabitById(id: Int) = dao.deleteHabitById(id)

    // --- Goals ---
    val allGoals: Flow<List<Goal>> = dao.getAllGoals()
    suspend fun insertGoal(goal: Goal) = dao.insertGoal(goal)
    suspend fun deleteGoal(goal: Goal) = dao.deleteGoal(goal)
    suspend fun deleteGoalById(id: Int) = dao.deleteGoalById(id)

    // --- Notes ---
    val allNotes: Flow<List<Note>> = dao.getAllNotes()
    suspend fun insertNote(note: Note) = dao.insertNote(note)
    suspend fun deleteNote(note: Note) = dao.deleteNote(note)
    suspend fun deleteNoteById(id: Int) = dao.deleteNoteById(id)
}

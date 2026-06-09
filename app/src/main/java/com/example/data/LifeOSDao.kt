package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface LifeOSDao {

    // --- Tasks Query ---
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, dueDate ASC, id DESC")
    fun getAllTasks(): Flow<List<Task>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task)

    @Delete
    suspend fun deleteTask(task: Task)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Int)


    // --- Projects Query ---
    @Query("SELECT * FROM projects ORDER BY isArchived ASC, id DESC")
    fun getAllProjects(): Flow<List<Project>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: Project)

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: Int): Project?

    @Delete
    suspend fun deleteProject(project: Project)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectById(id: Int)


    // --- Quick Ideas Query ---
    @Query("SELECT * FROM quick_ideas ORDER BY timestamp DESC")
    fun getAllQuickIdeas(): Flow<List<QuickIdea>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuickIdea(idea: QuickIdea)

    @Delete
    suspend fun deleteQuickIdea(idea: QuickIdea)

    @Query("DELETE FROM quick_ideas WHERE id = :id")
    suspend fun deleteQuickIdeaById(id: Int)


    // --- Content Planner Query ---
    @Query("SELECT * FROM content_items ORDER BY publishDate ASC, id DESC")
    fun getAllContentItems(): Flow<List<ContentItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContentItem(contentItem: ContentItem)

    @Delete
    suspend fun deleteContentItem(contentItem: ContentItem)

    @Query("DELETE FROM content_items WHERE id = :id")
    suspend fun deleteContentItemById(id: Int)


    // --- Habit Tracker Query ---
    @Query("SELECT * FROM habits ORDER BY id DESC")
    fun getAllHabits(): Flow<List<Habit>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: Habit)

    @Delete
    suspend fun deleteHabit(habit: Habit)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: Int)


    // --- Goals System Query ---
    @Query("SELECT * FROM goals ORDER BY targetDate ASC, id DESC")
    fun getAllGoals(): Flow<List<Goal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: Goal)

    @Delete
    suspend fun deleteGoal(goal: Goal)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoalById(id: Int)


    // --- Notes Query ---
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, timestamp DESC")
    fun getAllNotes(): Flow<List<Note>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: Note)

    @Delete
    suspend fun deleteNote(note: Note)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: Int)
}

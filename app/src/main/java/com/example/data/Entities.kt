package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val priority: String, // "عالية", "متوسطة", "منخفضة"
    val dueDate: String, // "yyyy-MM-dd"
    val dueTime: String = "",
    val category: String, // "العمل", "الشخصي", "الصحة", "الدراسة"
    val isCompleted: Boolean = false,
    val isRecurring: Boolean = false,
    val recurrenceInterval: String = "", // "يومي", "أسبوعي"
    val projectId: Int? = null
)

@Entity(tableName = "projects")
data class Project(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val startDate: String,
    val endDate: String,
    val isArchived: Boolean = false,
    val notes: String = ""
)

@Entity(tableName = "quick_ideas")
data class QuickIdea(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val category: String, // "مشروع", "محتوى", "عمل", "عام"
    val tags: String = "", // comma-separated
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "content_items")
data class ContentItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val platform: String, // "إنستغرام", "يوتيوب", "تيك توك", "فيسبوك", "أخرى"
    val status: String, // "فكرة", "قيد الكتابة", "قيد التصميم", "جاهز للنشر", "تم النشر"
    val publishDate: String,
    val notes: String = ""
)

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val streak: Int = 0,
    val lastCompletedDate: String = "", // "yyyy-MM-dd"
    val isCompletedToday: Boolean = false,
    val frequency: String = "يومي", // "يومي", "أسبوعي"
    val history: String = "" // comma-separated completed dates
)

@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val timeframe: String, // "يومي", "أسبوعي", "شهري", "سنوي"
    val targetDate: String,
    val progress: Float = 0f, // 0.0 to 1.0
    val indicators: String = ""
)

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val category: String = "عام",
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.*
import com.example.ui.theme.MyApplicationTheme
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                // Force RTL (Arabic Layout)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MainScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: LifeOSViewModel = viewModel()) {
    val context = LocalContext.current
    
    // Observers from ViewModel Room flows
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val quickIdeas by viewModel.quickIdeas.collectAsStateWithLifecycle()
    val contentItems by viewModel.contentItems.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()

    // Notification listener
    val notificationStr = viewModel.appNotification
    LaunchedEffect(notificationStr) {
        if (notificationStr != null) {
            Toast.makeText(context, notificationStr, Toast.LENGTH_LONG).show()
            viewModel.dismissNotification()
        }
    }

    // Modal Trigger: Backup & Restore
    var isBackupRestoreOpen by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(
                            text = "LifeOS", 
                            fontWeight = FontWeight.Bold, 
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "نظام إدارة الحياة والإنتاجية الشخصي", 
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { isBackupRestoreOpen = true },
                        modifier = Modifier.testTag("backup_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "النسخ الاحتياطي والضبط"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                listOf(
                    NavigationItem("DASHBOARD", "الرئيسية", Icons.Default.Home),
                    NavigationItem("TASKS", "المهام", Icons.Default.CheckCircle),
                    NavigationItem("HABITS", "العادات", Icons.Default.Star),
                    NavigationItem("NOTES", "الملاحظات", Icons.Default.List),
                    NavigationItem("MORE", "المزيد", Icons.Default.Menu)
                ).forEach { item ->
                    val isSelected = if (item.route == "MORE") {
                        viewModel.activeTab !in listOf("DASHBOARD", "TASKS", "HABITS", "NOTES")
                    } else {
                        viewModel.activeTab == item.route
                    }

                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            if (item.route != "MORE") {
                                viewModel.activeTab = item.route
                            } else {
                                // Default redirect in more is Projects screen
                                if (viewModel.activeTab in listOf("DASHBOARD", "TASKS", "HABITS", "NOTES")) {
                                    viewModel.activeTab = "PROJECTS"
                                }
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.tertiary,
                            selectedTextColor = MaterialTheme.colorScheme.tertiary,
                            unselectedIconColor = MaterialTheme.colorScheme.secondary,
                            unselectedTextColor = MaterialTheme.colorScheme.secondary,
                            indicatorColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)
                        ),
                        modifier = Modifier.testTag("nav_tab_${item.route.lowercase()}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            AnimatedContent(
                targetState = viewModel.activeTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                },
                label = "ScreenTransition"
            ) { targetRoute ->
                when (targetRoute) {
                    "DASHBOARD" -> DashboardScreen(viewModel, tasks, projects, habits, goals)
                    "TASKS" -> TasksScreen(viewModel, tasks, projects)
                    "HABITS" -> HabitsScreen(viewModel, habits)
                    "NOTES" -> NotesScreen(viewModel, notes)
                    // Expanded Screen Tabs (Accessed via subnavigation or secondary UI)
                    "PROJECTS" -> ProjectsScreen(viewModel, projects, tasks)
                    "IDEAS" -> IdeasScreen(viewModel, quickIdeas)
                    "CONTENT" -> ContentScreen(viewModel, contentItems)
                    "GOALS" -> GoalsScreen(viewModel, goals)
                    "CALENDAR" -> CalendarScreen(viewModel, tasks, habits, contentItems)
                    "ANALYTICS" -> AnalyticsScreen(tasks, projects, habits, goals, notes)
                    else -> ProjectsScreen(viewModel, projects, tasks) // Fallback for more
                }
            }

            // Quick Floating sub-navigation for "More" sections when inside any of them
            if (viewModel.activeTab !in listOf("DASHBOARD", "TASKS", "HABITS", "NOTES")) {
                MoreMenuHeader(
                    currentTab = viewModel.activeTab,
                    onTabSelected = { viewModel.activeTab = it }
                )
            }
        }
    }

    // Backup & Restore Dialog
    if (isBackupRestoreOpen) {
        BackupRestoreDialog(
            viewModel = viewModel,
            onDismiss = { isBackupRestoreOpen = false }
        )
    }
}

data class NavigationItem(val route: String, val label: String, val icon: ImageVector)

// ====================================================================================
// 1. DASHBOARD SCREEN (لوحة التحكم)
// ====================================================================================
@Composable
fun DashboardScreen(
    viewModel: LifeOSViewModel,
    tasks: List<Task>,
    projects: List<Project>,
    habits: List<Habit>,
    goals: List<Goal>
) {
    val scrollState = rememberScrollState()
    val todayStr = viewModel.getTodayDateString()
    
    // Calculated statistics
    val todayTasks = tasks.filter { it.dueDate == todayStr }
    val completedTodayTasksCount = todayTasks.count { it.isCompleted }
    val totalTodayTasksCount = todayTasks.size
    
    val activeProjectsCount = projects.count { !it.isArchived }
    val completedHabitsToday = habits.count { it.isCompletedToday }
    val totalHabitsCount = habits.size

    val activeGoalsCount = goals.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcoming Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "أهلاً بك في نظام LifeOS 👋",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                val sdfArabic = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("ar"))
                Text(
                    text = sdfArabic.format(Date()),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "«الإنتاجية ليست القيام بكل شيء، بل القيام بالشيء الصحيح.»",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // Statistics Summary Grid
        Text("ملخص إنجازاتك اليوم", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatBox(
                title = "مهام اليوم",
                value = "$completedTodayTasksCount/$totalTodayTasksCount",
                modifier = Modifier.weight(1f)
            )
            StatBox(
                title = "العادات المكتملة",
                value = "$completedHabitsToday/$totalHabitsCount",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatBox(
                title = "مشاريع نشطة",
                value = "$activeProjectsCount",
                modifier = Modifier.weight(1f)
            )
            StatBox(
                title = "مجموع الأهداف",
                value = "$activeGoalsCount",
                modifier = Modifier.weight(1f)
            )
        }

        // Shortcut Quick Add Row
        Text("إضافة سريعة", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickAddBtn(label = "مهمة جديدة", icon = Icons.Default.AddCircle, modifier = Modifier.weight(1f)) {
                viewModel.activeTab = "TASKS"
                viewModel.isAddingTask = true
            }
            QuickAddBtn(label = "عادة جديدة", icon = Icons.Default.Star, modifier = Modifier.weight(1f)) {
                viewModel.activeTab = "HABITS"
                viewModel.isAddingHabit = true
            }
            QuickAddBtn(label = "ملاحظة", icon = Icons.Default.Create, modifier = Modifier.weight(1f)) {
                viewModel.activeTab = "NOTES"
                viewModel.isAddingNote = true
            }
        }

        // Today's Pending Tasks Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("المهام المستحقة اليوم", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = { viewModel.activeTab = "TASKS" }) {
                Text("شاهد الكل", fontSize = 12.sp, color = MaterialTheme.colorScheme.tertiary)
            }
        }

        if (todayTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "لا توجد مهام مستحقة اليوم. يومك منظم! 🍀",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        } else {
            todayTasks.take(4).forEach { task ->
                TaskMinimalRow(task = task, onCheckedChange = { viewModel.toggleTaskCompletion(task) })
            }
        }

        // Active Projects Overview
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("المشاريع النشطة", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = { viewModel.activeTab = "PROJECTS" }) {
                Text("شاهد الكل", fontSize = 12.sp, color = MaterialTheme.colorScheme.tertiary)
            }
        }

        val activeProj = projects.filter { !it.isArchived }
        if (activeProj.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "لا توجد مشاريع نشطة حالياً. ابدأ مشروعك القادم!",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        } else {
            activeProj.take(2).forEach { project ->
                val projectTasks = tasks.filter { it.projectId == project.id }
                val progress = if (projectTasks.isEmpty()) 0f else {
                    projectTasks.count { it.isCompleted }.toFloat() / projectTasks.size
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(project.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("${(progress * 100).toInt()}% مكتمل", fontSize = 12.sp, color = MaterialTheme.colorScheme.tertiary)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.tertiary,
                            trackColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatBox(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(title, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun QuickAddBtn(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(45.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
    }
}

@Composable
fun TaskMinimalRow(task: Task, onCheckedChange: (Boolean) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag("task_checkbox_${task.id}")
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = task.title,
                fontSize = 13.sp,
                color = if (task.isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


// ====================================================================================
// 2. TASKS SCREEN (المهام)
// ====================================================================================
@Composable
fun TasksScreen(viewModel: LifeOSViewModel, tasks: List<Task>, projects: List<Project>) {
    var title by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("متوسطة") }
    var category by remember { mutableStateOf("عام") }
    var dueDate by remember { mutableStateOf(viewModel.getTodayDateString()) }
    var dueTime by remember { mutableStateOf("") }
    var isRecurring by remember { mutableStateOf(false) }
    var recurrenceInterval by remember { mutableStateOf("يومي") }
    var associatedProjectId by remember { mutableStateOf<Int?>(null) }

    val filteredTasks = tasks.filter { task ->
        val matchesSearch = task.title.contains(viewModel.taskSearchQuery, ignoreCase = true)
        val matchesCategory = viewModel.selectedTaskCategoryFilter == "الكل" || task.category == viewModel.selectedTaskCategoryFilter
        val matchesPriority = viewModel.selectedTaskPriorityFilter == "الكل" || task.priority == viewModel.selectedTaskPriorityFilter
        matchesSearch && matchesCategory && matchesPriority
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.isAddingTask = true },
                containerColor = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.testTag("add_task_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "مهمة جديدة")
            }
        }
    ) { p ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(p)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("مهامي اليومية", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Badge(containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)) {
                    Text("${tasks.count { !it.isCompleted }} متبقية", color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(4.dp))
                }
            }

            // Search Filter Row
            OutlinedTextField(
                value = viewModel.taskSearchQuery,
                onValueChange = { viewModel.taskSearchQuery = it },
                placeholder = { Text("ابحث في المهام...", fontSize = 13.sp) },
                prefix = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_search_field"),
                shape = RoundedCornerShape(10.dp)
            )

            // Category Horizontal Filters
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("الكل", "العمل", "الشخصي", "الصحة", "الدراسة", "عام").forEach { cat ->
                    FilterChip(
                        selected = viewModel.selectedTaskCategoryFilter == cat,
                        onClick = { viewModel.selectedTaskCategoryFilter = cat },
                        label = { Text(cat, fontSize = 12.sp) }
                    )
                }
            }

            if (filteredTasks.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("لا توجد مهام مطابقة للبحث", color = MaterialTheme.colorScheme.secondary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredTasks, key = { it.id }) { task ->
                        TaskRow(
                            task = task,
                            onToggle = { viewModel.toggleTaskCompletion(task) },
                            onDelete = { viewModel.deleteTask(task) },
                            onEdit = {
                                viewModel.editingTask = task
                                title = task.title
                                priority = task.priority
                                category = task.category
                                dueDate = task.dueDate
                                dueTime = task.dueTime
                                isRecurring = task.isRecurring
                                recurrenceInterval = task.recurrenceInterval
                                associatedProjectId = task.projectId
                            }
                        )
                    }
                }
            }
        }
    }

    // Add / Edit Task Dialog
    if (viewModel.isAddingTask || viewModel.editingTask != null) {
        val isEdit = viewModel.editingTask != null
        Dialog(onDismissRequest = {
            viewModel.isAddingTask = false
            viewModel.editingTask = null
        }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        if (isEdit) "تعديل المهمة" else "مهمة جديدة",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("عنوان المهمة") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_title_input"),
                        singleLine = true
                    )

                    // Priority selection
                    Text("الأولوية", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("منخفضة", "متوسطة", "عالية").forEach { p ->
                            Button(
                                onClick = { priority = p },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (priority == p) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(p, fontSize = 11.sp, color = if (priority == p) Color.White else MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    // Category Selection
                    Text("التصنيف", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("عام", "العمل", "الشخصي", "الصحة", "الدراسة").forEach { cat ->
                            Button(
                                onClick = { category = cat },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (category == cat) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.height(35.dp)
                            ) {
                                Text(cat, fontSize = 11.sp, color = if (category == cat) Color.White else MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    // Due Date
                    OutlinedTextField(
                        value = dueDate,
                        onValueChange = { dueDate = it },
                        label = { Text("التاريخ (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    // Due Time
                    OutlinedTextField(
                        value = dueTime,
                        onValueChange = { dueTime = it },
                        label = { Text("الوقت (اختياري، مثلاً 10:00)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    // Project association
                    Text("ربط بمشروع", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { associatedProjectId = null },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (associatedProjectId == null) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Text("بدون مشروع", fontSize = 10.sp, color = if (associatedProjectId == null) Color.White else MaterialTheme.colorScheme.primary)
                        }
                        projects.forEach { proj ->
                            Button(
                                onClick = { associatedProjectId = proj.id },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (associatedProjectId == proj.id) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Text(proj.title, fontSize = 10.sp, color = if (associatedProjectId == proj.id) Color.White else MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    // Recurrence Interval
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = isRecurring, onCheckedChange = { isRecurring = it })
                        Text("مهمة متكررة", fontSize = 13.sp)
                    }

                    if (isRecurring) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("يومي", "أسبوعي").forEach { interval ->
                                Button(
                                    onClick = { recurrenceInterval = interval },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (recurrenceInterval == interval) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(interval, fontSize = 11.sp, color = if (recurrenceInterval == interval) Color.White else MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    // Save Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (title.isNotEmpty()) {
                                    viewModel.saveTask(
                                        title = title,
                                        priority = priority,
                                        dueDate = dueDate,
                                        dueTime = dueTime,
                                        category = category,
                                        isRecurring = isRecurring,
                                        recurrenceInterval = recurrenceInterval,
                                        projectId = associatedProjectId,
                                        id = if (isEdit) viewModel.editingTask!!.id else 0
                                    )
                                    // Reset & Dismiss
                                    title = ""
                                    priority = "متوسطة"
                                    category = "عام"
                                    dueDate = viewModel.getTodayDateString()
                                    dueTime = ""
                                    isRecurring = false
                                    recurrenceInterval = "يومي"
                                    associatedProjectId = null
                                    viewModel.isAddingTask = false
                                    viewModel.editingTask = null
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_task_button")
                        ) {
                            Text("حفظ")
                        }
                        TextButton(
                            onClick = {
                                title = ""
                                viewModel.isAddingTask = false
                                viewModel.editingTask = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("إلغاء")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TaskRow(task: Task, onToggle: () -> Unit, onDelete: () -> Unit, onEdit: () -> Unit) {
    val context = LocalContext.current
    val priorityColor = when (task.priority) {
        "عالية" -> Color(0xFFEF4444)
        "متوسطة" -> Color(0xFFF59E0B)
        else -> Color(0xFF3B82F6)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_item_${task.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, priorityColor.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggle() },
                modifier = Modifier.testTag("task_checkbox_ui_${task.id}")
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (task.isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    style = if (task.isCompleted) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(task.dueDate + if (task.dueTime.isNotEmpty()) " @ ${task.dueTime}" else "", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                    Badge(containerColor = MaterialTheme.colorScheme.outlineVariant) {
                        Text(task.category, fontSize = 9.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(2.dp))
                    }
                    if (task.isRecurring) {
                        Badge(containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)) {
                            Text("🔁 ${task.recurrenceInterval}", fontSize = 9.sp, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(2.dp))
                        }
                    }
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
            }
        }
    }
}


// ====================================================================================
// 3. HABITS SCREEN (العادات)
// ====================================================================================
@Composable
fun HabitsScreen(viewModel: LifeOSViewModel, habits: List<Habit>) {
    var title by remember { mutableStateOf("") }
    var frequency by remember { mutableStateOf("يومي") }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.isAddingHabit = true },
                containerColor = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.testTag("add_habit_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "عادة جديدة")
            }
        }
    ) { p ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(p)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("متبع العادات والالتزام", fontSize = 20.sp, fontWeight = FontWeight.Bold)

            if (habits.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("ابدأ بإضافة عادة جديدة اليوم لبناء روتين ناجح! 🌱", color = MaterialTheme.colorScheme.secondary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(habits) { habit ->
                        HabitCard(
                            habit = habit,
                            onToggle = { viewModel.toggleHabitCompletion(habit) },
                            onDelete = { viewModel.deleteHabit(habit) }
                        )
                    }
                }
            }
        }
    }

    if (viewModel.isAddingHabit) {
        Dialog(onDismissRequest = { viewModel.isAddingHabit = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("إضافة عادة جديدة", fontSize = 18.sp, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("مثلاً: قراءة، رياضة، حفظ القرآن، شرب الماء") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("habit_title_input")
                    )

                    Text("التكرار", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("يومي", "أسبوعي").forEach { f ->
                            Button(
                                onClick = { frequency = f },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (frequency == f) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(f, color = if (frequency == f) Color.White else MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (title.isNotEmpty()) {
                                    viewModel.saveHabit(title, frequency)
                                    title = ""
                                    viewModel.isAddingHabit = false
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_habit_button")
                        ) {
                            Text("إضافة")
                        }
                        TextButton(
                            onClick = { viewModel.isAddingHabit = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("إلغاء")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HabitCard(habit: Habit, onToggle: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_item_${habit.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (habit.isCompletedToday) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, if (habit.isCompletedToday) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        color = if (habit.isCompletedToday) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = if (habit.isCompletedToday) Color.White else MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(habit.title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("${habit.frequency}", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                    Text("🔥 السلسلة الحالية: ${habit.streak} أيام", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "حذف العادة", tint = Color(0xFFEF4444).copy(alpha = 0.8f))
            }
        }
    }
}


// ====================================================================================
// 4. NOTES SCREEN (الملاحظات)
// ====================================================================================
@Composable
fun NotesScreen(viewModel: LifeOSViewModel, notes: List<Note>) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("عام") }

    val filteredNotes = notes.filter { note ->
        val matchesSearch = note.title.contains(viewModel.noteSearchQuery, ignoreCase = true) || note.content.contains(viewModel.noteSearchQuery, ignoreCase = true)
        val matchesCategory = viewModel.selectedNoteCategoryFilter == "الكل" || note.category == viewModel.selectedNoteCategoryFilter
        matchesSearch && matchesCategory
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.isAddingNote = true },
                containerColor = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.testTag("add_note_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "ملاحظة جديدة")
            }
        }
    ) { p ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(p)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("مفكرة الأفكار والملاحظات", fontSize = 20.sp, fontWeight = FontWeight.Bold)

            // Search and categories filter
            OutlinedTextField(
                value = viewModel.noteSearchQuery,
                onValueChange = { viewModel.noteSearchQuery = it },
                placeholder = { Text("بحث في الملاحظات...", fontSize = 13.sp) },
                prefix = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("الكل", "عام", "عمل", "دراسة", "شخصي").forEach { cat ->
                    FilterChip(
                        selected = viewModel.selectedNoteCategoryFilter == cat,
                        onClick = { viewModel.selectedNoteCategoryFilter = cat },
                        label = { Text(cat) }
                    )
                }
            }

            if (filteredNotes.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("لا توجد ملاحظات مضافة", color = MaterialTheme.colorScheme.secondary)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredNotes) { note ->
                        NoteCard(
                            note = note,
                            onPinToggle = { viewModel.toggleNotePin(note) },
                            onDelete = { viewModel.deleteNote(note) },
                            onEdit = {
                                viewModel.editingNote = note
                                title = note.title
                                content = note.content
                                category = note.category
                            }
                        )
                    }
                }
            }
        }
    }

    if (viewModel.isAddingNote || viewModel.editingNote != null) {
        val isEdit = viewModel.editingNote != null
        Dialog(onDismissRequest = {
            viewModel.isAddingNote = false
            viewModel.editingNote = null
        }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(if (isEdit) "تعديل الملاحظة" else "ملاحظة جديدة", fontSize = 18.sp, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("أدخل عنوان الملاحظة") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_title_input")
                    )

                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("المحتوى...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        maxLines = 10
                    )

                    Text("التصنيف", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("عام", "عمل", "دراسة", "شخصي").forEach { cat ->
                            Button(
                                onClick = { category = cat },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (category == cat) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Text(cat, fontSize = 11.sp, color = if (category == cat) Color.White else MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (title.isNotEmpty()) {
                                    viewModel.saveNote(
                                        title = title,
                                        content = content,
                                        category = category,
                                        isPinned = if (isEdit) viewModel.editingNote!!.isPinned else false,
                                        isArchived = if (isEdit) viewModel.editingNote!!.isArchived else false,
                                        id = if (isEdit) viewModel.editingNote!!.id else 0
                                    )
                                    title = ""
                                    content = ""
                                    category = "عام"
                                    viewModel.isAddingNote = false
                                    viewModel.editingNote = null
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_note_button")
                        ) {
                            Text("حفظ")
                        }
                        TextButton(
                            onClick = {
                                title = ""
                                content = ""
                                viewModel.isAddingNote = false
                                viewModel.editingNote = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("إلغاء")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NoteCard(note: Note, onPinToggle: () -> Unit, onDelete: () -> Unit, onEdit: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
            .testTag("note_item_${note.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (note.isPinned) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Badge(containerColor = MaterialTheme.colorScheme.outlineVariant) {
                    Text(note.category, fontSize = 9.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(2.dp))
                }
                Row {
                    IconButton(onClick = onPinToggle, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "تثبيت والملاحظة",
                            tint = if (note.isPinned) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "حذف الملاحظة",
                            tint = Color(0xFFEF4444).copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(note.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(4.dp))
            Text(note.content, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
    }
}


// ====================================================================================
// 5. PROJECTS SCREEN (المشاريع)
// ====================================================================================
@Composable
fun ProjectsScreen(viewModel: LifeOSViewModel, projects: List<Project>, tasks: List<Task>) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf(viewModel.getTodayDateString()) }
    var endDate by remember { mutableStateOf("") }
    var notesStr by remember { mutableStateOf("") }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.isAddingProject = true },
                containerColor = MaterialTheme.colorScheme.tertiary
            ) {
                Icon(Icons.Default.Add, contentDescription = "مشروع جديد")
            }
        }
    ) { p ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(p)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("المشاريع وخطط العمل", fontSize = 20.sp, fontWeight = FontWeight.Bold)

            val activeProj = projects.filter { !it.isArchived }
            if (activeProj.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("لا توجد مشاريع مضافة حالياً. أنشئ مشروعاً الآن!", color = MaterialTheme.colorScheme.secondary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(activeProj) { project ->
                        val projectTasks = tasks.filter { it.projectId == project.id }
                        val completedCount = projectTasks.count { it.isCompleted }
                        val totalCount = projectTasks.size
                        val progress = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount

                        Card(
                            modifier = Modifier.fillMaxWidth().testTag("project_item_${project.id}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(project.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                                    IconButton(onClick = { viewModel.deleteProject(project) }) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF4444).copy(alpha = 0.8f))
                                    }
                                }
                                Text(project.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("الأهداف الفرعية: $completedCount/$totalCount", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                    Text("${(progress * 100).toInt()}% مكتمل", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                                    color = MaterialTheme.colorScheme.tertiary,
                                    trackColor = MaterialTheme.colorScheme.outlineVariant
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("البداية: ${project.startDate}", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                                    Text("النهاية التقديرية: ${project.endDate}", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                                }
                                
                                if (project.notes.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
                                    ) {
                                        Text(
                                            text = "ملاحظات المشروع: ${project.notes}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (viewModel.isAddingProject) {
        Dialog(onDismissRequest = { viewModel.isAddingProject = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("إنشاء مشروع جديد", fontSize = 18.sp, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("اسم المشروع (مثلاً: تعلم تطوير الأندرويد)") },
                        modifier = Modifier.fillMaxWidth().testTag("project_title_input")
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("الوصف أو تفاصيل المشروع") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = { Text("تاريخ البداية (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        label = { Text("التاريخ المستهدف للإكمال") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = notesStr,
                        onValueChange = { notesStr = it },
                        label = { Text("ملاحظات وهيكل الخطة (يمكن كتابة تفاصيل هنا)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (title.isNotEmpty()) {
                                    viewModel.saveProject(
                                        title = title,
                                        description = description,
                                        startDate = startDate,
                                        endDate = endDate,
                                        notes = notesStr
                                    )
                                    title = ""
                                    description = ""
                                    startDate = viewModel.getTodayDateString()
                                    endDate = ""
                                    notesStr = ""
                                    viewModel.isAddingProject = false
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("save_project_button")
                        ) {
                            Text("إنشاء")
                        }
                        TextButton(
                            onClick = { viewModel.isAddingProject = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("إلغاء")
                        }
                    }
                }
            }
        }
    }
}


// ====================================================================================
// 6. QUICK IDEAS (Idea Vault) SCREEN (الأفكار السريعة)
// ====================================================================================
@Composable
fun IdeasScreen(viewModel: LifeOSViewModel, ideas: List<QuickIdea>) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("عام") }
    var tags by remember { mutableStateOf("") }

    val filteredIdeas = ideas.filter { idea ->
        val matchesSearch = idea.title.contains(viewModel.ideaSearchQuery, ignoreCase = true) || idea.description.contains(viewModel.ideaSearchQuery, ignoreCase = true)
        val matchesCategory = viewModel.selectedIdeaCategoryFilter == "الكل" || idea.category == viewModel.selectedIdeaCategoryFilter
        matchesSearch && matchesCategory
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.isAddingIdea = true },
                containerColor = MaterialTheme.colorScheme.tertiary
            ) {
                Icon(Icons.Default.Add, contentDescription = "حفظ فكرة")
            }
        }
    ) { p ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(p)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("صندوق الأفكار السريعة - Idea Vault 💡", fontSize = 20.sp, fontWeight = FontWeight.Bold)

            OutlinedTextField(
                value = viewModel.ideaSearchQuery,
                onValueChange = { viewModel.ideaSearchQuery = it },
                placeholder = { Text("ابحث في خزنة الأفكار...", fontSize = 13.sp) },
                prefix = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("الكل", "مشروع", "محتوى", "عمل", "عام").forEach { cat ->
                    FilterChip(
                        selected = viewModel.selectedIdeaCategoryFilter == cat,
                        onClick = { viewModel.selectedIdeaCategoryFilter = cat },
                        label = { Text(cat) }
                    )
                }
            }

            if (filteredIdeas.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("لا توجد أفكار مؤرشفة", color = MaterialTheme.colorScheme.secondary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredIdeas) { idea ->
                        Card(
                            modifier = Modifier.fillMaxWidth().testTag("idea_item_${idea.id}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(idea.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    IconButton(onClick = { viewModel.deleteQuickIdea(idea) }) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF4444).copy(alpha = 0.8f))
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(idea.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Badge(containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)) {
                                        Text(idea.category, fontSize = 9.sp, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(2.dp))
                                    }
                                    if (idea.tags.isNotEmpty()) {
                                        idea.tags.split(",").forEach { tag ->
                                            Badge {
                                                Text("#$tag", fontSize = 9.sp, modifier = Modifier.padding(2.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (viewModel.isAddingIdea) {
        Dialog(onDismissRequest = { viewModel.isAddingIdea = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("حفظ فكرة سريعة 💡", fontSize = 18.sp, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("عنوان الفكرة") },
                        modifier = Modifier.fillMaxWidth().testTag("idea_title_input")
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("اكتب الوصف أو تفاصيل الفكرة بالتفصيل") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("فئة الفكرة", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("عام", "مشروع", "محتوى", "عمل").forEach { cat ->
                            Button(
                                onClick = { category = cat },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (category == cat) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Text(cat, fontSize = 10.sp, color = if (category == cat) Color.White else MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = { Text("وسوم Tags (مفصولة بفاصلة، مثلاً: برمجة, فكرة_مقطع)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (title.isNotEmpty()) {
                                    viewModel.saveQuickIdea(title, description, category, tags)
                                    title = ""
                                    description = ""
                                    category = "عام"
                                    tags = ""
                                    viewModel.isAddingIdea = false
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("save_idea_button")
                        ) {
                            Text("حفظ")
                        }
                        TextButton(
                            onClick = { viewModel.isAddingIdea = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("إلغاء")
                        }
                    }
                }
            }
        }
    }
}


// ====================================================================================
// 7. CONTENT PLANNER SCREEN (صناعة المحتوى)
// ====================================================================================
@Composable
fun ContentScreen(viewModel: LifeOSViewModel, contents: List<ContentItem>) {
    var title by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf("يوتيوب") }
    var status by remember { mutableStateOf("فكرة") }
    var publishDate by remember { mutableStateOf(viewModel.getTodayDateString()) }
    var notes by remember { mutableStateOf("") }

    val filtered = contents.filter {
        val matchesPlatform = viewModel.selectedContentPlatformFilter == "الكل" || it.platform == viewModel.selectedContentPlatformFilter
        val matchesStatus = viewModel.selectedContentStatusFilter == "الكل" || it.status == viewModel.selectedContentStatusFilter
        matchesPlatform && matchesStatus
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.isAddingContent = true },
                containerColor = MaterialTheme.colorScheme.tertiary
            ) {
                Icon(Icons.Default.Add, contentDescription = "فكرة محتوى")
            }
        }
    ) { p ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(p)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("مخطط صناعة المحتوى - Content Planner 🎬", fontSize = 20.sp, fontWeight = FontWeight.Bold)

            // Platform Filters
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("الكل", "إنستغرام", "يوتيوب", "تيك توك", "فيسبوك", "أخرى").forEach { plat ->
                    FilterChip(
                        selected = viewModel.selectedContentPlatformFilter == plat,
                        onClick = { viewModel.selectedContentPlatformFilter = plat },
                        label = { Text(plat) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("لا توجد أفكار محتوى مضافة حالياً", color = MaterialTheme.colorScheme.secondary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered) { item ->
                        val statusBgColor = when (item.status) {
                            "فكرة" -> Color(0xFF6B7280)
                            "قيد الكتابة" -> Color(0xFF3B82F6)
                            "قيد التصميم" -> Color(0xFFF59E0B)
                            "جاهز للنشر" -> Color(0xFF10B981)
                            else -> Color(0xFF10B981).copy(alpha = 0.5f)
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth().testTag("content_item_${item.id}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    IconButton(onClick = { viewModel.deleteContentItem(item) }) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF4444).copy(alpha = 0.8f))
                                    }
                                }
                                Text("المنصة: ${item.platform}", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Badge(containerColor = statusBgColor) {
                                        Text(item.status, color = Color.White, modifier = Modifier.padding(4.dp), fontSize = 10.sp)
                                    }
                                    Text("تاريخ النشر: ${item.publishDate}", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                                }
                                if (item.notes.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("ملاحظات: ${item.notes}", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (viewModel.isAddingContent) {
        Dialog(onDismissRequest = { viewModel.isAddingContent = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("تخطيط محتوى جديد 🎬", fontSize = 18.sp, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("لوحة فكرة المحتوى (العنوان)") },
                        modifier = Modifier.fillMaxWidth().testTag("content_title_input")
                    )

                    Text("المنصة المستهدفة", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("يوتيوب", "إنستغرام", "تيك توك", "فيسبوك", "أخرى").forEach { plat ->
                            Button(
                                onClick = { platform = plat },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (platform == plat) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Text(plat, fontSize = 11.sp, color = if (platform == plat) Color.White else MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    Text("حالة المحتوى الحالية", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("فكرة", "قيد الكتابة", "قيد التصميم", "جاهز للنشر", "تم النشر").forEach { stat ->
                            Button(
                                onClick = { status = stat },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (status == stat) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Text(stat, fontSize = 11.sp, color = if (status == stat) Color.White else MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = publishDate,
                        onValueChange = { publishDate = it },
                        label = { Text("الموعد المستهدف للنشر (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("كتابة السكربت أو الملاحظات...") },
                        modifier = Modifier.fillMaxWidth().height(100.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (title.isNotEmpty()) {
                                    viewModel.saveContentItem(title, platform, status, publishDate, notes)
                                    title = ""
                                    notes = ""
                                    viewModel.isAddingContent = false
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("save_content_button")
                        ) {
                            Text("حفظ")
                        }
                        TextButton(
                            onClick = { viewModel.isAddingContent = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("إلغاء")
                        }
                    }
                }
            }
        }
    }
}


// ====================================================================================
// 8. GOALS SYSTEM SCREEN (الأهداف)
// ====================================================================================
@Composable
fun GoalsScreen(viewModel: LifeOSViewModel, goals: List<Goal>) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var timeframe by remember { mutableStateOf("يومي") }
    var targetDate by remember { mutableStateOf(viewModel.getTodayDateString()) }
    var progressSlider by remember { mutableStateOf(0f) }
    var indicators by remember { mutableStateOf("") }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.isAddingGoal = true },
                containerColor = MaterialTheme.colorScheme.tertiary
            ) {
                Icon(Icons.Default.Add, contentDescription = "هدف جديد")
            }
        }
    ) { p ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(p)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("نظام لوحة الأهداف الاستراتيجية", fontSize = 20.sp, fontWeight = FontWeight.Bold)

            if (goals.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("لا توجد أهداف مضافة. حدد أهدافاً لتطوير حياتك!", color = MaterialTheme.colorScheme.secondary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(goals) { goal ->
                        Card(
                            modifier = Modifier.fillMaxWidth().testTag("goal_item_${goal.id}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(goal.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    IconButton(onClick = { viewModel.deleteGoal(goal) }) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF4444).copy(alpha = 0.8f))
                                    }
                                }
                                Text("المدى: ${goal.timeframe} | التاريخ المستهدف: ${goal.targetDate}", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(goal.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                                
                                if (goal.indicators.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("مؤشرات التقدم: ${goal.indicators}", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("نسبة التقدم", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                                    Text("${(goal.progress * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { goal.progress },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                    color = MaterialTheme.colorScheme.tertiary,
                                    trackColor = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (viewModel.isAddingGoal) {
        Dialog(onDismissRequest = { viewModel.isAddingGoal = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Text("تحديد هدف جديد", fontSize = 18.sp, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("أدخل الهدف") },
                        modifier = Modifier.fillMaxWidth().testTag("goal_title_input")
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("شرح أو تفاصيل إضافية") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("المدى الزمني للهدف", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("يومي", "أسبوعي", "شهري", "سنوي").forEach { frame ->
                            Button(
                                onClick = { timeframe = frame },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (timeframe == frame) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Text(frame, fontSize = 11.sp, color = if (timeframe == frame) Color.White else MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = targetDate,
                        onValueChange = { targetDate = it },
                        label = { Text("تاريخ الإنجاز المستهدف (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = indicators,
                        onValueChange = { indicators = it },
                        label = { Text("مؤشرات تحقيق الهدف (مثلاً: الانتهاء من 4 فصول في المرجع)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (title.isNotEmpty()) {
                                    viewModel.saveGoal(title, description, timeframe, targetDate, progressSlider, indicators)
                                    title = ""
                                    description = ""
                                    indicators = ""
                                    viewModel.isAddingGoal = false
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("save_goal_button")
                        ) {
                            Text("حفظ")
                        }
                        TextButton(
                            onClick = { viewModel.isAddingGoal = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("إلغاء")
                        }
                    }
                }
            }
        }
    }
}


// ====================================================================================
// 9. CALENDAR SCREEN (التقويم المدمج)
// ====================================================================================
@Composable
fun CalendarScreen(
    viewModel: LifeOSViewModel,
    tasks: List<Task>,
    habits: List<Habit>,
    contentItems: List<ContentItem>
) {
    val scrollState = rememberScrollState()
    
    // Calculate the interactive 6-day week grid centered from yesterday to 4 days forward
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
    val dayNames = listOf("الأحد", "الأثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")

    val calendarDays = remember {
        val list = mutableListOf<String>()
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1) // Start from yesterday
        for (i in 0..6) {
            list.add(sdf.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        list
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("التقويم وجدول اليوم", fontSize = 20.sp, fontWeight = FontWeight.Bold)

        // Week Horizontal List
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            calendarDays.forEach { dateStr ->
                val isSelected = dateStr == viewModel.calendarSelectedDate
                val dateObj = sdf.parse(dateStr) ?: Date()
                val cal = Calendar.getInstance().apply { time = dateObj }
                val dayNameShort = dayNames[cal.get(Calendar.DAY_OF_WEEK) - 1].substring(0, 3)
                val dayNum = cal.get(Calendar.DAY_OF_MONTH).toString()

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.calendarSelectedDate = dateStr },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(dayNameShort, fontSize = 11.sp, color = if (isSelected) Color.White else MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(dayNum, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = if (isSelected) Color.White else MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        Text("المهام المستحقة في ${viewModel.calendarSelectedDate}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        val selectedTasks = tasks.filter { it.dueDate == viewModel.calendarSelectedDate }
        if (selectedTasks.isEmpty()) {
            Text("لا توجد مهام مستحقة في هذا التاريخ", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
        } else {
            selectedTasks.forEach { task ->
                TaskMinimalRow(task = task, onCheckedChange = { viewModel.toggleTaskCompletion(task) })
            }
        }

        Text("المحتوى المجدول للنشر", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        val selectedContent = contentItems.filter { it.publishDate == viewModel.calendarSelectedDate }
        if (selectedContent.isEmpty()) {
            Text("لا يوجد محتوى مجدول للنشر في هذا التاريخ", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
        } else {
            selectedContent.forEach { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(item.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("المنصة: ${item.platform} | الحالة: ${item.status}", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }
}


// ====================================================================================
// 10. ANALYTICS & CHARTS SCREEN (الإحصائيات)
// ====================================================================================
@Composable
fun AnalyticsScreen(
    tasks: List<Task>,
    projects: List<Project>,
    habits: List<Habit>,
    goals: List<Goal>,
    notes: List<Note>
) {
    val scrollState = rememberScrollState()

    val totalTasks = tasks.size
    val completedTasks = tasks.count { it.isCompleted }
    val progressTasksRate = if (totalTasks == 0) 0f else completedTasks.toFloat() / totalTasks

    val totalHabits = habits.size
    val completedHabitsToday = habits.count { it.isCompletedToday }
    val habitComplianceRate = if (totalHabits == 0) 0f else completedHabitsToday.toFloat() / totalHabits

    val activeProjCount = projects.count { !it.isArchived }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("الإحصائيات ولوحة الإنجاز", fontSize = 20.sp, fontWeight = FontWeight.Bold)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("معدل إنجاز المهام الكلي", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("$completedTasks من أصل $totalTasks مكتملة", fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                    Text("${(progressTasksRate * 100).toInt()}%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progressTasksRate },
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                    color = MaterialTheme.colorScheme.tertiary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("معدل الالتزام بالعادات اليومي", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("$completedHabitsToday من أصل $totalHabits عادة", fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                    Text("${(habitComplianceRate * 100).toInt()}%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { habitComplianceRate },
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                    color = MaterialTheme.colorScheme.tertiary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }

        // Custom drawn Canvas representation of the Analytics categories
        Card(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("توزيع نشاطك حسب الفئة", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(16.dp))

                val maxCount = maxOf(tasks.size, projects.size, habits.size, goals.size, notes.size, 1)

                listOf(
                    Pair("المهام", tasks.size),
                    Pair("المشاريع", projects.size),
                    Pair("العادات", habits.size),
                    Pair("الأهداف", goals.size),
                    Pair("الملاحظات", notes.size)
                ).forEach { item ->
                    val progressWidth = item.second.toFloat() / maxCount
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.first, fontSize = 11.sp, modifier = Modifier.width(60.dp), fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progressWidth)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.tertiary,
                                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
                                            )
                                        )
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(item.second.toString(), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}


// ====================================================================================
// DIALOG: BACKUP & RESTORE INTEGRATION
// ====================================================================================
@Composable
fun BackupRestoreDialog(viewModel: LifeOSViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var inputBackupStr by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("النسخ الاحتياطي واستعادة البيانات Offline", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    "يتيح لك التطبيق نسخ كافة بياناتك كرمز نصي يمكنك حفظه في أي مكان واستعادته متى شئت لحماية إنجازاتك بنسبة 100% وبدون إنترنت.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.secondary
                )

                // Export section
                Button(
                    onClick = {
                        val backupCode = viewModel.generateBackupString()
                        if (backupCode.isNotEmpty()) {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("LifeOS Backup", backupCode)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "تم توليد ونسخ الكود الاحتياطي للحافظة! 📋", Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("backup_export_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("نسخ كود البيانات الاحتياطي")
                }

                Divider(modifier = Modifier.padding(vertical = 4.dp))

                // Import section
                Text("استعادة البيانات المنسوخة", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = inputBackupStr,
                    onValueChange = { inputBackupStr = it },
                    placeholder = { Text("ألصق كود النسخة الاحتياطية هنا للبدء...") },
                    modifier = Modifier.fillMaxWidth().height(100.dp).testTag("backup_import_input")
                )

                Button(
                    onClick = {
                        if (inputBackupStr.isNotEmpty()) {
                            val success = viewModel.restoreFromBackupString(inputBackupStr)
                            if (success) {
                                onDismiss()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    modifier = Modifier.fillMaxWidth().testTag("backup_import_button")
                ) {
                    Text("استعادة كامل البيانات الآن")
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("إغلاق والعودة لوحة التحكم")
                }
            }
        }
    }
}


// ====================================================================================
// SECONDARY OVERLAY NAV FOR EXPANDED TABS
// ====================================================================================
@Composable
fun MoreMenuHeader(currentTab: String, onTabSelected: (String) -> Unit) {
    val menuItems = listOf(
        Pair("PROJECTS", "المشاريع"),
        Pair("IDEAS", "الأفكار"),
        Pair("CONTENT", "صناعة المحتوى"),
        Pair("GOALS", "الأهداف"),
        Pair("CALENDAR", "التقويم"),
        Pair("ANALYTICS", "الإحصائيات")
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            menuItems.forEach { item ->
                val isSelected = currentTab == item.first
                Button(
                    onClick = { onTabSelected(item.first) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.height(36.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Text(item.second, fontSize = 11.sp, color = if (isSelected) Color.White else MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

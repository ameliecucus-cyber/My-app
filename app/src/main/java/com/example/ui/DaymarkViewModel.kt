package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.NotificationSoundOption
import com.example.data.NotificationTier
import com.example.data.TaskCategory
import com.example.data.TaskEntity
import com.example.data.TaskFilter
import com.example.data.TaskPriority
import com.example.data.TaskRepository
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.data.UserPreferencesRepository
import com.example.data.VibrationPattern
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class DaymarkUiState(
    val allTasks: List<TaskEntity> = emptyList(),
    val visibleTasks: List<TaskEntity> = emptyList(),
    val selectedFilter: TaskFilter = TaskFilter.ALL,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val activeCount: Int = 0,
    val completedCount: Int = 0,
    val overdueCount: Int = 0,
    val dueTodayCount: Int = 0,
    val completionProgress: Float = 0f,
    val editingTask: TaskEntity? = null,
    val isEditorOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val highlightedTaskId: Long? = null,
    val isLoaded: Boolean = false
)

private data class ViewControls(
    val selectedFilter: TaskFilter = TaskFilter.ALL,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val editingTask: TaskEntity? = null,
    val isEditorOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val highlightedTaskId: Long? = null
)

class DaymarkViewModel(
    private val taskRepository: TaskRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val controls = MutableStateFlow(ViewControls())
    private var lastDeletedTask: TaskEntity? = null

    val uiState: StateFlow<DaymarkUiState> = combine(
        taskRepository.allTasks,
        preferencesRepository.preferences,
        controls
    ) { tasks, prefs, ctrl ->
        val now = System.currentTimeMillis()
        val endOfToday = endOfDayMillis(now)
        val startOfToday = startOfDayMillis(now)

        val activeTasks = tasks.filter { !it.isCompleted }
        val completedTasks = tasks.filter { it.isCompleted }
        val overdueTasks = activeTasks.filter { it.dueAtMillis != null && it.dueAtMillis < now }
        val todayTasks = activeTasks.filter {
            it.dueAtMillis != null && it.dueAtMillis in startOfToday..endOfToday
        }

        val total = tasks.size
        val progress = if (total == 0) 0f else completedTasks.size.toFloat() / total.toFloat()

        val query = ctrl.searchQuery.trim()
        val filtered = tasks.filter { task ->
            val matchesFilter = when (ctrl.selectedFilter) {
                TaskFilter.ALL -> true
                TaskFilter.TODAY -> !task.isCompleted && (
                    task.dueAtMillis == null || task.dueAtMillis <= endOfToday
                )
                TaskFilter.UPCOMING -> !task.isCompleted &&
                    task.dueAtMillis != null &&
                    task.dueAtMillis > endOfToday
                TaskFilter.PRIORITY -> !task.isCompleted && task.priority == TaskPriority.HIGH
                TaskFilter.COMPLETED -> task.isCompleted
            }
            val matchesQuery = query.isEmpty() ||
                task.title.contains(query, ignoreCase = true) ||
                task.notes.contains(query, ignoreCase = true) ||
                task.category.label.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }.sortedWith(
            compareBy<TaskEntity> { it.isCompleted }
                .thenBy { it.dueAtMillis == null }
                .thenBy { it.dueAtMillis ?: Long.MAX_VALUE }
                .thenBy { it.priority.sortRank }
                .thenByDescending { it.createdAtMillis }
        )

        DaymarkUiState(
            allTasks = tasks,
            visibleTasks = filtered,
            selectedFilter = ctrl.selectedFilter,
            searchQuery = ctrl.searchQuery,
            isSearchActive = ctrl.isSearchActive,
            preferences = prefs,
            activeCount = activeTasks.size,
            completedCount = completedTasks.size,
            overdueCount = overdueTasks.size,
            dueTodayCount = todayTasks.size,
            completionProgress = progress,
            editingTask = ctrl.editingTask,
            isEditorOpen = ctrl.isEditorOpen,
            isSettingsOpen = ctrl.isSettingsOpen,
            highlightedTaskId = ctrl.highlightedTaskId,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DaymarkUiState()
    )

    fun selectFilter(filter: TaskFilter) {
        controls.update { it.copy(selectedFilter = filter) }
    }

    fun toggleSearch() {
        controls.update { current ->
            val nextActive = !current.isSearchActive
            current.copy(
                isSearchActive = nextActive,
                searchQuery = if (nextActive) current.searchQuery else ""
            )
        }
    }

    fun updateSearchQuery(query: String) {
        controls.update { it.copy(searchQuery = query) }
    }

    fun openNewTaskEditor() {
        controls.update { it.copy(editingTask = null, isEditorOpen = true) }
    }

    fun openEditTaskEditor(task: TaskEntity) {
        controls.update { it.copy(editingTask = task, isEditorOpen = true) }
    }

    fun dismissTaskEditor() {
        controls.update { it.copy(editingTask = null, isEditorOpen = false) }
    }

    fun openSettings() {
        controls.update { it.copy(isSettingsOpen = true) }
    }

    fun dismissSettings() {
        controls.update { it.copy(isSettingsOpen = false) }
    }

    fun highlightTask(taskId: Long) {
        if (taskId > 0L) {
            controls.update { it.copy(highlightedTaskId = taskId) }
        }
    }

    fun clearHighlight() {
        controls.update { it.copy(highlightedTaskId = null) }
    }

    fun saveTask(
        existingId: Long,
        title: String,
        notes: String,
        dueAtMillis: Long?,
        reminderMinutesBefore: Int,
        priority: TaskPriority,
        category: TaskCategory
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return

        viewModelScope.launch {
            if (existingId > 0L) {
                val existing = uiState.value.allTasks.firstOrNull { it.id == existingId }
                if (existing != null) {
                    taskRepository.updateTask(
                        existing.copy(
                            title = cleanTitle,
                            notes = notes.trim(),
                            dueAtMillis = dueAtMillis,
                            reminderMinutesBefore = reminderMinutesBefore,
                            priority = priority,
                            category = category
                        )
                    )
                }
            } else {
                taskRepository.createTask(
                    TaskEntity(
                        title = cleanTitle,
                        notes = notes.trim(),
                        dueAtMillis = dueAtMillis,
                        reminderMinutesBefore = reminderMinutesBefore,
                        priority = priority,
                        category = category
                    )
                )
            }
            dismissTaskEditor()
        }
    }

    fun toggleCompleted(task: TaskEntity) {
        viewModelScope.launch {
            taskRepository.toggleCompleted(task)
        }
    }

    fun deleteTask(task: TaskEntity) {
        lastDeletedTask = task
        viewModelScope.launch {
            taskRepository.deleteTask(task)
        }
    }

    fun undoDelete() {
        val task = lastDeletedTask ?: return
        lastDeletedTask = null
        viewModelScope.launch {
            taskRepository.restoreTask(task)
        }
    }

    fun clearCompleted() {
        viewModelScope.launch {
            taskRepository.clearCompleted()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun cycleThemeMode(currentlyDark: Boolean) {
        val next = when (uiState.value.preferences.themeMode) {
            ThemeMode.SYSTEM -> if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.LIGHT
        }
        setThemeMode(next)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationsEnabled(enabled)
            taskRepository.syncAllReminders(enabled)
        }
    }

    fun setDefaultReminderMinutes(minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setDefaultReminderMinutes(minutes)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
        }
    }

    fun unlockAdvancedNotifications() {
        viewModelScope.launch {
            preferencesRepository.setAdvancedNotificationsUnlocked(true)
        }
    }

    fun setTierSound(tier: NotificationTier, sound: NotificationSoundOption) {
        viewModelScope.launch {
            preferencesRepository.setTierSound(tier, sound)
        }
    }

    fun setVibrationPattern(pattern: VibrationPattern) {
        viewModelScope.launch {
            preferencesRepository.setVibrationPattern(pattern)
        }
    }

    private fun startOfDayMillis(nowMillis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun endOfDayMillis(nowMillis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }
}

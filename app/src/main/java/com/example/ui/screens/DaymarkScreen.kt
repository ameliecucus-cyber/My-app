package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ads.RewardedAdManager
import com.example.ads.RewardedAdOutcome
import com.example.data.TaskFilter
import com.example.data.ThemeMode
import com.example.notifications.NotificationHelper
import com.example.ui.DaymarkViewModel
import com.example.ui.LocalLocalizedResources
import com.example.ui.appString
import com.example.ui.components.SettingsSheet
import com.example.ui.components.SummaryHeroCard
import com.example.ui.components.TaskCard
import com.example.ui.components.TaskEditorSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaymarkScreen(
    viewModel: DaymarkViewModel,
    rewardedAdManager: RewardedAdManager,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val adState by rewardedAdManager.adState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val localizedResources = LocalLocalizedResources.current ?: context.resources
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val selectedLanguage = uiState.preferences.selectedLanguage

    var lastAdOutcome by remember { mutableStateOf<RewardedAdOutcome?>(null) }

    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasNotificationPermission = NotificationHelper.hasNotificationPermission(context)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || NotificationHelper.hasNotificationPermission(context)
        scope.launch {
            snackbarHostState.showSnackbar(
                localizedResources.getString(
                    if (hasNotificationPermission) {
                        R.string.snackbar_notif_enabled
                    } else {
                        R.string.snackbar_notif_denied
                    }
                )
            )
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotificationPermission = NotificationHelper.hasNotificationPermission(context)
        }
    }

    LaunchedEffect(uiState.highlightedTaskId) {
        if (uiState.highlightedTaskId != null) {
            delay(3_500L)
            viewModel.clearHighlight()
        }
    }

    BackHandler(enabled = uiState.isSearchActive) {
        viewModel.toggleSearch()
    }

    val isCurrentlyDark = when (uiState.preferences.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = appString(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.toggleSearch() },
                        modifier = Modifier.testTag("search_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isSearchActive) {
                                Icons.Rounded.Close
                            } else {
                                Icons.Rounded.Search
                            },
                            contentDescription = appString(R.string.cd_search_tasks),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = { viewModel.cycleThemeMode(isCurrentlyDark) },
                        modifier = Modifier.testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isCurrentlyDark) {
                                Icons.Rounded.LightMode
                            } else {
                                Icons.Rounded.DarkMode
                            },
                            contentDescription = appString(R.string.cd_toggle_theme),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = { viewModel.openSettings() },
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = appString(R.string.cd_open_settings),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.openNewTaskEditor() },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = appString(R.string.cd_add_task)
                    )
                },
                text = {
                    Text(
                        text = appString(R.string.fab_new_task),
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                modifier = Modifier.testTag("add_task_fab")
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "search_bar") {
                    AnimatedVisibility(visible = uiState.isSearchActive) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = { viewModel.updateSearchQuery(it) },
                            placeholder = { Text(appString(R.string.search_placeholder)) },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = appString(R.string.cd_clear_search),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp)
                                .testTag("search_input")
                        )
                    }
                }

                item(key = "hero_summary") {
                    SummaryHeroCard(
                        activeCount = uiState.activeCount,
                        completedCount = uiState.completedCount,
                        overdueCount = uiState.overdueCount,
                        dueTodayCount = uiState.dueTodayCount,
                        progress = uiState.completionProgress,
                        language = selectedLanguage,
                        hasNotificationPermission = hasNotificationPermission,
                        notificationsEnabled = uiState.preferences.notificationsEnabled,
                        onRequestNotificationPermission = requestNotificationPermission
                    )
                }

                item(key = "filter_chips") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(TaskFilter.entries, key = { it.name }) { filter ->
                            val selected = uiState.selectedFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectFilter(filter) },
                                label = {
                                    Text(
                                        text = appString(filter.labelRes),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }

                if (uiState.isLoaded && uiState.visibleTasks.isEmpty()) {
                    item(key = "empty_state") {
                        EmptyTasksCard(
                            hasAnyTasks = uiState.allTasks.isNotEmpty(),
                            selectedFilter = uiState.selectedFilter,
                            searchQuery = uiState.searchQuery,
                            onAddTask = { viewModel.openNewTaskEditor() },
                            onResetFilter = {
                                viewModel.selectFilter(TaskFilter.ALL)
                                if (uiState.searchQuery.isNotEmpty()) {
                                    viewModel.updateSearchQuery("")
                                }
                            }
                        )
                    }
                } else {
                    items(
                        items = uiState.visibleTasks,
                        key = { it.id }
                    ) { task ->
                        TaskCard(
                            task = task,
                            language = selectedLanguage,
                            isHighlighted = uiState.highlightedTaskId == task.id,
                            onToggleCompleted = { viewModel.toggleCompleted(task) },
                            onClick = { viewModel.openEditTaskEditor(task) },
                            onDelete = {
                                viewModel.deleteTask(task)
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val result = snackbarHostState.showSnackbar(
                                        message = localizedResources.getString(R.string.snackbar_deleted, task.title),
                                        actionLabel = localizedResources.getString(R.string.snackbar_undo),
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.undoDelete()
                                    }
                                }
                            },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    if (uiState.isEditorOpen) {
        TaskEditorSheet(
            editingTask = uiState.editingTask,
            language = selectedLanguage,
            defaultReminderMinutes = uiState.preferences.defaultReminderMinutes,
            hasNotificationPermission = hasNotificationPermission,
            onRequestNotificationPermission = requestNotificationPermission,
            onDismiss = { viewModel.dismissTaskEditor() },
            onSave = { id, title, notes, dueAt, reminderMin, priority, category ->
                viewModel.saveTask(
                    existingId = id,
                    title = title,
                    notes = notes,
                    dueAtMillis = dueAt,
                    reminderMinutesBefore = reminderMin,
                    priority = priority,
                    category = category
                )
            }
        )
    }

    if (uiState.isSettingsOpen) {
        SettingsSheet(
            preferences = uiState.preferences,
            completedCount = uiState.completedCount,
            hasNotificationPermission = hasNotificationPermission,
            adState = adState,
            lastAdOutcome = lastAdOutcome,
            onSelectThemeMode = { viewModel.setThemeMode(it) },
            onSelectLanguage = {
                viewModel.setLanguage(it)
                NotificationHelper.ensureChannel(context, it)
            },
            onToggleNotifications = { viewModel.setNotificationsEnabled(it) },
            onSelectDefaultReminder = { viewModel.setDefaultReminderMinutes(it) },
            onRequestPermission = requestNotificationPermission,
            onSendTestNotification = {
                NotificationHelper.showSampleTestNotification(context, selectedLanguage)
                scope.launch {
                    snackbarHostState.showSnackbar(localizedResources.getString(R.string.snackbar_test_sent))
                }
            },
            onWatchAdToUnlock = {
                lastAdOutcome = null
                rewardedAdManager.showAd(
                    context = context,
                    shouldPreloadAfter = { !uiState.preferences.advancedNotificationsUnlocked },
                    onOutcome = { outcome ->
                        lastAdOutcome = outcome
                        val feedbackRes = when (outcome) {
                            RewardedAdOutcome.REWARD_EARNED -> {
                                viewModel.unlockAdvancedNotifications()
                                R.string.ad_feedback_unlocked
                            }
                            RewardedAdOutcome.SKIPPED -> R.string.ad_feedback_skipped
                            RewardedAdOutcome.ERROR -> R.string.ad_feedback_error
                            RewardedAdOutcome.NOT_READY -> R.string.ad_feedback_not_ready
                        }
                        scope.launch {
                            snackbarHostState.showSnackbar(localizedResources.getString(feedbackRes))
                        }
                    }
                )
            },
            onSelectTierSound = { tier, sound ->
                viewModel.setTierSound(tier, sound)
                val prefs = uiState.preferences.toNotificationCustomization()
                NotificationHelper.ensureCustomChannel(
                    context = context,
                    tier = tier,
                    sound = sound,
                    vibration = prefs.vibrationPattern,
                    language = selectedLanguage
                )
            },
            onSelectVibration = { pattern ->
                viewModel.setVibrationPattern(pattern)
            },
            onSendTierTestNotification = { tier ->
                NotificationHelper.showTierPreviewNotification(
                    context = context,
                    tier = tier,
                    customization = uiState.preferences.toNotificationCustomization(),
                    language = selectedLanguage
                )
                scope.launch {
                    snackbarHostState.showSnackbar(localizedResources.getString(R.string.snackbar_test_sent))
                }
            },
            onClearCompleted = { viewModel.clearCompleted() },
            onDismiss = {
                if (lastAdOutcome != RewardedAdOutcome.REWARD_EARNED) {
                    lastAdOutcome = null
                }
                viewModel.dismissSettings()
            }
        )
    }
}

@Composable
private fun EmptyTasksCard(
    hasAnyTasks: Boolean,
    selectedFilter: TaskFilter,
    searchQuery: String,
    onAddTask: () -> Unit,
    onResetFilter: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_tasks_1797443786905),
                contentDescription = appString(R.string.cd_empty_tasks),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(148.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = when {
                    searchQuery.isNotBlank() -> appString(R.string.empty_no_match_title)
                    hasAnyTasks -> appString(R.string.empty_filter_title, appString(selectedFilter.labelRes))
                    else -> appString(R.string.empty_open_day_title)
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when {
                    searchQuery.isNotBlank() -> appString(R.string.empty_no_match_desc)
                    hasAnyTasks -> appString(R.string.empty_filter_desc)
                    else -> appString(R.string.empty_open_day_desc)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = if (hasAnyTasks) onResetFilter else onAddTask,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_state_cta")
            ) {
                Text(
                    text = if (hasAnyTasks) {
                        appString(R.string.empty_show_all)
                    } else {
                        appString(R.string.empty_add_first)
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

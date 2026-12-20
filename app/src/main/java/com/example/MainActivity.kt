package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ads.RewardedAdManager
import com.example.data.DaymarkDatabase
import com.example.data.TaskRepository
import com.example.data.UserPreferencesRepository
import com.example.notifications.DeadlineScheduler
import com.example.notifications.NotificationHelper
import com.example.ui.DaymarkViewModel
import com.example.ui.screens.DaymarkScreen
import com.example.ui.screens.LanguageSelectionScreen
import com.example.ui.theme.DaymarkTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val pendingTaskId = MutableStateFlow<Long?>(null)
    private lateinit var rewardedAdManager: RewardedAdManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        rewardedAdManager = RewardedAdManager(this).apply { initialize() }
        extractTaskHighlight(intent)

        setContent {
            val viewModel: DaymarkViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = DaymarkDatabase.getInstance(app)
                        val prefsRepo = UserPreferencesRepository(app)
                        val scheduler = DeadlineScheduler(app)
                        val taskRepo = TaskRepository(db.taskDao(), scheduler, prefsRepo)
                        DaymarkViewModel(taskRepo, prefsRepo)
                    }
                }
            )

            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val highlightId by pendingTaskId.collectAsStateWithLifecycle()
            LaunchedEffect(highlightId) {
                if (highlightId != null) {
                    viewModel.highlightTask(highlightId!!)
                    pendingTaskId.value = null
                }
            }

            LaunchedEffect(uiState.isLoaded, uiState.preferences.advancedNotificationsUnlocked) {
                if (uiState.isLoaded && !uiState.preferences.advancedNotificationsUnlocked) {
                    rewardedAdManager.loadAd()
                }
            }

            DaymarkTheme(
                themeMode = uiState.preferences.themeMode,
                language = uiState.preferences.selectedLanguage
            ) {
                when {
                    !uiState.isLoaded -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                        )
                    }

                    else -> {
                        Crossfade(
                            targetState = uiState.preferences.selectedLanguage == null,
                            label = "start_flow"
                        ) { needsLanguageChoice ->
                            if (needsLanguageChoice) {
                                LanguageSelectionScreen(
                                    themeMode = uiState.preferences.themeMode,
                                    onToggleTheme = { viewModel.cycleThemeMode(it) },
                                    onLanguageSelected = { viewModel.setLanguage(it) }
                                )
                            } else {
                                DaymarkScreen(
                                    viewModel = viewModel,
                                    rewardedAdManager = rewardedAdManager
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        if (::rewardedAdManager.isInitialized) {
            rewardedAdManager.clear()
        }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractTaskHighlight(intent)
    }

    private fun extractTaskHighlight(intent: Intent?) {
        val id = intent?.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L) ?: -1L
        if (id > 0L) {
            pendingTaskId.value = id
        }
    }
}

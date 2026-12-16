package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.DaymarkDatabase
import com.example.data.TaskRepository
import com.example.data.UserPreferencesRepository
import com.example.notifications.DeadlineScheduler
import com.example.notifications.NotificationHelper
import com.example.ui.DaymarkViewModel
import com.example.ui.screens.DaymarkScreen
import com.example.ui.theme.DaymarkTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val pendingTaskId = MutableStateFlow<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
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
            if (highlightId != null) {
                viewModel.highlightTask(highlightId!!)
                pendingTaskId.value = null
            }

            DaymarkTheme(themeMode = uiState.preferences.themeMode) {
                DaymarkScreen(viewModel = viewModel)
            }
        }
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

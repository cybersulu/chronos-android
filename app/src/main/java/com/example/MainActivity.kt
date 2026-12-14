package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppThemeMode
import com.example.notification.CountdownAlertReceiver
import com.example.ui.layout.AdaptiveLayoutInfo
import com.example.ui.layout.safeAreaWindowInsets
import com.example.ui.screens.AddEditCountdownScreen
import com.example.ui.screens.CountdownDetailScreen
import com.example.ui.screens.CountdownListScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.CountdownViewModel
import com.example.widget.CountdownAppWidgetProvider
import kotlinx.coroutines.delay

sealed interface Screen {
    data object Splash : Screen
    data object List : Screen
    data class Detail(val timerId: Long) : Screen
    data object Add : Screen
    data class Edit(val timerId: Long) : Screen
    data object Settings : Screen
}

private val ScreenSaver = Saver<Screen, String>(
    save = { screen ->
        when (screen) {
            Screen.Splash -> "splash"
            Screen.List -> "list"
            Screen.Add -> "add"
            Screen.Settings -> "settings"
            is Screen.Detail -> "detail:${screen.timerId}"
            is Screen.Edit -> "edit:${screen.timerId}"
        }
    },
    restore = { saved ->
        when {
            saved == "splash" -> Screen.Splash
            saved == "list" -> Screen.List
            saved == "add" -> Screen.Add
            saved == "settings" -> Screen.Settings
            saved.startsWith("detail:") -> {
                val id = saved.removePrefix("detail:").toLongOrNull()
                if (id != null) Screen.Detail(id) else Screen.List
            }
            saved.startsWith("edit:") -> {
                val id = saved.removePrefix("edit:").toLongOrNull()
                if (id != null) Screen.Edit(id) else Screen.List
            }
            else -> Screen.List
        }
    }
)

class MainActivity : ComponentActivity() {

    private val viewModel: CountdownViewModel by viewModels()
    private val deepLinkTimerId = mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val initialTimerId = extractTimerId(intent)
        deepLinkTimerId.value = initialTimerId

        // Ensure widgets are scheduled to tick every minute on the minute
        CountdownAppWidgetProvider.scheduleNextMinuteTick(this)

        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            LaunchedEffect(themeMode) {
                val transparent = android.graphics.Color.TRANSPARENT
                when (themeMode) {
                    AppThemeMode.SYSTEM -> enableEdgeToEdge()
                    AppThemeMode.LIGHT -> enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(transparent, transparent),
                        navigationBarStyle = SystemBarStyle.light(transparent, transparent)
                    )
                    AppThemeMode.DARK -> enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(transparent),
                        navigationBarStyle = SystemBarStyle.dark(transparent)
                    )
                }
            }

            MyApplicationTheme(darkTheme = useDarkTheme) {
                MainApp(
                    viewModel = viewModel,
                    initialTimerId = initialTimerId,
                    deepLinkTimerId = deepLinkTimerId.value,
                    onConsumeDeepLink = { deepLinkTimerId.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractTimerId(intent)?.let { timerId ->
            deepLinkTimerId.value = timerId
        }
    }

    private fun extractTimerId(intent: Intent?): Long? {
        if (intent == null) return null
        val notifId = intent.getLongExtra(CountdownAlertReceiver.EXTRA_TIMER_ID, -1L)
        if (notifId != -1L) return notifId
        val widgetId = intent.getLongExtra(CountdownAppWidgetProvider.EXTRA_WIDGET_TIMER_ID, -1L)
        if (widgetId != -1L) return widgetId
        return null
    }
}

@Composable
fun MainApp(
    viewModel: CountdownViewModel,
    initialTimerId: Long?,
    deepLinkTimerId: Long? = null,
    onConsumeDeepLink: () -> Unit = {}
) {
    // Preserve navigation state across configuration changes (landscape rotation & fold/unfold)
    var currentScreen by rememberSaveable(stateSaver = ScreenSaver) {
        mutableStateOf<Screen>(
            if (initialTimerId != null) Screen.Detail(initialTimerId) else Screen.Splash
        )
    }

    LaunchedEffect(deepLinkTimerId) {
        if (deepLinkTimerId != null) {
            currentScreen = Screen.Detail(deepLinkTimerId)
            onConsumeDeepLink()
        }
    }

    // Request notification permission on Android 13+
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
            onResult = { /* User response handled */ }
        )
        LaunchedEffect(Unit) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                when {
                    initialState is Screen.Splash -> {
                        fadeIn(tween(400)) togetherWith fadeOut(tween(350))
                    }
                    targetState is Screen.Detail ||
                        targetState is Screen.Add ||
                        targetState is Screen.Edit ||
                        targetState is Screen.Settings -> {
                        slideInHorizontally { width -> width } + fadeIn() togetherWith
                                slideOutHorizontally { width -> -width / 2 } + fadeOut()
                    }
                    else -> {
                        slideInHorizontally { width -> -width / 2 } + fadeIn() togetherWith
                                slideOutHorizontally { width -> width } + fadeOut()
                    }
                }
            },
            label = "screen_transition"
        ) { screen ->
            when (screen) {
                is Screen.Splash -> {
                    StartupSplashScreen(
                        onSplashFinished = { currentScreen = Screen.List }
                    )
                }

                is Screen.List -> {
                    CountdownListScreen(
                        viewModel = viewModel,
                        onNavigateToDetail = { currentScreen = Screen.Detail(it) },
                        onNavigateToAdd = { currentScreen = Screen.Add },
                        onNavigateToEdit = { currentScreen = Screen.Edit(it) },
                        onNavigateToSettings = { currentScreen = Screen.Settings }
                    )
                }

                is Screen.Detail -> {
                    CountdownDetailScreen(
                        timerId = screen.timerId,
                        viewModel = viewModel,
                        onNavigateBack = { currentScreen = Screen.List },
                        onNavigateToEdit = { currentScreen = Screen.Edit(it) }
                    )
                }

                is Screen.Add -> {
                    AddEditCountdownScreen(
                        timerId = 0L,
                        viewModel = viewModel,
                        onNavigateBack = { currentScreen = Screen.List }
                    )
                }

                is Screen.Edit -> {
                    AddEditCountdownScreen(
                        timerId = screen.timerId,
                        viewModel = viewModel,
                        onNavigateBack = { currentScreen = Screen.Detail(screen.timerId) }
                    )
                }

                is Screen.Settings -> {
                    SettingsScreen(
                        viewModel = viewModel,
                        onNavigateBack = { currentScreen = Screen.List }
                    )
                }
            }
        }
    }
}

@Composable
fun StartupSplashScreen(
    onSplashFinished: () -> Unit
) {
    LaunchedEffect(Unit) {
        delay(950)
        onSplashFinished()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clickable { onSplashFinished() }
            .windowInsetsPadding(safeAreaWindowInsets())
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        val layout = AdaptiveLayoutInfo(maxWidth, maxHeight)

        if (layout.isLandscapeShort) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                SplashIconBadge()
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Chronos",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Precision Countdown Timer",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SplashIconBadge()

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Chronos",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Precision Countdown Timer",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SplashIconBadge() {
    Box(
        modifier = Modifier
            .size(88.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.secondary
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.HourglassBottom,
            contentDescription = "Chronos App Icon",
            tint = Color.White,
            modifier = Modifier.size(50.dp)
        )
    }
}

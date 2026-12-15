package com.ablanco.workoutjournal

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import java.util.Locale

val Paper = Color(0xFFF7F8F3)
val Ink = Color(0xFF152A24)
val Muted = Color(0xFF54655E)
val Pine = Color(0xFF163E34)
val Lime = Color(0xFFD0F579)
val Line = Color(0xFFE0E6DD)
val CardShape = RoundedCornerShape(24.dp)

class MainActivity : ComponentActivity() {
    private val journal by viewModels<JournalViewModel> { JournalViewModel.Factory }
    private var notificationsEnabled by mutableStateOf(true)
    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        DailyReminders.markPermissionRequested(this)
        notificationsEnabled = DailyReminders.canPostNotifications(this)
        DailyReminders.syncAsync(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        notificationsEnabled = DailyReminders.canPostNotifications(this)
        if (
            savedInstanceState == null &&
            journal.settings.reminderTimes.isNotEmpty() &&
            !DailyReminders.hasRequestedPermission(this) &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        enableEdgeToEdge()
        setContent {
            val language = journal.settings.language
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Pine, background = Paper, surface = Paper, onSurface = Ink,
                    onBackground = Ink, secondaryContainer = Lime, outlineVariant = Line,
                ),
            ) {
                CompositionLocalProvider(
                    LocalAppStrings provides appStrings(language),
                ) {
                    Journal(
                        model = journal,
                        notificationsEnabled = notificationsEnabled,
                        onEnableNotifications = ::requestOrOpenNotificationSettings,
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        DailyReminders.syncAsync(this)
    }

    override fun onResume() {
        super.onResume()
        val canPost = DailyReminders.canPostNotifications(this)
        if (canPost != notificationsEnabled) {
            notificationsEnabled = canPost
            DailyReminders.syncAsync(this)
        }
    }

    private fun requestOrOpenNotificationSettings() {
        val permissionDenied =
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (
            permissionDenied &&
            (!DailyReminders.hasRequestedPermission(this) ||
                shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        val appNotifications = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        try {
            startActivity(appNotifications)
        } catch (_: ActivityNotFoundException) {
            val appDetails = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                "package:$packageName".toUri(),
            )
            runCatching { startActivity(appDetails) }
        }
    }
}

@Composable
private fun Journal(
    model: JournalViewModel,
    notificationsEnabled: Boolean,
    onEnableNotifications: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = strings.language
    val screen = model.screen
    val guide = model.guide
    val pendingRating = model.pendingRatingSession
    val stateHolder = rememberSaveableStateHolder()
    BackHandler(guide != null || pendingRating != null || screen != Screen.Plan) {
        when {
            guide != null -> model.closeGuide()
            pendingRating != null -> model.skipRating()
            screen == Screen.Details -> model.navigate(Screen.History)
            else -> model.navigate(Screen.Plan)
        }
    }
    Scaffold(
        bottomBar = {
            if (
                model.loaded &&
                guide == null &&
                pendingRating == null &&
                (screen == Screen.Plan || screen == Screen.History || screen == Screen.Settings)
            ) {
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(
                        selected = screen == Screen.Plan,
                        onClick = { model.navigate(Screen.Plan) },
                        icon = { Icon(Icons.Default.DateRange, null) },
                        label = { Text(strings.navWeeklyPlan) },
                    )
                    NavigationBarItem(
                        selected = screen == Screen.History,
                        onClick = { model.navigate(Screen.History) },
                        icon = { Icon(ImageVector.vectorResource(R.drawable.ic_history), null) },
                        label = { Text(strings.navHistory) },
                    )
                    NavigationBarItem(
                        selected = screen == Screen.Settings,
                        onClick = { model.navigate(Screen.Settings) },
                        icon = { Icon(Icons.Default.Settings, null) },
                        label = { Text(strings.navSettings) },
                    )
                }
            }
        },
    ) { insets ->
        Box(
            Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets).imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (!model.loaded) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            } else {
                Box(Modifier.widthIn(max = 600.dp).fillMaxSize()) {
                    if (guide != null) {
                        val backLabel = guideBackLabel(screen, model.active != null, language)
                        ExerciseGuideScreen(guide, backLabel, model::closeGuide)
                    } else if (pendingRating != null) {
                        IntensityRatingScreen(
                            session = pendingRating,
                            currentLevel = model.settings.intensityLevel,
                            busy = model.busy,
                            onSave = { rating -> model.rateSession(pendingRating.id, rating) },
                            onSkip = model::skipRating,
                        )
                    } else {
                        when (screen) {
                            Screen.Plan -> stateHolder.SaveableStateProvider(Screen.Plan) {
                                WeeklyPlan(model)
                            }
                            Screen.Workout -> model.active?.let { session ->
                                stateHolder.SaveableStateProvider("workout-${session.id}") {
                                    Workout(session, model)
                                }
                            }
                            Screen.History -> stateHolder.SaveableStateProvider(Screen.History) {
                                History(
                                    history = model.history,
                                    busy = model.busy,
                                    open = model::showDetails,
                                    delete = model::deleteHistorySession,
                                    zone = model.currentZone,
                                )
                            }
                            Screen.Details -> model.selected?.let {
                                SessionDetails(
                                    session = it,
                                    busy = model.busy,
                                    back = { model.navigate(Screen.History) },
                                    delete = { model.deleteHistorySession(it) },
                                    zone = model.currentZone,
                                )
                            }
                            Screen.Settings -> stateHolder.SaveableStateProvider(Screen.Settings) {
                                SettingsScreen(
                                    model = model,
                                    notificationsEnabled = notificationsEnabled,
                                    onEnableNotifications = onEnableNotifications,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (model.error) {
        AlertDialog(
            onDismissRequest = { if (model.loaded) model.dismissError() },
            title = { Text(if (model.loaded) strings.errorSaveTitle else strings.errorOpenTitle) },
            text = { Text(strings.errorStorageBody) },
            confirmButton = {
                if (model.loaded) {
                    TextButton(onClick = model::dismissError) { Text(strings.close) }
                } else {
                    TextButton(onClick = model::reload) { Text(strings.retry) }
                }
            },
        )
    }
}

@Composable
fun PageTitle(title: String) {
    Text(title, fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
}

@Composable
fun SectionTitle(title: String) {
    Text(title, fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
}

@Composable
fun BackBar(label: String, onBack: () -> Unit) {
    TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 16.sp)
    }
}

@Composable
fun Status(text: String, color: Color, background: Color) {
    Row(
        Modifier.background(background, CircleShape).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).background(color, CircleShape))
        Spacer(Modifier.width(7.dp))
        Text(text, color = color, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun Action(
    label: String,
    enabled: Boolean,
    icon: ImageVector? = null,
    contentDescription: String? = null,
    onClick: () -> Unit,
) {
    val modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
        .let { base ->
            if (contentDescription != null) {
                base.semantics { this.contentDescription = contentDescription }
            } else {
                base
            }
        }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Ink),
        shape = RoundedCornerShape(16.dp),
    ) {
        if (icon != null) {
            Icon(icon, null)
            Spacer(Modifier.width(6.dp))
        }
        Text(label, fontSize = 17.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
    }
}

fun clockText(millis: Long): String {
    val seconds = millis / 1000
    return if (seconds >= 3600) {
        "%d:%02d:%02d".format(Locale.ROOT, seconds / 3600, seconds / 60 % 60, seconds % 60)
    } else {
        "%02d:%02d".format(Locale.ROOT, seconds / 60, seconds % 60)
    }
}

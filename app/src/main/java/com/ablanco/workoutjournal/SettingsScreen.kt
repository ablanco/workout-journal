package com.ablanco.workoutjournal

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalTime

@Composable
fun SettingsScreen(
    model: JournalViewModel,
    notificationsEnabled: Boolean,
    onEnableNotifications: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = strings.language
    val settings = model.settings
    val plans = remember(settings.trainingDays) { generateWeeklyPlans(settings.trainingDays) }
    var attemptedRemoveLastDay by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(settings.trainingDays.size) {
        if (settings.trainingDays.size > 1) {
            attemptedRemoveLastDay = false
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PageTitle(strings.settingsTitle)

        LanguageCard(
            selected = settings.language,
            onSelect = model::setLanguage,
        )

        TrainingDaysCard(
            selectedDays = settings.trainingDays,
            totalCycleWeeks = plans.size,
            language = language,
            showMinDayWarning = attemptedRemoveLastDay,
            onToggleDay = { day ->
                if (day in settings.trainingDays && settings.trainingDays.size <= 1) {
                    attemptedRemoveLastDay = true
                } else {
                    attemptedRemoveLastDay = false
                    model.toggleTrainingDay(day)
                }
            },
        )

        IntensityLevelCard(
            level = settings.intensityLevel,
            hasActiveSession = model.active != null,
            onSelectLevel = model::setIntensityLevel,
            onResetDefault = model::resetIntensityLevel,
        )

        ReminderTimesCard(
            selectedTimes = settings.reminderTimes,
            notificationsEnabled = notificationsEnabled,
            onAddTime = model::addReminderTime,
            onRemoveTime = model::removeReminderTime,
            onEnableNotifications = onEnableNotifications,
        )

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun LanguageCard(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
) {
    val strings = LocalAppStrings.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White, CardShape)
            .padding(20.dp),
    ) {
        Box(Modifier.semantics(mergeDescendants = true) { heading() }) {
            SectionTitle(strings.settingsLanguageTitle)
        }
        Text(
            strings.settingsLanguageSubtitle,
            Modifier.padding(top = 6.dp, bottom = 14.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AppLanguage.entries.forEach { option ->
                val isSelected = option == selected
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) Pine else Paper,
                    border = BorderStroke(1.dp, if (isSelected) Pine else Line),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 120.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { onSelect(option) },
                        ),
                ) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (isSelected) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = Lime,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            option.displayName,
                            color = if (isSelected) Color.White else Ink,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrainingDaysCard(
    selectedDays: Set<DayOfWeek>,
    totalCycleWeeks: Int,
    language: AppLanguage,
    showMinDayWarning: Boolean,
    onToggleDay: (DayOfWeek) -> Unit,
) {
    val strings = LocalAppStrings.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White, CardShape)
            .padding(20.dp),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.semantics(mergeDescendants = true) { heading() }) {
                SectionTitle(strings.settingsTrainingDaysTitle)
            }
            Status(
                strings.settingsCycleSummary(selectedDays.size, totalCycleWeeks),
                Pine,
                Color(0xFFE6F4CE),
            )
        }
        Text(
            strings.settingsTrainingDaysHint,
            Modifier.padding(top = 8.dp, bottom = 14.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DayOfWeek.entries.forEach { day ->
                SelectableChip(
                    label = shortDayName(day, language),
                    selected = day in selectedDays,
                    minWidth = 56.dp,
                    contentDescription = dayName(day, language),
                    onToggle = { onToggleDay(day) },
                )
            }
        }
        if (showMinDayWarning) {
            Spacer(Modifier.height(12.dp))
            Text(
                strings.settingsMinOneDayHint,
                Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFEDDB), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                color = Color(0xFF7B4B12),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
        } else if (selectedDays.size == 1) {
            Spacer(Modifier.height(10.dp))
            Text(
                strings.settingsMinOneDayHint,
                style = MaterialTheme.typography.bodyMedium,
                color = Muted,
            )
        }
    }
}

@Composable
private fun IntensityLevelCard(
    level: IntensityLevel,
    hasActiveSession: Boolean,
    onSelectLevel: (IntensityLevel) -> Unit,
    onResetDefault: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White, CardShape)
            .padding(20.dp),
    ) {
        Box(Modifier.semantics(mergeDescendants = true) { heading() }) {
            SectionTitle(strings.settingsIntensityTitle)
        }
        Text(
            strings.settingsIntensitySubtitle,
            Modifier.padding(top = 6.dp, bottom = 14.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Paper,
            border = BorderStroke(1.dp, Line),
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(
                    strings.intensityLevelReadout(level),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Pine,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    strings.intensityPrescriptionSummary(level),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = Ink,
                )
                Text(
                    strings.intensityExampleTargets(level),
                    Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IntensityLevel.entries.forEach { option ->
                val isSelected = option == level
                val shape = RoundedCornerShape(14.dp)
                Surface(
                    shape = shape,
                    color = if (isSelected) Pine else Paper,
                    border = BorderStroke(1.dp, if (isSelected) Pine else Line),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(shape)
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { onSelectLevel(option) },
                        )
                        .semantics { contentDescription = strings.intensityLevelReadout(option) },
                ) {
                    Box(
                        Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            option.number.toString(),
                            color = if (isSelected) Color.White else Ink,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        OutlinedButton(
            onClick = onResetDefault,
            enabled = !level.isDefault,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, if (level.isDefault) Line else Pine),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.White,
                contentColor = Pine,
            ),
        ) {
            Text(strings.settingsIntensityReset, fontWeight = FontWeight.SemiBold)
        }
        if (hasActiveSession) {
            Spacer(Modifier.height(10.dp))
            Text(
                strings.settingsIntensityActiveSessionNote,
                style = MaterialTheme.typography.bodyMedium,
                color = Muted,
            )
        }
    }
}

@Composable
private fun ReminderTimesCard(
    selectedTimes: Set<ReminderTime>,
    notificationsEnabled: Boolean,
    onAddTime: (ReminderTime) -> Unit,
    onRemoveTime: (ReminderTime) -> Unit,
    onEnableNotifications: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val sortedTimes = remember(selectedTimes) { normalizeReminderTimes(selectedTimes) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    val latestOnAddTime by rememberUpdatedState(onAddTime)

    if (showTimePicker) {
        DisposableEffect(context) {
            val initial = if (sortedTimes.isEmpty()) {
                DEFAULT_REMINDER_TIME
            } else {
                val now = LocalTime.now()
                ReminderTime(now.hour, now.minute)
            }
            val dialog = TimePickerDialog(
                context,
                { _, hour, minute ->
                    latestOnAddTime(ReminderTime(hour, minute))
                },
                initial.hour,
                initial.minute,
                DateFormat.is24HourFormat(context),
            )
            dialog.setOnDismissListener { showTimePicker = false }
            dialog.show()
            onDispose {
                dialog.setOnDismissListener(null)
                dialog.dismiss()
            }
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White, CardShape)
            .padding(20.dp),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.semantics(mergeDescendants = true) { heading() }) {
                SectionTitle(strings.settingsRemindersTitle)
            }
            if (sortedTimes.isEmpty()) {
                Status(strings.settingsRemindersOff, Muted, Paper)
            } else {
                Status(strings.settingsRemindersCount(sortedTimes.size), Pine, Color(0xFFE6F4CE))
            }
        }
        Text(
            strings.settingsRemindersSubtitle,
            Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
        )

        if (sortedTimes.isNotEmpty() && !notificationsEnabled) {
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFEDDB), RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                Text(
                    strings.settingsPermissionDeniedTitle,
                    color = Color(0xFF7B4B12),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    strings.settingsPermissionDeniedBody,
                    Modifier.padding(top = 4.dp, bottom = 10.dp),
                    color = Color(0xFF7B4B12),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(
                    onClick = onEnableNotifications,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF7B4B12)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF7B4B12),
                    ),
                ) {
                    Text(strings.settingsEnableNotifications, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        if (sortedTimes.isEmpty()) {
            Text(
                strings.settingsRemindersOffHint,
                Modifier.padding(bottom = 14.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = Muted,
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                sortedTimes.forEach { time ->
                    val formatted = formatReminderTime(time)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Paper,
                        border = BorderStroke(1.dp, Line),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                formatted,
                                style = MaterialTheme.typography.titleMedium,
                                color = Ink,
                                fontWeight = FontWeight.SemiBold,
                            )
                            IconButton(
                                onClick = { onRemoveTime(time) },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = strings.settingsRemoveReminderTime(formatted),
                                    tint = Muted,
                                )
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = { showTimePicker = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Pine,
                contentColor = Color.White,
            ),
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.settingsAddReminderTime, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SelectableChip(
    label: String,
    selected: Boolean,
    minWidth: Dp,
    onToggle: () -> Unit,
    contentDescription: String? = null,
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        shape = shape,
        color = if (selected) Pine else Paper,
        border = BorderStroke(1.dp, if (selected) Pine else Line),
        modifier = Modifier
            .defaultMinSize(minWidth = minWidth, minHeight = 48.dp)
            .clip(shape)
            .toggleable(
                value = selected,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            )
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
    ) {
        Box(
            Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                color = if (selected) Color.White else Ink,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

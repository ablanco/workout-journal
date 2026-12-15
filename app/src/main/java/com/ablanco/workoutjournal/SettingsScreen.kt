package com.ablanco.workoutjournal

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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek

@Composable
fun SettingsScreen(
    model: JournalViewModel,
    notificationsEnabled: Boolean,
    onEnableNotifications: () -> Unit,
) {
    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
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

        ReminderHoursCard(
            selectedHours = settings.reminderHours,
            notificationsEnabled = notificationsEnabled,
            onToggleHour = model::toggleReminderHour,
            onClearAll = model::clearReminderHours,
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
                val isSelected = day in selectedDays
                val fullDay = dayName(day, language)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) Pine else Paper,
                    border = BorderStroke(1.dp, if (isSelected) Pine else Line),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .toggleable(
                            value = isSelected,
                            role = Role.Checkbox,
                            onValueChange = { onToggleDay(day) },
                        )
                        .semantics {
                            contentDescription = fullDay
                        },
                ) {
                    Box(
                        Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            shortDayName(day, language),
                            color = if (isSelected) Color.White else Ink,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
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
private fun ReminderHoursCard(
    selectedHours: Set<Int>,
    notificationsEnabled: Boolean,
    onToggleHour: (Int) -> Unit,
    onClearAll: () -> Unit,
    onEnableNotifications: () -> Unit,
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
                SectionTitle(strings.settingsRemindersTitle)
            }
            if (selectedHours.isEmpty()) {
                Status(strings.settingsRemindersOff, Muted, Paper)
            } else {
                Status(strings.settingsRemindersCount(selectedHours.size), Pine, Color(0xFFE6F4CE))
            }
        }
        Text(
            strings.settingsRemindersSubtitle,
            Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
        )

        if (selectedHours.isNotEmpty() && !notificationsEnabled) {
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

        Spacer(Modifier.height(12.dp))
        if (selectedHours.isEmpty()) {
            Text(
                strings.settingsRemindersOffHint,
                Modifier.padding(bottom = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = Muted,
            )
        } else {
            OutlinedButton(
                onClick = onClearAll,
                modifier = Modifier.padding(bottom = 12.dp).heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Line),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Paper,
                    contentColor = Ink,
                ),
            ) {
                Text(strings.settingsClearAllHours, fontWeight = FontWeight.SemiBold)
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (hour in 0..23) {
                val isSelected = hour in selectedHours
                val label = formatHour(hour)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) Pine else Paper,
                    border = BorderStroke(1.dp, if (isSelected) Pine else Line),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 68.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .toggleable(
                            value = isSelected,
                            role = Role.Checkbox,
                            onValueChange = { onToggleHour(hour) },
                        ),
                ) {
                    Box(
                        Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            color = if (isSelected) Color.White else Ink,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

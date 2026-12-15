package com.ablanco.workoutjournal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.ZoneId

private val ChartPlotHeight = 168.dp
private val ChartScrollStepWidth = 52.dp
private val ChartScrollMinWidth = 240.dp
private val ChartHorizontalPadding = 16.dp
private val ChartVerticalPadding = 12.dp
private val CompleteBadgeBackground = Color(0xFFE6F4CE)
private val PartialNoticeColor = Color(0xFF834310)

@Composable
fun RoutineProgressChartCard(
    history: List<WorkoutSession>,
    zone: ZoneId = ZoneId.systemDefault(),
    onOpenSession: (WorkoutSession) -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = strings.language
    val options = remember(history) { chartRoutineOptions(history) }
    var rawSelectedRoutineId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedRoutineId = defaultChartRoutineId(history, options, rawSelectedRoutineId)
    val selectedOption = options.first { it.id == selectedRoutineId }
    val selectedRoutineName = localizedRoutineName(selectedOption.routine, language)
    val points = remember(history, selectedRoutineId) { routineChartPoints(history, selectedRoutineId) }
    val hasPartialForSelected = remember(history, selectedRoutineId) {
        history.any { it.routine.id == selectedRoutineId && !it.complete }
    }
    var rawSelectedSessionId by rememberSaveable(selectedRoutineId) { mutableStateOf<Long?>(null) }
    val selectedIndex = resolveSelectedPointIndex(points, rawSelectedSessionId)
    val layout = remember(points) { computeDurationChartLayout(points) }

    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White, CardShape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.semantics(mergeDescendants = true) { heading() }) {
                SectionTitle(strings.progressSectionTitle)
            }
            if (points.isNotEmpty()) {
                Status(
                    strings.chartCompletedSessionsCount(points.size),
                    Pine,
                    CompleteBadgeBackground,
                )
            }
        }

        RoutineSelectorRow(
            options = options,
            selectedRoutineId = selectedRoutineId,
            language = language,
            selectorLabel = strings.chartRoutineSelectorLabel,
            onSelect = { rawSelectedRoutineId = it },
        )

        if (layout == null || selectedIndex == null) {
            ChartEmptyState(hasPartialForSelected = hasPartialForSelected)
        } else {
            val selectedPoint = points[selectedIndex]
            Text(
                strings.chartDurationAxisLabel,
                style = MaterialTheme.typography.labelMedium,
                color = Muted,
            )

            DurationLinePlot(
                points = points,
                layout = layout,
                selectedIndex = selectedIndex,
                selectedRoutineId = selectedRoutineId,
                chartDescription = strings.chartAccessibilityDescription(selectedRoutineName, points.size),
                language = language,
                zone = zone,
                onSelectPoint = { index ->
                    rawSelectedSessionId = points[index].sessionId
                },
            )

            SelectedPointDetailCard(
                point = selectedPoint,
                index = selectedIndex,
                total = points.size,
                language = language,
                zone = zone,
                onPrevious = if (selectedIndex > 0) {
                    { rawSelectedSessionId = points[selectedIndex - 1].sessionId }
                } else {
                    null
                },
                onNext = if (selectedIndex < points.lastIndex) {
                    { rawSelectedSessionId = points[selectedIndex + 1].sessionId }
                } else {
                    null
                },
                onOpenDetails = history.firstOrNull { it.id == selectedPoint.sessionId }?.let { session ->
                    { onOpenSession(session) }
                },
            )
        }
    }
}

@Composable
private fun RoutineSelectorRow(
    options: List<RoutineOption>,
    selectedRoutineId: String,
    language: AppLanguage,
    selectorLabel: String,
    onSelect: (String) -> Unit,
) {
    val chipShape = RoundedCornerShape(14.dp)
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
            .semantics { contentDescription = selectorLabel },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(options, key = { it.id }) { option ->
            val isSelected = option.id == selectedRoutineId
            val name = localizedRoutineName(option.routine, language)
            Surface(
                shape = chipShape,
                color = if (isSelected) Pine else Paper,
                border = BorderStroke(1.dp, if (isSelected) Pine else Line),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(chipShape)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(option.id) },
                    ),
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isSelected) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = Lime,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        name,
                        color = if (isSelected) Color.White else Ink,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (option.completedCount > 0) {
                        Text(
                            option.completedCount.toString(),
                            color = if (isSelected) Lime else Pine,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(
                                    if (isSelected) Color.White.copy(alpha = 0.14f) else CompleteBadgeBackground,
                                    RoundedCornerShape(8.dp),
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartEmptyState(hasPartialForSelected: Boolean) {
    val strings = LocalAppStrings.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(Paper, RoundedCornerShape(16.dp))
            .padding(18.dp),
    ) {
        Text(
            strings.chartNoCompletedTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Ink,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            strings.chartNoCompletedBody,
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
        )
        if (hasPartialForSelected) {
            Spacer(Modifier.height(8.dp))
            Text(
                strings.chartPartialOnlyNote,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = PartialNoticeColor,
            )
        }
    }
}

@Composable
private fun DurationLinePlot(
    points: List<RoutineChartPoint>,
    layout: DurationChartLayout,
    selectedIndex: Int,
    selectedRoutineId: String,
    chartDescription: String,
    language: AppLanguage,
    zone: ZoneId,
    onSelectPoint: (Int) -> Unit,
) {
    val scrollable = points.size > 7
    val scrollState = rememberScrollState()
    LaunchedEffect(selectedRoutineId, selectedIndex, points.size) {
        if (scrollable && points.size > 1) {
            val fraction = selectedIndex.toFloat() / (points.size - 1).toFloat()
            val target = (fraction * scrollState.maxValue).toInt().coerceIn(0, scrollState.maxValue)
            scrollState.animateScrollTo(target)
        }
    }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(
            modifier = Modifier
                .height(ChartPlotHeight)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End,
        ) {
            // ticks are ordered ascending [min, mid, max]; render top-to-bottom [max, mid, min]
            layout.scale.ticks.asReversed().forEach { tickMillis ->
                Text(
                    clockText(tickMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        Column(Modifier.weight(1f)) {
            val canvasModifier = if (scrollable) {
                val plotWidth = maxOf(
                    ChartScrollMinWidth,
                    ChartScrollStepWidth * (points.size - 1) + ChartHorizontalPadding * 2,
                )
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
                    .width(plotWidth)
            } else {
                Modifier.fillMaxWidth()
            }

            Box(
                modifier = canvasModifier
                    .height(ChartPlotHeight)
                    .semantics { contentDescription = chartDescription },
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(points, layout) {
                            detectTapGestures { tapOffset ->
                                val padX = ChartHorizontalPadding.toPx()
                                val padY = ChartVerticalPadding.toPx()
                                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                                val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
                                val pixelPoints = layout.coordinates.map { coord ->
                                    ChartPixelPoint(
                                        x = padX + coord.xFraction * usableW,
                                        y = padY + coord.yFraction * usableH,
                                    )
                                }
                                nearestChartPointIndex(tapOffset.x, tapOffset.y, pixelPoints)
                                    ?.let(onSelectPoint)
                            }
                        },
                ) {
                    val padX = ChartHorizontalPadding.toPx()
                    val padY = ChartVerticalPadding.toPx()
                    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                    val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
                    val bottomY = padY + usableH

                    // Horizontal gridlines aligned with max, mid, min ticks
                    listOf(0f, 0.5f, 1f).forEach { fraction ->
                        val y = padY + fraction * usableH
                        drawLine(
                            color = Line,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    val offsets = layout.coordinates.map { coord ->
                        Offset(
                            x = padX + coord.xFraction * usableW,
                            y = padY + coord.yFraction * usableH,
                        )
                    }

                    // Vertical guide at the selected point
                    val selectedOffset = offsets[selectedIndex]
                    drawLine(
                        color = Pine.copy(alpha = 0.22f),
                        start = Offset(selectedOffset.x, padY),
                        end = Offset(selectedOffset.x, bottomY),
                        strokeWidth = 1.5.dp.toPx(),
                    )

                    if (offsets.size >= 2) {
                        val areaPath = Path().apply {
                            moveTo(offsets.first().x, bottomY)
                            offsets.forEach { lineTo(it.x, it.y) }
                            lineTo(offsets.last().x, bottomY)
                            close()
                        }
                        drawPath(areaPath, color = Pine.copy(alpha = 0.08f))

                        val linePath = Path().apply {
                            moveTo(offsets.first().x, offsets.first().y)
                            offsets.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            path = linePath,
                            color = Pine,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }

                    offsets.forEachIndexed { index, center ->
                        if (index == selectedIndex) {
                            drawCircle(color = Pine, radius = 8.5.dp.toPx(), center = center)
                            drawCircle(color = Lime, radius = 4.5.dp.toPx(), center = center)
                        } else {
                            drawCircle(color = Color.White, radius = 6.dp.toPx(), center = center)
                            drawCircle(color = Pine, radius = 4.5.dp.toPx(), center = center)
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            if (points.size == 1) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        formatTimestamp(points.first().startedAt, TimestampStyle.ChartShortDate, language, zone),
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted,
                    )
                }
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        formatTimestamp(points.first().startedAt, TimestampStyle.ChartShortDate, language, zone),
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted,
                    )
                    Text(
                        formatTimestamp(points.last().startedAt, TimestampStyle.ChartShortDate, language, zone),
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedPointDetailCard(
    point: RoutineChartPoint,
    index: Int,
    total: Int,
    language: AppLanguage,
    zone: ZoneId,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    onOpenDetails: (() -> Unit)?,
) {
    val strings = LocalAppStrings.current
    val dateTime = formatTimestamp(point.startedAt, TimestampStyle.HistoryCard, language, zone)
    val duration = clockText(point.durationMillis)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Paper,
        border = BorderStroke(1.dp, Line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    strings.chartSessionPosition(index + 1, total),
                    style = MaterialTheme.typography.labelLarge,
                    color = Pine,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (total > 1) {
                    IconButton(
                        onClick = { onPrevious?.invoke() },
                        enabled = onPrevious != null,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = strings.chartPreviousSession,
                        )
                    }
                    IconButton(
                        onClick = { onNext?.invoke() },
                        enabled = onNext != null,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = strings.chartNextSession,
                        )
                    }
                }
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        contentDescription = strings.chartPointSummary(dateTime, duration, point.totalReps)
                    },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    dateTime,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        duration,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                    )
                    Status(
                        strings.repsCount(point.totalReps),
                        Pine,
                        CompleteBadgeBackground,
                    )
                }
            }

            if (onOpenDetails != null) {
                TextButton(
                    onClick = onOpenDetails,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                ) {
                    Text(strings.chartOpenDetails, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

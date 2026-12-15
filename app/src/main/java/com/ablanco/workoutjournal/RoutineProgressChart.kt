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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.ZoneId

private val ChartPlotHeight = 168.dp
private val ChartPointColumnMinWidth = 64.dp
private val ChartVerticalPadding = 12.dp
private val CompleteBadgeBackground = Color(0xFFE6F4CE)
private val PartialNoticeColor = Color(0xFF834310)

@Composable
fun RoutineProgressChartCard(
    history: List<WorkoutSession>,
    zone: ZoneId = ZoneId.systemDefault(),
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
                zone = zone,
                onSelectPoint = { index ->
                    rawSelectedSessionId = points[index].sessionId
                },
            )

            SelectedPointDetailCard(
                point = selectedPoint,
                index = selectedIndex,
                total = points.size,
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
    zone: ZoneId,
    onSelectPoint: (Int) -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = strings.language
    val density = LocalDensity.current
    val footerItemShape = RoundedCornerShape(10.dp)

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

        BoxWithConstraints(Modifier.weight(1f)) {
            val viewportWidth = maxWidth
            val fontScale = density.fontScale.coerceIn(1f, 1.5f)
            val minColumnWidth = ChartPointColumnMinWidth * fontScale
            val contentWidth = maxOf(viewportWidth, minColumnWidth * points.size)
            val scrollable = contentWidth > viewportWidth
            val scrollState = rememberScrollState()
            val viewportWidthPx = with(density) { viewportWidth.toPx() }
            val contentWidthPx = with(density) { contentWidth.toPx() }

            LaunchedEffect(selectedRoutineId, selectedIndex, points.size, scrollState.maxValue) {
                if (scrollable && points.isNotEmpty() && scrollState.maxValue in 1 until Int.MAX_VALUE) {
                    val slotWidthPx = contentWidthPx / points.size.toFloat()
                    val selectedCenterPx = (selectedIndex + 0.5f) * slotWidthPx
                    val target = (selectedCenterPx - viewportWidthPx / 2f)
                        .toInt()
                        .coerceIn(0, scrollState.maxValue)
                    scrollState.animateScrollTo(target)
                }
            }

            Box(
                modifier = if (scrollable) {
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState)
                } else {
                    Modifier.fillMaxWidth()
                },
            ) {
                Column(Modifier.width(contentWidth)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(ChartPlotHeight)
                            .semantics { contentDescription = chartDescription },
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(points, layout) {
                                    detectTapGestures { tapOffset ->
                                        val padX = (size.width.toFloat() / points.size.toFloat()) / 2f
                                        val padY = ChartVerticalPadding.toPx()
                                        val pixelPoints = projectChartPoints(
                                            layout = layout,
                                            widthPx = size.width.toFloat(),
                                            heightPx = size.height.toFloat(),
                                            padX = padX,
                                            padY = padY,
                                        )
                                        nearestChartPointIndex(tapOffset.x, tapOffset.y, pixelPoints)
                                            ?.let(onSelectPoint)
                                    }
                                },
                        ) {
                            val padX = (size.width / points.size.toFloat()) / 2f
                            val padY = ChartVerticalPadding.toPx()
                            val usableH = (size.height - padY * 2f).coerceAtLeast(0f)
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

                            val offsets = projectChartPoints(
                                layout = layout,
                                widthPx = size.width,
                                heightPx = size.height,
                                padX = padX,
                                padY = padY,
                            ).map { Offset(it.x, it.y) }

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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectableGroup(),
                    ) {
                        points.forEachIndexed { index, point ->
                            val isSelected = index == selectedIndex
                            val shortDate = formatTimestamp(
                                point.startedAt,
                                TimestampStyle.ChartShortDate,
                                language,
                                zone,
                            )
                            val duration = clockText(point.durationMillis)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .padding(horizontal = 2.dp)
                                    .clip(footerItemShape)
                                    .background(if (isSelected) CompleteBadgeBackground else Color.Transparent)
                                    .selectable(
                                        selected = isSelected,
                                        role = Role.Tab,
                                        onClick = { onSelectPoint(index) },
                                    )
                                    .clearAndSetSemantics {
                                        contentDescription = strings.chartPointSummary(
                                            shortDate,
                                            duration,
                                            point.totalReps,
                                        )
                                    }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = strings.repsCount(point.totalReps),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) Pine else Ink,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = shortDate,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) Pine else Muted,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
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
    zone: ZoneId,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
) {
    val strings = LocalAppStrings.current
    val dateTime = formatTimestamp(point.startedAt, TimestampStyle.HistoryCard, strings.language, zone)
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
                    .clearAndSetSemantics {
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
        }
    }
}

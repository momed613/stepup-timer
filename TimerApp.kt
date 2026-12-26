package com.progressivetimer.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.progressivetimer.app.R
import com.progressivetimer.app.model.TimerConfig
import com.progressivetimer.app.model.TimerPhase
import com.progressivetimer.app.model.TimerUiState
import com.progressivetimer.app.viewmodel.TimerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerApp(viewModel: TimerViewModel) {
    val state by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "StepUp ${state.config.startMinutes}→${state.config.endMinutes}",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Timer, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_timer)) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.FormatListNumbered, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_ladder)) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_settings)) }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            when (selectedTab) {
                0 -> TimerScreen(state, viewModel)
                1 -> LadderScreen(state, viewModel, onJump = { selectedTab = 0 })
                2 -> SettingsScreen(state.config) { cfg ->
                    viewModel.applyConfig(cfg)
                    selectedTab = 0
                }
            }
        }
    }
}

@Composable
private fun TimerScreen(state: TimerUiState, viewModel: TimerViewModel) {
    val ringColor = when (state.phase) {
        TimerPhase.STUDY -> Color(0xFF10B981)
        TimerPhase.BREAK -> Color(0xFF38BDF8)
        TimerPhase.COMPLETE -> Color(0xFFF59E0B)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AssistChip(
                onClick = {},
                label = {
                    Text(
                        when (state.phase) {
                            TimerPhase.STUDY -> stringResource(R.string.focus_session)
                            TimerPhase.BREAK -> stringResource(R.string.short_break)
                            TimerPhase.COMPLETE -> stringResource(R.string.ladder_complete)
                        }
                    )
                }
            )
            Text(
                text = "Session ${state.currentIndex + 1} / ${state.ladder.size}",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF94A3B8)
            )
        }

        Box(
            modifier = Modifier.size(240.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = Color(0xFF1E293B),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 24f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * state.progressFraction.coerceIn(0f, 1f),
                    useCenter = false,
                    style = Stroke(width = 24f, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${state.currentRungMinutes} min rung",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF94A3B8)
                )
                Text(
                    text = formatClock(state.remainingSeconds),
                    fontSize = 48.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                val nextText = if (state.currentIndex < state.ladder.lastIndex) {
                    "Next: ${state.ladder[state.currentIndex + 1]} min"
                } else "Final rung!"
                Text(
                    text = nextText,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF94A3B8)
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(onClick = { viewModel.resetCurrentPhase() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset")
            }
            Button(
                onClick = { viewModel.toggleStartPause() },
                modifier = Modifier.width(160.dp).height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = if (state.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = null
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when {
                        state.isRunning -> stringResource(R.string.pause)
                        state.phase == TimerPhase.COMPLETE -> stringResource(R.string.restart)
                        else -> stringResource(R.string.start)
                    },
                    fontWeight = FontWeight.Bold
                )
            }
            FilledTonalIconButton(onClick = { viewModel.skipOrCompletePhase() }) {
                Icon(Icons.Default.SkipNext, contentDescription = "Skip")
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(20.dp)
        ) {
            val pct = if (state.totalLadderMinutes > 0) {
                state.studiedMinutes.toFloat() / state.totalLadderMinutes.toFloat()
            } else 0f
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Daily Ladder Progress", style = MaterialTheme.typography.labelLarge)
                    Text("${(pct * 100).toInt()}%", color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(
                    progress = { pct },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp))
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Studied: ${formatHoursMinutes(state.studiedMinutes)}", style = MaterialTheme.typography.bodySmall)
                    Text("Target: ${formatHoursMinutes(state.totalLadderMinutes)}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun LadderScreen(state: TimerUiState, viewModel: TimerViewModel, onJump: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Study Ladder (${state.ladder.size} sessions)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            TextButton(onClick = { viewModel.restartLadder() }) {
                Text(stringResource(R.string.restart), color = Color(0xFFFB7185))
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(state.ladder) { idx, min ->
                val done = idx in state.completedIndices
                val current = idx == state.currentIndex && state.phase != TimerPhase.COMPLETE
                val bg = when {
                    current -> Color(0xFF10B981)
                    done -> Color(0xFF064E3B)
                    else -> Color(0xFF1E293B)
                }
                val fg = if (current) Color(0xFF022C22) else Color.White
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(bg)
                        .clickable {
                            viewModel.jumpToRung(idx)
                            onJump()
                        }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${min}m", color = fg, fontWeight = FontWeight.Bold)
                        Text(if (done) "✓" else "#${idx + 1}", color = fg.copy(alpha = 0.75f), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(current: TimerConfig, onApply: (TimerConfig) -> Unit) {
    var startText by remember { mutableStateOf(current.startMinutes.toString()) }
    var endText by remember { mutableStateOf(current.endMinutes.toString()) }
    var stepText by remember { mutableStateOf(current.stepMinutes.toString()) }
    var breakText by remember { mutableStateOf(current.breakMinutes.toString()) }
    var autoBreak by remember { mutableStateOf(current.autoStartBreak) }
    var autoNext by remember { mutableStateOf(current.autoStartNext) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Ladder Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = startText, onValueChange = { startText = it }, label = { Text("Start (min)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = endText, onValueChange = { endText = it }, label = { Text("End (min)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = stepText, onValueChange = { stepText = it }, label = { Text("Step (+min)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = breakText, onValueChange = { breakText = it }, label = { Text("Break (min)") }, modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Auto-start break")
            Switch(checked = autoBreak, onCheckedChange = { autoBreak = it })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Auto-start next session")
            Switch(checked = autoNext, onCheckedChange = { autoNext = it })
        }
        Button(
            onClick = {
                val s = startText.toIntOrNull()?.coerceIn(1, 60) ?: 8
                val e = endText.toIntOrNull()?.coerceIn(s, 120) ?: 30
                val step = stepText.toIntOrNull()?.coerceIn(1, 15) ?: 1
                val brk = breakText.toIntOrNull()?.coerceIn(0, 30) ?: 2
                onApply(TimerConfig(s, e, step, brk, autoBreak, autoNext))
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Apply & Reset Ladder", fontWeight = FontWeight.Bold)
        }
    }
}

private fun formatClock(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    return "%02d:%02d".format(s / 60, s % 60)
}

private fun formatHoursMinutes(totalMinutes: Int): String {
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}

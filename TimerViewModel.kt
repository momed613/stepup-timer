package com.progressivetimer.app.viewmodel

import android.app.Application
import android.content.Context
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.progressivetimer.app.model.TimerConfig
import com.progressivetimer.app.model.TimerPhase
import com.progressivetimer.app.model.TimerUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TimerViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("stepup_timer_prefs", Context.MODE_PRIVATE)
    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    private var tickerJob: Job? = null

    private fun loadInitialState(): TimerUiState {
        val start = prefs.getInt("startMinutes", 8)
        val end = prefs.getInt("endMinutes", 30)
        val step = prefs.getInt("stepMinutes", 1)
        val brk = prefs.getInt("breakMinutes", 2)
        val autoBreak = prefs.getBoolean("autoStartBreak", true)
        val autoNext = prefs.getBoolean("autoStartNext", false)
        val config = TimerConfig(start, end, step, brk, autoBreak, autoNext)
        val ladder = config.generateLadder()
        val idx = prefs.getInt("currentIndex", 0).coerceIn(0, (ladder.size - 1).coerceAtLeast(0))
        val completed = prefs.getStringSet("completedIndices", emptySet())
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            ?: emptySet()
        val sec = ladder[idx] * 60
        return TimerUiState(
            config = config,
            ladder = ladder,
            currentIndex = idx,
            phase = TimerPhase.STUDY,
            remainingSeconds = sec,
            totalPhaseSeconds = sec,
            completedIndices = completed,
            isRunning = false
        )
    }

    private fun persist(state: TimerUiState) {
        prefs.edit()
            .putInt("startMinutes", state.config.startMinutes)
            .putInt("endMinutes", state.config.endMinutes)
            .putInt("stepMinutes", state.config.stepMinutes)
            .putInt("breakMinutes", state.config.breakMinutes)
            .putBoolean("autoStartBreak", state.config.autoStartBreak)
            .putBoolean("autoStartNext", state.config.autoStartNext)
            .putInt("currentIndex", state.currentIndex)
            .putStringSet("completedIndices", state.completedIndices.map { it.toString() }.toSet())
            .apply()
    }

    fun toggleStartPause() {
        val current = _uiState.value
        if (current.isRunning) {
            pause()
        } else {
            if (current.phase == TimerPhase.COMPLETE) {
                restartLadder()
            }
            start()
        }
    }

    private fun start() {
        tickerJob?.cancel()
        _uiState.update { it.copy(isRunning = true) }
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val s = _uiState.value
                if (!s.isRunning) break
                if (s.remainingSeconds <= 1) {
                    onPhaseFinished()
                    break
                } else {
                    _uiState.update { it.copy(remainingSeconds = it.remainingSeconds - 1) }
                }
            }
        }
    }

    fun pause() {
        tickerJob?.cancel()
        _uiState.update { it.copy(isRunning = false) }
    }

    fun resetCurrentPhase() {
        pause()
        _uiState.update { s ->
            val sec = if (s.phase == TimerPhase.BREAK) {
                s.config.breakMinutes * 60
            } else {
                s.currentRungMinutes * 60
            }
            s.copy(remainingSeconds = sec, totalPhaseSeconds = sec)
        }
    }

    fun skipOrCompletePhase() {
        pause()
        if (_uiState.value.phase == TimerPhase.COMPLETE) {
            restartLadder()
        } else {
            onPhaseFinished()
        }
    }

    fun jumpToRung(index: Int) {
        pause()
        _uiState.update { s ->
            val safeIdx = index.coerceIn(0, s.ladder.lastIndex)
            val sec = s.ladder[safeIdx] * 60
            val next = s.copy(
                currentIndex = safeIdx,
                phase = TimerPhase.STUDY,
                remainingSeconds = sec,
                totalPhaseSeconds = sec,
                isRunning = false
            )
            persist(next)
            next
        }
    }

    fun restartLadder() {
        pause()
        _uiState.update { s ->
            val sec = s.ladder.first() * 60
            val next = s.copy(
                currentIndex = 0,
                phase = TimerPhase.STUDY,
                remainingSeconds = sec,
                totalPhaseSeconds = sec,
                completedIndices = emptySet(),
                isRunning = false
            )
            persist(next)
            next
        }
    }

    fun applyConfig(newConfig: TimerConfig) {
        pause()
        val ladder = newConfig.generateLadder()
        val sec = ladder.first() * 60
        val next = TimerUiState(
            config = newConfig,
            ladder = ladder,
            currentIndex = 0,
            phase = TimerPhase.STUDY,
            remainingSeconds = sec,
            totalPhaseSeconds = sec,
            completedIndices = emptySet(),
            isRunning = false
        )
        _uiState.value = next
        persist(next)
    }

    private fun onPhaseFinished() {
        tickerJob?.cancel()
        alertUser()
        val s = _uiState.value
        when (s.phase) {
            TimerPhase.STUDY -> {
                val updatedCompleted = s.completedIndices + s.currentIndex
                if (s.currentIndex >= s.ladder.lastIndex) {
                    val done = s.copy(
                        phase = TimerPhase.COMPLETE,
                        remainingSeconds = 0,
                        totalPhaseSeconds = 1,
                        completedIndices = updatedCompleted,
                        isRunning = false
                    )
                    _uiState.value = done
                    persist(done)
                } else if (s.config.breakMinutes > 0) {
                    val brkSec = s.config.breakMinutes * 60
                    val next = s.copy(
                        phase = TimerPhase.BREAK,
                        remainingSeconds = brkSec,
                        totalPhaseSeconds = brkSec,
                        completedIndices = updatedCompleted,
                        isRunning = false
                    )
                    _uiState.value = next
                    persist(next)
                    if (s.config.autoStartBreak) start()
                } else {
                    val nextIdx = s.currentIndex + 1
                    val nextSec = s.ladder[nextIdx] * 60
                    val next = s.copy(
                        currentIndex = nextIdx,
                        phase = TimerPhase.STUDY,
                        remainingSeconds = nextSec,
                        totalPhaseSeconds = nextSec,
                        completedIndices = updatedCompleted,
                        isRunning = false
                    )
                    _uiState.value = next
                    persist(next)
                    if (s.config.autoStartNext) start()
                }
            }
            TimerPhase.BREAK -> {
                val nextIdx = (s.currentIndex + 1).coerceAtMost(s.ladder.lastIndex)
                val nextSec = s.ladder[nextIdx] * 60
                val next = s.copy(
                    currentIndex = nextIdx,
                    phase = TimerPhase.STUDY,
                    remainingSeconds = nextSec,
                    totalPhaseSeconds = nextSec,
                    isRunning = false
                )
                _uiState.value = next
                persist(next)
                if (s.config.autoStartNext) start()
            }
            TimerPhase.COMPLETE -> Unit
        }
    }

    private fun alertUser() {
        val ctx = getApplication<Application>()
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(ctx, uri)?.play()
        } catch (_: Exception) {}

        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                mgr.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.vibrate(VibrationEffect.createOneShot(350L, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {}
    }
}

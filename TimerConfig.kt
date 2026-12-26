package com.progressivetimer.app.model

enum class TimerPhase {
    STUDY, BREAK, COMPLETE
}

data class TimerConfig(
    val startMinutes: Int = 8,
    val endMinutes: Int = 30,
    val stepMinutes: Int = 1,
    val breakMinutes: Int = 2,
    val autoStartBreak: Boolean = true,
    val autoStartNext: Boolean = false
) {
    fun generateLadder(): List<Int> {
        if (endMinutes < startMinutes || stepMinutes <= 0) return listOf(startMinutes.coerceAtLeast(1))
        val result = mutableListOf<Int>()
        var m = startMinutes
        while (m <= endMinutes) {
            result.add(m)
            m += stepMinutes
        }
        return result
    }

    fun totalStudyMinutes(): Int = generateLadder().sum()
}

data class TimerUiState(
    val config: TimerConfig = TimerConfig(),
    val ladder: List<Int> = TimerConfig().generateLadder(),
    val currentIndex: Int = 0,
    val phase: TimerPhase = TimerPhase.STUDY,
    val remainingSeconds: Int = 8 * 60,
    val totalPhaseSeconds: Int = 8 * 60,
    val completedIndices: Set<Int> = emptySet(),
    val isRunning: Boolean = false
) {
    val currentRungMinutes: Int
        get() = ladder.getOrElse(currentIndex) { config.startMinutes }

    val studiedMinutes: Int
        get() = completedIndices.sumOf { ladder.getOrElse(it) { 0 } }

    val totalLadderMinutes: Int
        get() = ladder.sum()

    val progressFraction: Float
        get() = if (totalPhaseSeconds <= 0) 0f else remainingSeconds.toFloat() / totalPhaseSeconds.toFloat()
}

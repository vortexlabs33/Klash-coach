package com.klashworld.coach

enum class CoachStatus {
    ACTIVE,
    WATCHING,
    ANALYSING,
    PAUSED,
    STOPPED
}

enum class ScreenType {
    UNKNOWN,
    MAIN_MENU,
    SQUAD_MGMT,
    TEAM_SELECT,
    LOADING,
    TRAINING,
    IN_MATCH,
    PAUSE_MENU,
    POST_MATCH
}

enum class DataSource {
    OBSERVED_OCR,
    OBSERVED_BAR,
    INFERRED_HISTORY,
    UNKNOWN
}

enum class SelectionOutcome {
    FOLLOWED,
    ALTERNATIVE,
    SKIPPED,
    TIMEOUT,
    UNVERIFIED
}

data class CoachMessage(
    val title: String,
    val body: String,
    val source: DataSource = DataSource.UNKNOWN,
    val speak: Boolean = true
)

data class TimeoutTracker(
    val stepIndex: Int = 0,
    val remainingSeconds: Int = 15,
    val lastActionAtMs: Long = 0L
)

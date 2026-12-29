package com.example.ui.navigation

object NavRoutes {
    const val HOME = "home"
    const val EDITOR = "editor?layoutId={layoutId}"
    const val CAPTURE = "capture/{layoutId}"
    const val MASTER_CONTROL = "master_control/{layoutId}?smartAdjust={smartAdjust}"
    const val SESSIONS = "sessions"
    const val ANALYSIS = "analysis/{sessionId}"
    const val COMPARE = "compare/{sessionAId}/{sessionBId}"
    const val SETTINGS = "settings"

    fun editor(layoutId: String? = null): String =
        if (layoutId.isNullOrBlank()) "editor" else "editor?layoutId=$layoutId"

    fun capture(layoutId: String): String = "capture/$layoutId"
    fun masterControl(layoutId: String, smartAdjust: Boolean = false): String =
        "master_control/$layoutId?smartAdjust=$smartAdjust"
    fun analysis(sessionId: String): String = "analysis/$sessionId"
    fun compare(sessionAId: String, sessionBId: String): String = "compare/$sessionAId/$sessionBId"
}

package com.example.smartcart.navigation

object Routes {
    const val RunsLog = "runs_log"
    const val Dashboard = "dashboard"
    const val Build = "build"
    const val Optimized = "optimized"
    const val Run = "run"
    const val Summary = "summary"
    const val LogSummary = "log_summary/{runId}"

    fun logSummary(runId: Long): String = "log_summary/$runId"
}

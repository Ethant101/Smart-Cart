package com.example.smartcart.data

data class RunLineUi(
    val name: String,
    val category: StoreCategory,
    val segmentMs: Long,
)

data class RunSummaryUi(
    val totalMs: Long,
    val lines: List<RunLineUi>,
    val itemsPerMinute: Double,
    val gradeLetter: Char,
    val efficiencyLabel: String,
    val runId: Long? = null,
    val runName: String = "",
    val sourceRunId: Long? = null,
    val sourceRunName: String? = null,
    val sourceRunTotalMs: Long? = null,
    /** When non-null and same length as [lines], split rows compare to these prior segment times (e.g. rerun vs saved run). */
    val baselineSegmentMsForComparison: List<Long>? = null,
)

package com.example.smartcart

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.smartcart.data.RunLineUi
import com.example.smartcart.data.RunSummaryUi
import com.example.smartcart.data.ShoppingDraft
import com.example.smartcart.data.ShoppingItem
import com.example.smartcart.data.StoreCategory
import com.example.smartcart.data.db.RunEntity
import com.example.smartcart.data.db.RunLineEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max

class SmartCartViewModel(
    application: Application,
) : AndroidViewModel(application) {
    data class DeletedRunSnapshot(
        val run: RunEntity,
        val lines: List<RunLineEntity>,
    )

    enum class SaveRunResult {
        SAVED_NEW,
        OVERWROTE_EXISTING,
        NAME_ALREADY_EXISTS,
        NO_SUMMARY,
    }

    private val runDao = (application as SmartCartApplication).database.runDao()
    private val appPrefs = application.getSharedPreferences("smartcart_metrics", Context.MODE_PRIVATE)

    private val _committedItems = MutableStateFlow<List<ShoppingItem>>(emptyList())
    val committedItems: StateFlow<List<ShoppingItem>> = _committedItems.asStateFlow()

    private val _draft = MutableStateFlow<ShoppingDraft?>(null)
    val draft: StateFlow<ShoppingDraft?> = _draft.asStateFlow()

    private val _requestDraftNameFocus = MutableStateFlow(0)
    val requestDraftNameFocus: StateFlow<Int> = _requestDraftNameFocus.asStateFlow()

    private val _routeItems = MutableStateFlow<List<ShoppingItem>>(emptyList())
    val routeItems: StateFlow<List<ShoppingItem>> = _routeItems.asStateFlow()

    private val _runQueue = MutableStateFlow<List<ShoppingItem>>(emptyList())
    val runQueue: StateFlow<List<ShoppingItem>> = _runQueue.asStateFlow()

    private val _runCurrentIndex = MutableStateFlow(0)
    val runCurrentIndex: StateFlow<Int> = _runCurrentIndex.asStateFlow()

    private val _completedRunLines = MutableStateFlow<List<RunLineUi>>(emptyList())
    val completedRunLines: StateFlow<List<RunLineUi>> = _completedRunLines.asStateFlow()

    private val _runActive = MutableStateFlow(false)
    val runActive: StateFlow<Boolean> = _runActive.asStateFlow()

    private val _runPaused = MutableStateFlow(false)
    val runPaused: StateFlow<Boolean> = _runPaused.asStateFlow()

    private val _runElapsedMs = MutableStateFlow(0L)
    val runElapsedMs: StateFlow<Long> = _runElapsedMs.asStateFlow()

    private val _lastSummary = MutableStateFlow<RunSummaryUi?>(null)
    val lastSummary: StateFlow<RunSummaryUi?> = _lastSummary.asStateFlow()

    private val _lifetimeShoppingMs = MutableStateFlow(0L)
    val lifetimeShoppingMs: StateFlow<Long> = _lifetimeShoppingMs.asStateFlow()

    private val _selectedLogSummary = MutableStateFlow<RunSummaryUi?>(null)
    val selectedLogSummary: StateFlow<RunSummaryUi?> = _selectedLogSummary.asStateFlow()

    private val _buildPrefillFromRunAgain = MutableStateFlow(false)
    val buildPrefillFromRunAgain: StateFlow<Boolean> = _buildPrefillFromRunAgain.asStateFlow()

    private val _isRerun = MutableStateFlow(false)
    val isRerun: StateFlow<Boolean> = _isRerun.asStateFlow()

    private val _rerunBaselineSegmentMs = MutableStateFlow<List<Long>?>(null)
    val rerunBaselineSegmentMs: StateFlow<List<Long>?> = _rerunBaselineSegmentMs.asStateFlow()

    private var rerunTemplateKeys: List<String>? = null
    private var rerunSourceRunId: Long? = null
    private var rerunSourceRunName: String? = null
    private var rerunSourceTotalMs: Long? = null

    val recentRuns = runDao.observeRecentRuns()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val avgItemsPerMinute = runDao.observeAvgItemsPerMinute()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val bestRun = runDao.observeBestRun()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val runCount = runDao.observeRunCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val totalShoppingMs = runDao.observeTotalShoppingMs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val canOptimize: StateFlow<Boolean> = combine(_committedItems, _draft) { items, draft ->
        if (items.isEmpty()) return@combine false
        when (draft) {
            null -> true
            else ->
                !draft.isComplete &&
                    (!draft.isPartial || (draft.name.isBlank() && draft.category == null))
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private var timerJob: Job? = null
    private var offsetTotalMs = 0L
    private var segmentStartElapsed = 0L
    private var lastMarkTotalMs = 0L

    init {
        val prefKey = "lifetime_shopping_ms"
        if (appPrefs.contains(prefKey)) {
            _lifetimeShoppingMs.value = appPrefs.getLong(prefKey, 0L)
        } else {
            // Seed once from existing saved runs so old users do not lose historical totals.
            viewModelScope.launch {
                val savedTotal = runDao.getTotalShoppingMsSnapshot() ?: 0L
                _lifetimeShoppingMs.value = savedTotal
                appPrefs.edit().putLong(prefKey, savedTotal).apply()
            }
        }
    }

    fun updateDraft(name: String, category: StoreCategory?) {
        _draft.value = ShoppingDraft(name = name, category = category)
    }

    fun onAddItemPlusClicked() {
        val d = _draft.value
        when {
            d == null -> {
                _draft.value = ShoppingDraft()
                bumpDraftFocus()
            }
            d.isComplete -> {
                _committedItems.update { it + ShoppingItem(name = d.name.trim(), category = d.category!!) }
                _draft.value = ShoppingDraft()
                bumpDraftFocus()
            }
            else -> bumpDraftFocus()
        }
    }

    private fun bumpDraftFocus() {
        _requestDraftNameFocus.value = _requestDraftNameFocus.value + 1
    }

    fun removeCommitted(id: String) {
        _committedItems.update { list -> list.filterNot { it.id == id } }
    }

    fun insertCommittedAt(index: Int, item: ShoppingItem) {
        _committedItems.update { list ->
            val safeIndex = index.coerceIn(0, list.size)
            list.toMutableList().apply { add(safeIndex, item) }
        }
    }

    fun optimizeRoute() {
        val sorted = _committedItems.value.sortedWith(
            compareBy<ShoppingItem> { it.category.routeOrder }
                .thenBy { it.name.lowercase() },
        )
        _routeItems.value = sorted
        val template = rerunTemplateKeys
        if (template != null) {
            val routeKeys = sorted.map { "${it.name.lowercase()}|${it.category.name}" }
            if (routeKeys.size != template.size || routeKeys != template) {
                clearRerunComparison()
            }
        }
    }

    fun updateRouteItem(id: String, name: String, category: StoreCategory) {
        _routeItems.update { list ->
            list.map { if (it.id == id) it.copy(name = name.trim(), category = category) else it }
        }
    }

    fun moveRoute(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        _routeItems.update { list ->
            val m = list.toMutableList()
            val bounds = m.indices
            if (fromIndex !in bounds || toIndex !in bounds) return@update list
            val item = m.removeAt(fromIndex)
            m.add(toIndex, item)
            m
        }
    }

    fun startRunFromRoute() {
        cancelTimerJob()
        _lastSummary.value = null
        val queue = _routeItems.value
        val template = rerunTemplateKeys
        if (_isRerun.value && template != null) {
            val queueKeys = queue.map { "${it.name.lowercase()}|${it.category.name}" }
            if (queueKeys.size != template.size || queueKeys != template) {
                clearRerunComparison()
            }
        }
        _runQueue.value = queue
        _runCurrentIndex.value = 0
        _completedRunLines.value = emptyList()
        _runActive.value = true
        _runPaused.value = false
        offsetTotalMs = 0L
        segmentStartElapsed = SystemClock.elapsedRealtime()
        lastMarkTotalMs = 0L
        _runElapsedMs.value = 0L
        startTicker()
    }

    private fun currentElapsedMs(): Long =
        if (_runPaused.value) {
            offsetTotalMs
        } else {
            offsetTotalMs + (SystemClock.elapsedRealtime() - segmentStartElapsed)
        }

    private fun startTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive && _runActive.value) {
                _runElapsedMs.value = currentElapsedMs()
                delay(32)
            }
        }
    }

    private fun cancelTimerJob() {
        timerJob?.cancel()
        timerJob = null
    }

    fun pauseRun() {
        if (!_runActive.value || _runPaused.value) return
        offsetTotalMs += SystemClock.elapsedRealtime() - segmentStartElapsed
        _runPaused.value = true
        _runElapsedMs.value = currentElapsedMs()
    }

    fun resumeRun() {
        if (!_runActive.value || !_runPaused.value) return
        segmentStartElapsed = SystemClock.elapsedRealtime()
        _runPaused.value = false
    }

    fun stopRun() {
        if (!_runActive.value) return
        finalizeRunInternal()
    }

    fun collectCurrentItem() {
        if (!_runActive.value) return
        val queue = _runQueue.value
        val index = _runCurrentIndex.value
        if (index !in queue.indices) return

        val item = queue[index]
        val totalNow = currentElapsedMs()
        val segment = max(0L, totalNow - lastMarkTotalMs)
        lastMarkTotalMs = totalNow

        val line = RunLineUi(name = item.name, category = item.category, segmentMs = segment)
        _completedRunLines.update { it + line }

        if (index >= queue.lastIndex) {
            finalizeRunInternal()
        } else {
            _runCurrentIndex.value = index + 1
        }
    }

    private fun finalizeRunInternal() {
        cancelTimerJob()
        _runActive.value = false
        _runPaused.value = false
        _runElapsedMs.value = currentElapsedMs()

        val lines = _completedRunLines.value
        val totalMs = _runElapsedMs.value
        incrementLifetimeShoppingMs(totalMs)
        val count = lines.size
        val itemsPerMinute = when {
            count == 0 -> 0.0
            totalMs <= 0L -> 0.0
            else -> count / (totalMs / 60_000.0)
        }
        val grade = gradeLetter(itemsPerMinute)
        val label = efficiencyLabel(grade)

        val baselineSnapshot = _rerunBaselineSegmentMs.value
        val comparisonBaseline =
            if (_isRerun.value && baselineSnapshot != null && baselineSnapshot.size == lines.size) {
                baselineSnapshot
            } else {
                null
            }

        _lastSummary.value = RunSummaryUi(
            totalMs = totalMs,
            lines = lines,
            itemsPerMinute = itemsPerMinute,
            gradeLetter = grade,
            efficiencyLabel = label,
            runId = null,
            runName = "",
            sourceRunId = rerunSourceRunId,
            sourceRunName = rerunSourceRunName,
            sourceRunTotalMs = rerunSourceTotalMs,
            baselineSegmentMsForComparison = comparisonBaseline,
        )
        clearRerunComparison()
    }

    private fun incrementLifetimeShoppingMs(deltaMs: Long) {
        if (deltaMs <= 0L) return
        val newTotal = (_lifetimeShoppingMs.value + deltaMs).coerceAtLeast(0L)
        _lifetimeShoppingMs.value = newTotal
        appPrefs.edit().putLong("lifetime_shopping_ms", newTotal).apply()
    }

    fun clearSelectedLogSummary() {
        _selectedLogSummary.value = null
    }

    fun loadSelectedLogSummary(runId: Long) {
        viewModelScope.launch {
            val run = runDao.getRunById(runId) ?: return@launch
            val lines = runDao.getRunLinesByRunId(runId).map {
                RunLineUi(name = it.itemName, category = it.category, segmentMs = it.segmentMs)
            }
            _selectedLogSummary.value = RunSummaryUi(
                totalMs = run.totalMs,
                lines = lines,
                itemsPerMinute = run.itemsPerMinute,
                gradeLetter = run.gradeLetter.firstOrNull() ?: 'F',
                efficiencyLabel = run.efficiencyLabel,
                runId = run.id,
                runName = run.runName,
            )
        }
    }

    fun startRunAgainFromSummary(summary: RunSummaryUi) {
        _committedItems.value = summary.lines.map {
            ShoppingItem(name = it.name, category = it.category)
        }
        _buildPrefillFromRunAgain.value = true
        _draft.value = null
        _routeItems.value = emptyList()
        _runQueue.value = emptyList()
        _runCurrentIndex.value = 0
        _completedRunLines.value = emptyList()
        cancelTimerJob()
        _runActive.value = false
        _runPaused.value = false
        _runElapsedMs.value = 0L
        _isRerun.value = true
        _rerunBaselineSegmentMs.value = summary.lines.map { it.segmentMs }
        rerunTemplateKeys = summary.lines.map { "${it.name.lowercase()}|${it.category.name}" }
        rerunSourceRunId = summary.runId
        rerunSourceRunName = summary.runName.ifBlank { null }
        rerunSourceTotalMs = summary.totalMs
    }

    fun abortRun() {
        if (!_runActive.value) return
        cancelTimerJob()
        _runActive.value = false
        _runPaused.value = false
        _lastSummary.value = null
        clearRerunComparison()
    }

    fun resetShoppingSession() {
        _committedItems.value = emptyList()
        _buildPrefillFromRunAgain.value = false
        _draft.value = null
        _routeItems.value = emptyList()
        _runQueue.value = emptyList()
        _runCurrentIndex.value = 0
        _completedRunLines.value = emptyList()
        cancelTimerJob()
        _runActive.value = false
        _runPaused.value = false
        _runElapsedMs.value = 0L
        _lastSummary.value = null
        clearRerunComparison()
    }

    fun clearLastSummary() {
        _lastSummary.value = null
        clearRerunComparison()
    }

    fun consumeBuildPrefillFromRunAgain() {
        _buildPrefillFromRunAgain.value = false
    }

    private fun clearRerunComparison() {
        _isRerun.value = false
        _rerunBaselineSegmentMs.value = null
        rerunTemplateKeys = null
        rerunSourceRunId = null
        rerunSourceRunName = null
        rerunSourceTotalMs = null
    }

    suspend fun saveLastSummaryToDb(
        runName: String,
        overwriteRunId: Long? = null,
    ): SaveRunResult {
        val summary = _lastSummary.value ?: return SaveRunResult.NO_SUMMARY
        val normalizedName = runName.trim()
        if (normalizedName.isEmpty()) return SaveRunResult.NAME_ALREADY_EXISTS

        val existingWithName = runDao.getRunByName(normalizedName)
        if (existingWithName != null && existingWithName.id != overwriteRunId) {
            return SaveRunResult.NAME_ALREADY_EXISTS
        }

        val run = RunEntity(
            completedAtEpochMs = System.currentTimeMillis(),
            totalMs = summary.totalMs,
            itemCount = summary.lines.size,
            gradeLetter = summary.gradeLetter.toString(),
            itemsPerMinute = summary.itemsPerMinute,
            efficiencyLabel = summary.efficiencyLabel,
            runName = normalizedName,
        )
        val lines = summary.lines.mapIndexed { index, line ->
            RunLineEntity(
                runId = 0,
                orderIndex = index,
                itemName = line.name,
                category = line.category,
                segmentMs = line.segmentMs,
            )
        }
        if (overwriteRunId != null) {
            runDao.overwriteRunWithLines(overwriteRunId, run, lines)
        } else {
            runDao.insertRunWithLines(run, lines)
        }
        clearRerunComparison()
        return if (overwriteRunId != null) {
            SaveRunResult.OVERWROTE_EXISTING
        } else {
            SaveRunResult.SAVED_NEW
        }
    }

    suspend fun deleteSavedRun(runId: Long): Boolean =
        runDao.deleteRunById(runId) > 0

    suspend fun deleteSavedRunWithSnapshot(runId: Long): DeletedRunSnapshot? {
        val run = runDao.getRunById(runId) ?: return null
        val lines = runDao.getRunLinesByRunId(runId)
        val deleted = runDao.deleteRunById(runId) > 0
        return if (deleted) DeletedRunSnapshot(run = run, lines = lines) else null
    }

    suspend fun restoreDeletedRun(snapshot: DeletedRunSnapshot): Boolean {
        return try {
            val restoredRunId = runDao.insertRun(snapshot.run)
            val restoredLines = snapshot.lines.map { line ->
                line.copy(id = 0, runId = restoredRunId)
            }
            runDao.insertLines(restoredLines)
            true
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        fun factory(app: Application): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SmartCartViewModel(app) as T
        }

        fun gradeLetter(itemsPerMinute: Double): Char =
            when {
                itemsPerMinute >= 6.0 -> 'S'
                itemsPerMinute >= 4.5 -> 'A'
                itemsPerMinute >= 3.0 -> 'B'
                itemsPerMinute >= 2.0 -> 'C'
                itemsPerMinute >= 1.0 -> 'D'
                else -> 'F'
            }

        fun efficiencyLabel(grade: Char): String =
            when (grade) {
                'S' -> "Speed demon"
                'A' -> "Cart legend"
                'B' -> "Aisle athlete"
                'C' -> "Snack pace"
                'D' -> "Cart traffic"
                else -> "Browse speedrun"
            }
    }
}

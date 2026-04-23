package com.example.smartcart.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface RunDao {
    @Insert
    suspend fun insertRun(run: RunEntity): Long

    @Insert
    suspend fun insertLines(lines: List<RunLineEntity>): List<Long>

    @Transaction
    suspend fun insertRunWithLines(run: RunEntity, lines: List<RunLineEntity>): Long {
        val id = insertRun(run)
        insertLines(lines.map { it.copy(runId = id) })
        return id
    }

    @Query("DELETE FROM run_lines WHERE runId = :runId")
    suspend fun deleteRunLinesByRunId(runId: Long)

    @Query(
        """
        UPDATE runs
        SET completedAtEpochMs = :completedAtEpochMs,
            totalMs = :totalMs,
            itemCount = :itemCount,
            gradeLetter = :gradeLetter,
            itemsPerMinute = :itemsPerMinute,
            efficiencyLabel = :efficiencyLabel,
            runName = :runName
        WHERE id = :runId
        """,
    )
    suspend fun updateRunById(
        runId: Long,
        completedAtEpochMs: Long,
        totalMs: Long,
        itemCount: Int,
        gradeLetter: String,
        itemsPerMinute: Double,
        efficiencyLabel: String,
        runName: String,
    )

    @Transaction
    suspend fun overwriteRunWithLines(runId: Long, run: RunEntity, lines: List<RunLineEntity>) {
        updateRunById(
            runId = runId,
            completedAtEpochMs = run.completedAtEpochMs,
            totalMs = run.totalMs,
            itemCount = run.itemCount,
            gradeLetter = run.gradeLetter,
            itemsPerMinute = run.itemsPerMinute,
            efficiencyLabel = run.efficiencyLabel,
            runName = run.runName,
        )
        deleteRunLinesByRunId(runId)
        insertLines(lines.map { it.copy(runId = runId) })
    }

    @Query("SELECT * FROM runs ORDER BY completedAtEpochMs DESC LIMIT 50")
    fun observeRecentRuns(): Flow<List<RunEntity>>

    @Query("SELECT AVG(itemsPerMinute) FROM runs WHERE itemCount > 0")
    fun observeAvgItemsPerMinute(): Flow<Double?>

    @Query("SELECT * FROM runs WHERE itemCount > 0 ORDER BY itemsPerMinute DESC LIMIT 1")
    fun observeBestRun(): Flow<RunEntity?>

    @Query("SELECT COUNT(*) FROM runs")
    fun observeRunCount(): Flow<Int>

    @Query("SELECT SUM(totalMs) FROM runs")
    fun observeTotalShoppingMs(): Flow<Long?>

    @Query("SELECT SUM(totalMs) FROM runs")
    suspend fun getTotalShoppingMsSnapshot(): Long?

    @Query("SELECT * FROM runs WHERE id = :runId LIMIT 1")
    suspend fun getRunById(runId: Long): RunEntity?

    @Query("SELECT * FROM runs WHERE runName = :runName LIMIT 1")
    suspend fun getRunByName(runName: String): RunEntity?

    @Query("SELECT * FROM run_lines WHERE runId = :runId ORDER BY orderIndex ASC")
    suspend fun getRunLinesByRunId(runId: Long): List<RunLineEntity>

    @Query("DELETE FROM runs WHERE id = :runId")
    suspend fun deleteRunById(runId: Long): Int
}

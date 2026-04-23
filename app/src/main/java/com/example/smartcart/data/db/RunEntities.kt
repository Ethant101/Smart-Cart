package com.example.smartcart.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.smartcart.data.StoreCategory

@Entity(tableName = "runs")
data class RunEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val completedAtEpochMs: Long,
    val totalMs: Long,
    val itemCount: Int,
    val gradeLetter: String,
    val itemsPerMinute: Double,
    val efficiencyLabel: String,
    val runName: String,
)

@Entity(
    tableName = "run_lines",
    foreignKeys = [
        ForeignKey(
            entity = RunEntity::class,
            parentColumns = ["id"],
            childColumns = ["runId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("runId")],
)
data class RunLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val runId: Long,
    val orderIndex: Int,
    val itemName: String,
    val category: StoreCategory,
    val segmentMs: Long,
)

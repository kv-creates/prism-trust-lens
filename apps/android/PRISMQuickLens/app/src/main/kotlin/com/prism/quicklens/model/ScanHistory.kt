package com.prism.quicklens.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import java.util.UUID

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "content_type") val contentType: String,
    @ColumnInfo(name = "content_preview") val contentPreview: String,
    @ColumnInfo(name = "overall_state") val overallState: String,
    @ColumnInfo(name = "scam_level") val scamLevel: String,
    @ColumnInfo(name = "score") val score: Double,
    @ColumnInfo(name = "timestamp_ms") val timestampMs: Long,
)

data class ScanHistoryItem(
    val id: String,
    val contentType: String,
    val contentPreview: String,
    val overallState: String,
    val scamLevel: String,
    val score: Double,
    val timestampMs: Long,
)


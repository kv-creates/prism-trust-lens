package com.prism.quicklens.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import com.prism.quicklens.model.ScanHistoryEntity

@Dao
interface ScanDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(scan: ScanHistoryEntity): Long

    @Query("SELECT * FROM scan_history ORDER BY timestamp_ms DESC")
    fun getAllScans(): Flow<List<ScanHistoryEntity>>

    @Query("DELETE FROM scan_history WHERE id = :id")
    fun deleteScan(id: String): Int

    @Query("DELETE FROM scan_history")
    fun deleteAllScans(): Int
}


package com.example.memorize.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.memorize.data.entity.VisitRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface VisitRecordDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(visitRecord: VisitRecord): Long

    @Query("SELECT * FROM visit_records ORDER BY timestamp DESC")
    fun getAllVisits(): Flow<List<VisitRecord>>

    @Delete
    suspend fun delete(visitRecord: VisitRecord)

    @Query("DELETE FROM visit_records")
    suspend fun clearAll()
}

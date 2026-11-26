package com.example.memorize.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.memorize.data.entity.CulturalPoint
import kotlinx.coroutines.flow.Flow

@Dao
interface CulturalPointDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(culturalPoint: CulturalPoint): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(culturalPoints: List<CulturalPoint>)

    @Query("SELECT * FROM cultural_points")
    fun getAllPoints(): Flow<List<CulturalPoint>>

    @Query("SELECT * FROM cultural_points WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CulturalPoint?

    @Query("SELECT * FROM cultural_points WHERE beaconUuid = :uuid AND major = :major AND minor = :minor LIMIT 1")
    suspend fun getByBeacon(uuid: String, major: Int, minor: Int): CulturalPoint?

    @Query("SELECT * FROM cultural_points WHERE beaconUuid = :uuid LIMIT 1")
    suspend fun getByUuid(uuid: String): CulturalPoint?
}

package com.gokula.health.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CattleDao {
    @Query("SELECT * FROM cattle ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<Cattle>>

    @Query("SELECT * FROM cattle WHERE id = :id")
    fun observeById(id: Long): Flow<Cattle?>

    @Query("SELECT * FROM cattle WHERE id = :id")
    suspend fun getById(id: Long): Cattle?

    @Query("SELECT * FROM cattle")
    suspend fun getAllOnce(): List<Cattle>

    @Query("SELECT COUNT(*) FROM cattle WHERE earTag = :tag AND id != :excludeId")
    suspend fun countTag(tag: String, excludeId: Long): Int

    @Insert
    suspend fun insert(cattle: Cattle): Long

    @Update
    suspend fun update(cattle: Cattle)

    @Delete
    suspend fun delete(cattle: Cattle)
}

@Dao
interface MilkDao {
    @Query("SELECT * FROM milk_yield WHERE cattleId = :cattleId ORDER BY date DESC")
    fun observeForCattle(cattleId: Long): Flow<List<MilkYield>>

    @Query("SELECT COALESCE(SUM(morningMilk + eveningMilk), 0.0) FROM milk_yield WHERE date = :day")
    fun observeTotalForDay(day: Long): Flow<Double>

    // One entry per cattle per day: saving again on the same date replaces the old entry.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: MilkYield): Long

    @Delete
    suspend fun delete(entry: MilkYield)
}

@Dao
interface VaccinationDao {
    @Query("SELECT * FROM vaccination ORDER BY completed ASC, dateDue ASC")
    fun observeAll(): Flow<List<Vaccination>>

    @Query("SELECT * FROM vaccination WHERE cattleId = :cattleId ORDER BY completed ASC, dateDue ASC")
    fun observeForCattle(cattleId: Long): Flow<List<Vaccination>>

    @Query("SELECT * FROM vaccination WHERE cattleId = :cattleId")
    suspend fun getForCattle(cattleId: Long): List<Vaccination>

    @Query("SELECT * FROM vaccination WHERE completed = 0")
    suspend fun getPending(): List<Vaccination>

    @Query("SELECT COUNT(*) FROM vaccination WHERE completed = 0 AND dateDue <= :limitDay")
    fun observeDueCount(limitDay: Long): Flow<Int>

    @Query("SELECT DISTINCT cattleId FROM vaccination WHERE completed = 0 AND dateDue <= :limitDay")
    fun observeCattleIdsDue(limitDay: Long): Flow<List<Long>>

    @Insert
    suspend fun insert(vaccination: Vaccination): Long

    @Update
    suspend fun update(vaccination: Vaccination)

    @Delete
    suspend fun delete(vaccination: Vaccination)
}

@Dao
interface HealthDao {
    @Query("SELECT * FROM health_event ORDER BY date DESC")
    fun observeAll(): Flow<List<HealthEvent>>

    @Query("SELECT * FROM health_event WHERE cattleId = :cattleId ORDER BY date DESC")
    fun observeForCattle(cattleId: Long): Flow<List<HealthEvent>>

    @Insert
    suspend fun insert(event: HealthEvent): Long

    @Delete
    suspend fun delete(event: HealthEvent)
}

@Dao
interface HeatDao {
    @Query("SELECT * FROM heat_cycle ORDER BY lastEstrusDate DESC")
    fun observeAll(): Flow<List<HeatCycle>>

    @Query("SELECT * FROM heat_cycle WHERE cattleId = :cattleId ORDER BY lastEstrusDate DESC")
    fun observeForCattle(cattleId: Long): Flow<List<HeatCycle>>

    @Query("SELECT * FROM heat_cycle WHERE cattleId = :cattleId ORDER BY lastEstrusDate DESC LIMIT 1")
    suspend fun getLatestForCattle(cattleId: Long): HeatCycle?

    @Insert
    suspend fun insert(heat: HeatCycle): Long

    @Update
    suspend fun update(heat: HeatCycle)

    @Delete
    suspend fun delete(heat: HeatCycle)
}

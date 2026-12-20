package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.OdoCheckpointEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OdoCheckpointDao {
    @Query("SELECT * FROM odo_checkpoints ORDER BY timestamp DESC, odometer DESC, id DESC")
    fun getAllCheckpoints(): Flow<List<OdoCheckpointEntity>>

    @Query("SELECT * FROM odo_checkpoints ORDER BY timestamp DESC, odometer DESC, id DESC")
    suspend fun getAllCheckpointsList(): List<OdoCheckpointEntity>

    @Query("SELECT * FROM odo_checkpoints WHERE vehicleId = :vehicleId ORDER BY timestamp DESC, odometer DESC, id DESC")
    fun getCheckpointsForVehicle(vehicleId: Long): Flow<List<OdoCheckpointEntity>>

    @Query("SELECT * FROM odo_checkpoints WHERE vehicleId = :vehicleId ORDER BY timestamp ASC, odometer ASC, id ASC")
    suspend fun getCheckpointsForVehicleList(vehicleId: Long): List<OdoCheckpointEntity>

    @Query("SELECT * FROM odo_checkpoints WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): OdoCheckpointEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(checkpoint: OdoCheckpointEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(checkpoints: List<OdoCheckpointEntity>)

    @Update
    suspend fun update(checkpoint: OdoCheckpointEntity)

    @Delete
    suspend fun delete(checkpoint: OdoCheckpointEntity)

    @Query("DELETE FROM odo_checkpoints WHERE vehicleId = :vehicleId")
    suspend fun deleteByVehicleId(vehicleId: Long)

    @Query("DELETE FROM odo_checkpoints")
    suspend fun deleteAll()
}

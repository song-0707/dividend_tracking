package com.divitrack.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.divitrack.app.data.local.entity.DividendEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DividendDao {
    @Query("SELECT * FROM dividends ORDER BY paymentDate DESC, id DESC")
    fun observeAll(): Flow<List<DividendEntity>>

    @Query("SELECT * FROM dividends ORDER BY paymentDate DESC, id DESC")
    suspend fun getAllOnce(): List<DividendEntity>

    @Query("SELECT * FROM dividends WHERE status = 'UPCOMING' AND remindEnabled = 1 ORDER BY paymentDate ASC")
    suspend fun getUpcomingRemindableOnce(): List<DividendEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DividendEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<DividendEntity>)

    @Update
    suspend fun update(entity: DividendEntity)

    @Delete
    suspend fun delete(entity: DividendEntity)

    @Query("DELETE FROM dividends WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM dividends")
    suspend fun deleteAll()
}

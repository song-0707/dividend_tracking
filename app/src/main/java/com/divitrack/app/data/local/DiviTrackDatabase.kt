package com.divitrack.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.divitrack.app.data.local.dao.DividendDao
import com.divitrack.app.data.local.dao.HoldingDao
import com.divitrack.app.data.local.entity.DividendEntity
import com.divitrack.app.data.local.entity.HoldingEntity

@Database(
    entities = [HoldingEntity::class, DividendEntity::class],
    version = 1,
    exportSchema = false
)
@androidx.room.TypeConverters(Converters::class)
abstract class DiviTrackDatabase : RoomDatabase() {
    abstract fun holdingDao(): HoldingDao
    abstract fun dividendDao(): DividendDao

    companion object {
        @Volatile
        private var instance: DiviTrackDatabase? = null

        fun getInstance(context: Context): DiviTrackDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DiviTrackDatabase::class.java,
                    "divitrack.db"
                ).build().also { instance = it }
            }
        }
    }
}

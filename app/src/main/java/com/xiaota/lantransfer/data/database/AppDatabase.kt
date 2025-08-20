package com.xiaota.lantransfer.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.xiaota.lantransfer.data.models.ConnectionHistory

@Database(
    entities = [ConnectionHistory::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    
    abstract fun connectionHistoryDao(): ConnectionHistoryDao
    
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "lan_transfer_database"
                )
                .fallbackToDestructiveMigration() // 简单的数据库迁移策略，重置数据库
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

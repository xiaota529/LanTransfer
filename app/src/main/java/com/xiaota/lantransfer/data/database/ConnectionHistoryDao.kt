package com.xiaota.lantransfer.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import com.xiaota.lantransfer.data.models.ConnectionHistory

@Dao
interface ConnectionHistoryDao {
    
    @Query("SELECT * FROM connection_history ORDER BY lastMessageTime DESC")
    fun getAllHistory(): Flow<List<ConnectionHistory>>
    
    @Query("SELECT * FROM connection_history WHERE ipAddress = :ipAddress LIMIT 1")
    suspend fun getHistoryByIp(ipAddress: String): ConnectionHistory?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: ConnectionHistory): Long
    
    @Update
    suspend fun updateHistory(history: ConnectionHistory)
    
    @Delete
    suspend fun deleteHistory(history: ConnectionHistory)
    
    @Query("DELETE FROM connection_history WHERE ipAddress = :ipAddress")
    suspend fun deleteHistoryByIp(ipAddress: String)
    
    @Query("DELETE FROM connection_history")
    suspend fun deleteAllHistory()
}

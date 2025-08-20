package com.xiaota.lantransfer.data.repositories

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.xiaota.lantransfer.data.database.AppDatabase
import com.xiaota.lantransfer.data.models.ConnectionHistory
import com.xiaota.lantransfer.data.models.ConnectionType

class ConnectionHistoryManager(context: Context) {
    
    private val database = AppDatabase.getDatabase(context)
    private val dao = database.connectionHistoryDao()
    
    // 获取所有连接历史
    fun getAllHistory(): Flow<List<ConnectionHistory>> {
        return dao.getAllHistory()
    }
    
    // 根据IP地址获取历史记录
    suspend fun getHistoryByIp(ipAddress: String): ConnectionHistory? {
        return dao.getHistoryByIp(ipAddress)
    }
    
    // 添加新的连接历史
    suspend fun addConnectionHistory(
        deviceName: String,
        ipAddress: String,
        connectionType: ConnectionType
    ) {
        try {
            val existingHistory = dao.getHistoryByIp(ipAddress)
            if (existingHistory == null) {
                // 创建新的历史记录
                val history = ConnectionHistory(
                    deviceName = deviceName,
                    ipAddress = ipAddress,
                    lastMessageTime = System.currentTimeMillis(),
                    lastMessageContent = "开始聊天",
                    messageCount = 0,
                    connectionType = connectionType
                )
                dao.insertHistory(history)
                Log.d("ConnectionHistoryManager", "Added new connection history for $ipAddress")
            }
        } catch (e: Exception) {
            Log.e("ConnectionHistoryManager", "Error adding connection history: ${e.message}", e)
        }
    }
    
    // 更新最后消息信息
    suspend fun updateLastMessage(
        ipAddress: String,
        messageContent: String,
        messageCount: Int
    ) {
        try {
            val existingHistory = dao.getHistoryByIp(ipAddress)
            existingHistory?.let { history ->
                val updatedHistory = history.copy(
                    lastMessageTime = System.currentTimeMillis(),
                    lastMessageContent = messageContent,
                    messageCount = messageCount
                )
                dao.updateHistory(updatedHistory)
                Log.d("ConnectionHistoryManager", "Updated last message for $ipAddress")
            }
        } catch (e: Exception) {
            Log.e("ConnectionHistoryManager", "Error updating last message: ${e.message}", e)
        }
    }
    
    // 删除连接历史
    suspend fun deleteHistory(history: ConnectionHistory) {
        try {
            dao.deleteHistory(history)
            Log.d("ConnectionHistoryManager", "Deleted connection history for ${history.ipAddress}")
        } catch (e: Exception) {
            Log.e("ConnectionHistoryManager", "Error deleting history: ${e.message}", e)
        }
    }
    
    // 根据IP删除历史记录
    suspend fun deleteHistoryByIp(ipAddress: String) {
        try {
            dao.deleteHistoryByIp(ipAddress)
            Log.d("ConnectionHistoryManager", "Deleted connection history for $ipAddress")
        } catch (e: Exception) {
            Log.e("ConnectionHistoryManager", "Error deleting history by IP: ${e.message}", e)
        }
    }
    
    // 清空所有历史记录
    suspend fun clearAllHistory() {
        try {
            dao.deleteAllHistory()
            Log.d("ConnectionHistoryManager", "Cleared all connection history")
        } catch (e: Exception) {
            Log.e("ConnectionHistoryManager", "Error clearing history: ${e.message}", e)
        }
    }
}

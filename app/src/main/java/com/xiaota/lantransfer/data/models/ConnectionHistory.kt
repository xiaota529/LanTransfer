package com.xiaota.lantransfer.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "connection_history")
data class ConnectionHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val deviceName: String,
    val ipAddress: String,
    val lastMessageTime: Long,
    val lastMessageContent: String,
    val messageCount: Int,
    val connectionType: ConnectionType, // 手动连接或设备发现
    val createdAt: Long = System.currentTimeMillis()
)

enum class ConnectionType {
    MANUAL_CONNECTION,    // 手动IP连接
    DEVICE_DISCOVERY,     // 设备发现连接
    QR_CODE_SCAN         // 二维码扫描连接
}

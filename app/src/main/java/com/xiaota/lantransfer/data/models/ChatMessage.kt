package com.xiaota.lantransfer.data.models

import java.io.Serializable

data class ChatMessage(
    val id: String = System.currentTimeMillis().toString(),
    val senderIp: String,
    val receiverIp: String,
    val messageType: MessageType,
    val content: String, // 文本内容或文件路径
    val fileName: String? = null, // 文件名（仅文件类型）
    val fileSize: Long? = null, // 文件大小（仅文件类型）
    val timestamp: Long = System.currentTimeMillis(),
    val isFromMe: Boolean = false
) : Serializable

enum class MessageType : Serializable {
    TEXT,
    FILE
}

enum class MessageStatus : Serializable {
    SENDING,
    SENT,
    RECEIVED,
    FAILED
}

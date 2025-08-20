package com.xiaota.lantransfer.data.models

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import java.io.Serializable

/**
 * 统一的消息格式，支持JSON序列化和反序列化
 */
data class MessageFormat(
    @SerializedName("id")
    val id: String = System.currentTimeMillis().toString(),
    
    @SerializedName("sender_ip")
    val senderIp: String,
    
    @SerializedName("receiver_ip")
    val receiverIp: String,
    
    @SerializedName("message_type")
    val messageType: String, // "TEXT", "FILE"
    
    @SerializedName("content")
    val content: String,
    
    @SerializedName("file_name")
    val fileName: String? = null,
    
    @SerializedName("file_size")
    val fileSize: Long? = null,
    
    @SerializedName("timestamp")
    val timestamp: Long = System.currentTimeMillis(),
    
    @SerializedName("is_from_me")
    val isFromMe: Boolean = false,
    
    @SerializedName("status")
    val status: String = "SENT" // "SENDING", "SENT", "RECEIVED", "FAILED"
) : Serializable {
    
    companion object {
        private val gson = Gson()
        
        /**
         * 将ChatMessage转换为MessageFormat
         */
        fun fromChatMessage(chatMessage: ChatMessage): MessageFormat {
            return MessageFormat(
                id = chatMessage.id,
                senderIp = chatMessage.senderIp,
                receiverIp = chatMessage.receiverIp,
                messageType = chatMessage.messageType.name,
                content = chatMessage.content,
                fileName = chatMessage.fileName,
                fileSize = chatMessage.fileSize,
                timestamp = chatMessage.timestamp,
                isFromMe = chatMessage.isFromMe
            )
        }
        
        /**
         * 将MessageFormat转换为ChatMessage
         */
        fun toChatMessage(messageFormat: MessageFormat): ChatMessage {
            return ChatMessage(
                id = messageFormat.id,
                senderIp = messageFormat.senderIp,
                receiverIp = messageFormat.receiverIp,
                messageType = MessageType.valueOf(messageFormat.messageType),
                content = messageFormat.content,
                fileName = messageFormat.fileName,
                fileSize = messageFormat.fileSize,
                timestamp = messageFormat.timestamp,
                isFromMe = messageFormat.isFromMe
            )
        }
        
        /**
         * 将对象序列化为JSON字符串
         */
        fun toJson(obj: Any): String {
            return gson.toJson(obj)
        }
        
        /**
         * 将JSON字符串反序列化为MessageFormat对象
         */
        fun fromJson(json: String): MessageFormat? {
            return try {
                gson.fromJson(json, MessageFormat::class.java)
            } catch (e: Exception) {
                null
            }
        }
        
        /**
         * 创建简单的文本消息格式
         */
        fun createTextMessage(senderIp: String, receiverIp: String, content: String, isFromMe: Boolean = false): MessageFormat {
            return MessageFormat(
                senderIp = senderIp,
                receiverIp = receiverIp,
                messageType = "TEXT",
                content = content,
                isFromMe = isFromMe
            )
        }
        
        /**
         * 创建文件消息格式
         */
        fun createFileMessage(
            senderIp: String, 
            receiverIp: String, 
            content: String, 
            fileName: String, 
            fileSize: Long, 
            isFromMe: Boolean = false
        ): MessageFormat {
            return MessageFormat(
                senderIp = senderIp,
                receiverIp = receiverIp,
                messageType = "FILE",
                content = content,
                fileName = fileName,
                fileSize = fileSize,
                isFromMe = isFromMe
            )
        }
    }
}

/**
 * Web请求的消息格式
 */
data class WebRequestMessage(
    @SerializedName("message")
    val message: String,
    
    @SerializedName("timestamp")
    val timestamp: Long = System.currentTimeMillis(),
    
    @SerializedName("sender")
    val sender: String = "web",
    
    @SerializedName("message_type")
    val messageType: String = "TEXT"
) {
    companion object {
        private val gson = Gson()
        
        fun fromJson(json: String): WebRequestMessage? {
            return try {
                gson.fromJson(json, WebRequestMessage::class.java)
            } catch (e: Exception) {
                null
            }
        }
        
        fun toJson(request: WebRequestMessage): String {
            return gson.toJson(request)
        }
    }
}

/**
 * Web响应的消息格式
 */
data class WebResponseMessage(
    @SerializedName("status")
    val status: String, // "success", "error"
    
    @SerializedName("message")
    val message: String,
    
    @SerializedName("data")
    val data: Any? = null
) {
    companion object {
        private val gson = Gson()
        
        fun toJson(response: WebResponseMessage): String {
            return gson.toJson(response)
        }
        
        fun fromJson(json: String): WebResponseMessage? {
            return try {
                gson.fromJson(json, WebResponseMessage::class.java)
            } catch (e: Exception) {
                null
            }
        }
    }
}

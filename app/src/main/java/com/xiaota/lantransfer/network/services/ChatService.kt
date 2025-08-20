package com.xiaota.lantransfer.network.services

import android.content.Context
import android.os.Environment
import android.util.Log
import kotlinx.coroutines.*
import java.io.*
import java.net.*
import java.util.concurrent.ConcurrentHashMap
import com.xiaota.lantransfer.data.models.*

class ChatService(private val context: Context) {
    
    companion object {
        private const val TAG = "ChatService"
        private const val CHAT_PORT = 8080  // 使用更常用的端口
        private const val FILE_PORT = 8081  // 使用更常用的端口
        private const val BUFFER_SIZE = 8192
        
        // 获取公共Download目录
        private fun getPublicDownloadsDir(): File? {
            return try {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadsDir.exists()) {
                    downloadsDir.mkdirs()
                }
                downloadsDir
            } catch (e: Exception) {
                Log.e(TAG, "无法创建公共Download目录: ${e.message}")
                null
            }
        }
        
        // 获取文件保存路径说明
        fun getFileSavePathInfo(context: Context): String {
            val downloadsDir = getPublicDownloadsDir()
            return if (downloadsDir != null) {
                File(downloadsDir, "LanTransfer").absolutePath
            } else {
                "无法获取下载目录"
            }
        }
    }
    
    private var chatServerJob: Job? = null
    private var fileServerJob: Job? = null
    private val messageCallbacks = mutableListOf<(ChatMessage) -> Unit>()
    private val fileCallbacks = mutableListOf<(String, String, Long, String) -> Unit>()
    private var isChatServerRunning = false
    private var isFileServerRunning = false
    
    fun startChatServer() {
        stopChatServer()
        
        chatServerJob = CoroutineScope(Dispatchers.IO).launch {
            try {
                // 尝试绑定到所有网络接口
                val serverSocket = ServerSocket()
                serverSocket.reuseAddress = true
                serverSocket.bind(InetSocketAddress("0.0.0.0", CHAT_PORT))
                
                isChatServerRunning = true
                Log.d(TAG, "Chat server started successfully on port $CHAT_PORT")
                Log.d(TAG, "Local IP: ${getLocalIpAddress()}")
                Log.d(TAG, "Server bound to: ${serverSocket.inetAddress?.hostAddress}:${serverSocket.localPort}")
                
                while (true) {
                    try {
                        Log.d(TAG, "Waiting for chat client connection...")
                        val clientSocket = serverSocket.accept()
                        Log.d(TAG, "Chat client connected from: ${clientSocket.inetAddress.hostAddress}")
                        handleChatClient(clientSocket)
                    } catch (e: Exception) {
                        Log.e(TAG, "Chat client error: ${e.message}")
                        break
                    }
                }
            } catch (e: Exception) {
                isChatServerRunning = false
                Log.e(TAG, "Failed to start chat server on port $CHAT_PORT: ${e.message}", e)
                // 尝试备用端口
                tryStartChatServerOnBackupPort()
            }
        }
        
        fileServerJob = CoroutineScope(Dispatchers.IO).launch {
            try {
                // 尝试绑定到所有网络接口
                val serverSocket = ServerSocket()
                serverSocket.reuseAddress = true
                serverSocket.bind(InetSocketAddress("0.0.0.0", FILE_PORT))
                
                isFileServerRunning = true
                Log.d(TAG, "File server started successfully on port $FILE_PORT")
                
                while (true) {
                    try {
                        val clientSocket = serverSocket.accept()
                        Log.d(TAG, "File client connected from: ${clientSocket.inetAddress.hostAddress}")
                        handleFileClient(clientSocket)
                    } catch (e: Exception) {
                        Log.e(TAG, "File client error: ${e.message}")
                        break
                    }
                }
            } catch (e: Exception) {
                isFileServerRunning = false
                Log.e(TAG, "Failed to start file server on port $FILE_PORT: ${e.message}", e)
                // 尝试备用端口
                tryStartFileServerOnBackupPort()
            }
        }
    }
    
    private suspend fun tryStartChatServerOnBackupPort() {
        val backupPorts = listOf(8082, 8085, 8086, 8087)  // 移除8083和8084，避免与WebServerService冲突
        for (port in backupPorts) {
            try {
                val serverSocket = ServerSocket()
                serverSocket.reuseAddress = true
                serverSocket.bind(InetSocketAddress("0.0.0.0", port))
                
                Log.d(TAG, "Chat server started on backup port $port")
                
                while (true) {
                    try {
                        val clientSocket = serverSocket.accept()
                        Log.d(TAG, "Chat client connected from: ${clientSocket.inetAddress.hostAddress}")
                        handleChatClient(clientSocket)
                    } catch (e: Exception) {
                        Log.e(TAG, "Chat client error: ${e.message}")
                        break
                    }
                }
                break
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start chat server on backup port $port: ${e.message}")
            }
        }
    }
    
    private suspend fun tryStartFileServerOnBackupPort() {
        val backupPorts = listOf(8088, 8089, 8090, 8091)  // 调整端口范围，避免与WebServerService冲突
        for (port in backupPorts) {
            try {
                val serverSocket = ServerSocket()
                serverSocket.reuseAddress = true
                serverSocket.bind(InetSocketAddress("0.0.0.0", port))
                
                Log.d(TAG, "File server started on backup port $port")
                
                while (true) {
                    try {
                        val clientSocket = serverSocket.accept()
                        Log.d(TAG, "File client connected from: ${clientSocket.inetAddress.hostAddress}")
                        handleFileClient(clientSocket)
                    } catch (e: Exception) {
                        Log.e(TAG, "File client error: ${e.message}")
                        break
                    }
                }
                break
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start file server on backup port $port: ${e.message}")
            }
        }
    }
    
    fun stopChatServer() {
        chatServerJob?.cancel()
        fileServerJob?.cancel()
        isChatServerRunning = false
        isFileServerRunning = false
    }
    
    fun isServerRunning(): Boolean {
        return isChatServerRunning && isFileServerRunning
    }
    
    fun getServerStatus(): String {
        return "Chat: ${if (isChatServerRunning) "Running" else "Stopped"}, File: ${if (isFileServerRunning) "Running" else "Stopped"}"
    }
    
    private suspend fun handleChatClient(clientSocket: Socket) {
        withContext(Dispatchers.IO) {
            try {
                Log.d(TAG, "Handling chat client from ${clientSocket.inetAddress.hostAddress}")
                clientSocket.soTimeout = 10000 // 10秒超时
                
                val inputStream = clientSocket.getInputStream()
                val bufferedReader = BufferedReader(InputStreamReader(inputStream, "UTF-8"))
                
                // 尝试读取第一行来判断消息格式
                val firstLine = bufferedReader.readLine()
                if (firstLine == null) {
                    Log.w(TAG, "Empty message received")
                    clientSocket.close()
                    return@withContext
                }
                
                Log.d(TAG, "First line received: '$firstLine'")
                
                var message: ChatMessage? = null
                
                // 检查是否是JSON格式
                if (firstLine.trim().startsWith("{")) {
                    // JSON格式消息
                    try {
                        val jsonBuilder = StringBuilder(firstLine)
                        var line: String?
                        while (bufferedReader.readLine().also { line = it } != null) {
                            jsonBuilder.append(line)
                        }
                        val jsonString = jsonBuilder.toString()
                        Log.d(TAG, "Received JSON message: $jsonString")
                        
                        val messageFormat = MessageFormat.fromJson(jsonString)
                        if (messageFormat != null) {
                            message = MessageFormat.toChatMessage(messageFormat)
                            Log.d(TAG, "JSON message parsed successfully")
                        } else {
                            Log.e(TAG, "Failed to parse JSON message")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error parsing JSON message: ${e.message}", e)
                    }
                } else {
                    // 尝试Java序列化格式（向后兼容）
                    try {
                        val objectInputStream = ObjectInputStream(ByteArrayInputStream(firstLine.toByteArray() + inputStream.readAllBytes()))
                        message = objectInputStream.readObject() as ChatMessage
                        Log.d(TAG, "Java serialized message parsed successfully")
                    } catch (e: Exception) {
                        Log.e(TAG, "Error parsing Java serialized message: ${e.message}", e)
                    }
                }
                
                if (message != null) {
                    Log.d(TAG, "Received message from ${message.senderIp}: ${message.content}")
                    Log.d(TAG, "Message type: ${message.messageType}, timestamp: ${message.timestamp}")
                    
                    messageCallbacks.forEach { it(message) }
                } else {
                    Log.e(TAG, "Failed to parse message in any format")
                }
                
                clientSocket.close()
                Log.d(TAG, "Chat client connection closed")
            } catch (e: Exception) {
                Log.e(TAG, "Handle chat client error: ${e.message}", e)
            }
        }
    }
    
    private suspend fun handleFileClient(clientSocket: Socket) {
        withContext(Dispatchers.IO) {
            try {
                clientSocket.soTimeout = 30000 // 30秒超时
                val inputStream = clientSocket.getInputStream()
                val dataInputStream = DataInputStream(inputStream)
                
                // 读取文件信息
                val fileName = dataInputStream.readUTF()
                val fileSize = dataInputStream.readLong()
                
                Log.d(TAG, "Receiving file: $fileName, size: $fileSize")
                
                // 创建文件 - 保存到公共Download目录
                val downloadsDir = getPublicDownloadsDir() ?: return@withContext
                
                // 创建应用专属子目录
                val appDownloadsDir = File(downloadsDir, "LanTransfer")
                if (!appDownloadsDir.exists()) {
                    appDownloadsDir.mkdirs()
                }
                
                // 处理文件名冲突
                var finalFileName = fileName
                var counter = 1
                var file = File(appDownloadsDir, finalFileName)
                while (file.exists()) {
                    val nameWithoutExt = fileName.substringBeforeLast(".", fileName)
                    val extension = fileName.substringAfterLast(".", "")
                    finalFileName = if (extension.isNotEmpty()) {
                        "${nameWithoutExt}_$counter.$extension"
                    } else {
                        "${nameWithoutExt}_$counter"
                    }
                    file = File(appDownloadsDir, finalFileName)
                    counter++
                }
                val fileOutputStream = FileOutputStream(file)
                
                // 接收文件数据
                val buffer = ByteArray(BUFFER_SIZE)
                var bytesRead: Int = 0
                var totalBytesRead = 0L
                
                while (totalBytesRead < fileSize && 
                       dataInputStream.read(buffer).also { bytesRead = it } != -1) {
                    fileOutputStream.write(buffer, 0, bytesRead)
                    totalBytesRead += bytesRead
                    
                    if (totalBytesRead % (BUFFER_SIZE * 10) == 0L) {
                        Log.d(TAG, "Received $totalBytesRead/$fileSize bytes (${(totalBytesRead.toFloat() / fileSize * 100).toInt()}%)")
                    }
                }
                
                fileOutputStream.flush()
                fileOutputStream.close()
                clientSocket.close()
                
                Log.d(TAG, "File received and saved to: ${file.absolutePath}")
                Log.d(TAG, "File size: ${file.length()} bytes")
                val senderIp = clientSocket.inetAddress.hostAddress
                Log.d(TAG, "File sender IP: $senderIp")
                fileCallbacks.forEach { it(finalFileName, file.absolutePath, fileSize, senderIp) }
                
            } catch (e: Exception) {
                Log.e(TAG, "Handle file client error: ${e.message}", e)
            }
        }
    }
    
    fun sendTextMessage(receiverIp: String, text: String, onResult: (Boolean) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d(TAG, "Attempting to send text message to $receiverIp:$CHAT_PORT")
                val message = ChatMessage(
                    senderIp = getLocalIpAddress(),
                    receiverIp = receiverIp,
                    messageType = MessageType.TEXT,
                    content = text,
                    isFromMe = true
                )
                
                Log.d(TAG, "Connecting to $receiverIp:$CHAT_PORT")
                val socket = Socket(receiverIp, CHAT_PORT)
                socket.soTimeout = 10000 // 10秒超时
                Log.d(TAG, "Connected to $receiverIp:$CHAT_PORT, sending message: $text")
                
                // 使用JSON格式发送消息
                val messageFormat = MessageFormat.fromChatMessage(message)
                val jsonMessage = MessageFormat.toJson(messageFormat)
                Log.d(TAG, "Sending JSON message: $jsonMessage")
                
                val outputStream = socket.getOutputStream()
                val writer = PrintWriter(OutputStreamWriter(outputStream, "UTF-8"), true)
                writer.println(jsonMessage)
                writer.flush()
                socket.close()
                
                Log.d(TAG, "Text message sent successfully to $receiverIp")
                onResult(true)
            } catch (e: Exception) {
                Log.e(TAG, "Send text message error to $receiverIp: ${e.message}", e)
                onResult(false)
            }
        }
    }
    
    fun sendFile(receiverIp: String, filePath: String, onProgress: (Float) -> Unit, onResult: (Boolean) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val file = File(filePath)
                if (!file.exists()) {
                    Log.e(TAG, "File does not exist: $filePath")
                    onResult(false)
                    return@launch
                }
                
                Log.d(TAG, "Connecting to $receiverIp:$FILE_PORT for file transfer")
                val socket = Socket(receiverIp, FILE_PORT)
                socket.soTimeout = 30000 // 30秒超时
                Log.d(TAG, "Connected to $receiverIp:$FILE_PORT")
                
                val outputStream = socket.getOutputStream()
                val dataOutputStream = DataOutputStream(outputStream)
                
                // 发送文件信息
                Log.d(TAG, "Sending file info: ${file.name}, size: ${file.length()}")
                dataOutputStream.writeUTF(file.name)
                dataOutputStream.writeLong(file.length())
                dataOutputStream.flush()
                
                // 发送文件数据
                val fileInputStream = FileInputStream(file)
                val buffer = ByteArray(BUFFER_SIZE)
                var bytesRead: Int = 0
                var totalBytesSent = 0L
                
                while (fileInputStream.read(buffer).also { bytesRead = it } != -1) {
                    outputStream.write(buffer, 0, bytesRead)
                    totalBytesSent += bytesRead
                    
                    val progress = totalBytesSent.toFloat() / file.length()
                    onProgress(progress)
                    
                    if (totalBytesSent % (BUFFER_SIZE * 10) == 0L) {
                        Log.d(TAG, "Sent $totalBytesSent/${file.length()} bytes (${(progress * 100).toInt()}%)")
                    }
                }
                
                outputStream.flush()
                fileInputStream.close()
                socket.close()
                
                Log.d(TAG, "File sent successfully to $receiverIp: ${file.name}")
                onResult(true)
                
            } catch (e: Exception) {
                Log.e(TAG, "Send file error: ${e.message}", e)
                onResult(false)
            }
        }
    }
    
    fun onMessageReceived(callback: (ChatMessage) -> Unit) {
        messageCallbacks.add(callback)
    }
    
    fun onFileReceived(callback: (String, String, Long, String) -> Unit) {
        fileCallbacks.add(callback)
    }
    
    fun testConnection(targetIp: String, onResult: (Boolean) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d(TAG, "Testing connection to $targetIp")
                
                // 首先测试基本网络连通性
                val inetAddress = InetAddress.getByName(targetIp)
                val isReachable = inetAddress.isReachable(5000)
                Log.d(TAG, "Basic connectivity test result: $isReachable")
                
                if (!isReachable) {
                    Log.e(TAG, "Target IP $targetIp is not reachable")
                    onResult(false)
                    return@launch
                }
                
                // 测试聊天端口
                var chatPortOpen = false
                try {
                    val chatSocket = Socket()
                    chatSocket.connect(InetSocketAddress(targetIp, CHAT_PORT), 5000)
                    chatSocket.close()
                    chatPortOpen = true
                    Log.d(TAG, "Chat port $CHAT_PORT is open on $targetIp")
                } catch (e: Exception) {
                    Log.d(TAG, "Chat port $CHAT_PORT is not open on $targetIp: ${e.message}")
                }
                
                // 测试文件端口
                var filePortOpen = false
                try {
                    val fileSocket = Socket()
                    fileSocket.connect(InetSocketAddress(targetIp, FILE_PORT), 5000)
                    fileSocket.close()
                    filePortOpen = true
                    Log.d(TAG, "File port $FILE_PORT is open on $targetIp")
                } catch (e: Exception) {
                    Log.d(TAG, "File port $FILE_PORT is not open on $targetIp: ${e.message}")
                }
                
                // 只要有一个端口开放就认为连接成功
                val connectionSuccess = chatPortOpen || filePortOpen
                Log.d(TAG, "Connection test result: $connectionSuccess (chat: $chatPortOpen, file: $filePortOpen)")
                onResult(connectionSuccess)
                
            } catch (e: Exception) {
                Log.e(TAG, "Connection test failed to $targetIp: ${e.message}", e)
                onResult(false)
            }
        }
    }
    
    private fun getLocalIpAddress(): String {
        try {
            val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager
            val wifiInfo = wifiManager.connectionInfo
            val ipAddress = wifiInfo.ipAddress
            return String.format(
                "%d.%d.%d.%d",
                ipAddress and 0xff,
                ipAddress shr 8 and 0xff,
                ipAddress shr 16 and 0xff,
                ipAddress shr 24 and 0xff
            )
        } catch (e: Exception) {
            return "127.0.0.1"
        }
    }
}

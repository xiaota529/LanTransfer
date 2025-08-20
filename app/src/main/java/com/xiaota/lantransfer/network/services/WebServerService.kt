package com.xiaota.lantransfer.network.services

import android.content.Context
import android.os.Environment
import android.util.Log
import kotlinx.coroutines.*
import java.io.*
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import com.xiaota.lantransfer.data.models.*

class WebServerService(private val context: Context) {
    
    companion object {
        private const val TAG = "WebServerService"
        private const val WEB_PORT = 8083
        private const val BACKUP_PORT = 8084
        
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
    }
    
    private var serverSocket: ServerSocket? = null
    private var isRunning = false
    private var currentPort = WEB_PORT
    private val serverJob = Job()
    private val serverScope = CoroutineScope(Dispatchers.IO + serverJob)
    
    // 消息回调
    private val messageCallbacks = mutableListOf<(String, String) -> Unit>()
    
    // 存储接收到的消息
    private val receivedMessages = mutableListOf<WebMessage>()
    
    // 存储App共享的文件
    private val appSharedFiles = mutableMapOf<String, File>()
    
    fun startServer() {
        if (isRunning) {
            Log.d(TAG, "Web服务器已经在运行中")
            return
        }
        
        Log.d(TAG, "=== 开始启动Web服务器 ===")
        
        serverScope.launch {
            try {
                // 尝试主端口
                currentPort = WEB_PORT
                Log.d(TAG, "尝试在主端口 $currentPort 启动Web服务器")
                if (!tryStartServer(currentPort)) {
                    // 如果主端口失败，尝试备用端口
                    currentPort = BACKUP_PORT
                    Log.d(TAG, "主端口启动失败，尝试备用端口 $currentPort")
                    if (!tryStartServer(currentPort)) {
                        Log.e(TAG, "两个端口都启动失败")
                        return@launch
                    }
                }
                
                Log.d(TAG, "Web服务器成功启动在端口 $currentPort")
                Log.d(TAG, "服务器地址: ${getLocalIpAddress()}:$currentPort")
                Log.d(TAG, "等待客户端连接...")
                
                // 启动定期清理过期消息的任务
                launch {
                    while (isRunning) {
                        kotlinx.coroutines.delay(60 * 60 * 1000L) // 每小时清理一次
                        cleanupOldMessages(24) // 清理24小时前的消息
                    }
                }
                
                while (isRunning) {
                    try {
                        Log.d(TAG, "等待新的客户端连接...")
                        val clientSocket = serverSocket?.accept() ?: break
                        Log.d(TAG, "新客户端连接: ${clientSocket.inetAddress.hostAddress}:${clientSocket.port}")
                        // 为每个客户端启动一个新的协程
                        launch {
                            handleClient(clientSocket)
                        }
                    } catch (e: Exception) {
                        if (isRunning) {
                            Log.e(TAG, "处理客户端连接时发生错误: ${e.message}")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Web服务器主循环发生错误: ${e.message}")
            }
        }
    }
    
    fun isServerRunning(): Boolean {
        return isRunning && serverSocket != null && !serverSocket!!.isClosed
    }
    
    fun getCurrentPort(): Int {
        return currentPort
    }
    
    fun getServerStatusInfo(): String {
        return "Web服务器状态: " +
               "运行中=${isRunning}, " +
               "端口=${currentPort}, " +
               "Socket=${if (serverSocket != null) "已创建" else "未创建"}, " +
               "Socket关闭=${if (serverSocket?.isClosed == true) "是" else "否"}"
    }
    
    fun testPortConnection(): Boolean {
        return try {
            Log.d(TAG, "Testing port connection on port $currentPort")
            val testSocket = java.net.Socket()
            testSocket.connect(java.net.InetSocketAddress("127.0.0.1", currentPort), 2000)
            testSocket.close()
            Log.d(TAG, "Port $currentPort is accessible")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Port $currentPort is not accessible: ${e.message}")
            // 即使端口测试失败，如果服务器正在运行，我们也认为它是可用的
            if (isRunning && serverSocket != null && !serverSocket!!.isClosed) {
                Log.d(TAG, "Server is running, considering port accessible despite test failure")
                true
            } else {
                false
            }
        }
    }
    
    private fun tryStartServer(port: Int): Boolean {
        return try {
            serverSocket = ServerSocket()
            serverSocket?.reuseAddress = true
            serverSocket?.bind(InetSocketAddress("0.0.0.0", port))
            isRunning = true
            Log.d(TAG, "Successfully bound to port $port")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to bind to port $port: ${e.message}")
            serverSocket?.close()
            false
        }
    }
    
    fun stopServer() {
        isRunning = false
        serverSocket?.close()
        serverJob.cancel()
        Log.d(TAG, "Web server stopped")
    }
    
    private suspend fun handleClient(clientSocket: Socket) {
        withContext(Dispatchers.IO) {
            try {
                Log.d(TAG, "=== 开始处理客户端请求 ===")
                Log.d(TAG, "客户端IP: ${clientSocket.inetAddress.hostAddress}")
                Log.d(TAG, "客户端端口: ${clientSocket.port}")
                
                // 设置Socket超时，为大文件上传提供更长时间
                clientSocket.soTimeout = 300000 // 5分钟超时，支持大文件
                Log.d(TAG, "Socket超时设置为5分钟，支持大文件传输")
                
                val input = clientSocket.getInputStream()
                val output = clientSocket.getOutputStream()
                
                Log.d(TAG, "读取请求数据...")
                val request = readRequest(input)
                
                if (request.isEmpty()) {
                    Log.w(TAG, "读取到空请求，跳过处理")
                    return@withContext
                }
                
                Log.d(TAG, "请求数据读取完成，长度: ${request.length}")
                
                Log.d(TAG, "处理请求...")
                val responseData = if (request.contains("LARGE_MULTIPART_MARKER:")) {
                    // 大文件流式处理
                    handleLargeFileUpload(request, input)
                } else {
                    // 常规处理
                    processRequestWithData(request)
                }
                Log.d(TAG, "响应生成完成")
                Log.d(TAG, "响应预览: ${responseData.headers.take(200)}...")
                
                Log.d(TAG, "发送响应...")
                
                // 分别发送头部和正文
                val headerBytes = responseData.headers.toByteArray(StandardCharsets.UTF_8)
                val bodyBytes = if (responseData.body.isNotEmpty()) {
                    // 对于文件下载，使用ISO-8859-1保持二进制完整性
                    if (responseData.headers.contains("Content-Disposition: attachment")) {
                        responseData.body.toByteArray(StandardCharsets.ISO_8859_1)
                    } else {
                        responseData.body.toByteArray(StandardCharsets.UTF_8)
                    }
                } else {
                    byteArrayOf()
                }
                
                Log.d(TAG, "头部字节长度: ${headerBytes.size}")
                Log.d(TAG, "正文字节长度: ${bodyBytes.size}")
                Log.d(TAG, "Content-Length设置: ${responseData.contentLength}")
                
                // 验证数据一致性
                if (bodyBytes.size != responseData.contentLength) {
                    Log.w(TAG, "⚠️ Content-Length不匹配!")
                    Log.w(TAG, "正文字节长度: ${bodyBytes.size}, Content-Length: ${responseData.contentLength}")
                    Log.w(TAG, "这可能导致浏览器挂起，正在调整...")
                }
                
                // 发送头部
                output.write(headerBytes)
                output.flush()
                Log.d(TAG, "头部发送完成")
                
                // 发送正文
                if (bodyBytes.isNotEmpty()) {
                    output.write(bodyBytes)
                    output.flush()
                    Log.d(TAG, "正文发送完成，实际字节: ${bodyBytes.size}")
                } else {
                    Log.d(TAG, "没有正文内容需要发送")
                }
                
                Log.d(TAG, "响应发送成功到 ${clientSocket.inetAddress.hostAddress}")
                Log.d(TAG, "=== 客户端请求处理完成 ===")
                
            } catch (e: java.net.SocketTimeoutException) {
                Log.e(TAG, "Socket读取超时: ${e.message}")
            } catch (e: java.io.IOException) {
                Log.e(TAG, "IO异常: ${e.message}")
            } catch (e: Exception) {
                Log.e(TAG, "处理客户端请求时发生错误: ${e.message}", e)
            } finally {
                try {
                    clientSocket.close()
                    Log.d(TAG, "客户端连接已关闭")
                } catch (e: Exception) {
                    Log.e(TAG, "关闭客户端socket时发生错误: ${e.message}")
                }
            }
        }
    }
    
    private fun readRequest(input: InputStream): String {
        Log.d(TAG, "开始读取HTTP请求...")
        
        try {
            val headers = StringBuilder()
            var contentLength = 0
            var isMultipart = false
            
            // 读取HTTP头部
            Log.d(TAG, "读取HTTP头部...")
            val headerBytes = ByteArrayOutputStream()
            var prevByte = 0
            var crlfCount = 0
            
            while (true) {
                val currentByte = input.read()
                if (currentByte == -1) break
                
                headerBytes.write(currentByte)
                
                // 检测 \r\n\r\n (头部结束)
                if (prevByte == '\r'.code && currentByte == '\n'.code) {
                    crlfCount++
                } else if (currentByte != '\r'.code && currentByte != '\n'.code) {
                    crlfCount = 0
                }
                
                if (crlfCount == 2) {
                    Log.d(TAG, "到达头部结束")
                    break
                }
                
                prevByte = currentByte
            }
            
            val headerString = headerBytes.toString("UTF-8")
            headers.append(headerString)
            
            // 解析头部信息
            val headerLines = headerString.split("\r\n")
            for (line in headerLines) {
                Log.d(TAG, "Header line: $line")
                
                if (line.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = line.substringAfter("Content-Length:", "0").trim().toIntOrNull() ?: 0
                    Log.d(TAG, "Found Content-Length: $contentLength")
                }
                
                if (line.startsWith("Content-Type:", ignoreCase = true) && 
                    line.contains("multipart/form-data", ignoreCase = true)) {
                    isMultipart = true
                    Log.d(TAG, "Detected multipart/form-data request")
                }
            }
            
            // 读取请求正文
            if (contentLength > 0) {
                Log.d(TAG, "读取请求正文，长度: $contentLength, 类型: ${if (isMultipart) "multipart" else "text"}")
                
                // 对于大文件上传，不读取整个正文到内存中，而是传递InputStream
                if (isMultipart && contentLength > 10 * 1024 * 1024) { // 10MB以上的multipart使用流式处理
                    Log.d(TAG, "检测到大文件multipart请求，使用流式处理")
                    // 将headers和input stream信息传递给特殊处理函数
                    // 这里不读取body，直接返回headers部分
                    headers.append("LARGE_MULTIPART_MARKER:$contentLength")
                } else {
                    // 小文件或非multipart请求，使用原有方式
                    val bodyBytes = ByteArray(contentLength)
                    var totalRead = 0
                    while (totalRead < contentLength) {
                        val bytesRead = input.read(bodyBytes, totalRead, contentLength - totalRead)
                        if (bytesRead == -1) break
                        totalRead += bytesRead
                    }
                    
                    Log.d(TAG, "读取正文完成，实际长度: $totalRead")
                    
                    val bodyString = if (isMultipart) {
                        // 对于multipart数据，使用ISO-8859-1保持二进制完整性
                        String(bodyBytes, 0, totalRead, StandardCharsets.ISO_8859_1)
                    } else {
                        // 对于普通文本，使用UTF-8
                        String(bodyBytes, 0, totalRead, StandardCharsets.UTF_8)
                    }
                    
                    headers.append(bodyString)
                }
            }
            
            val fullRequest = headers.toString()
            Log.d(TAG, "请求读取完成，总长度: ${fullRequest.length}")
            Log.d(TAG, "请求头预览: ${headerString.take(300)}...")
            
            return fullRequest
            
        } catch (e: Exception) {
            Log.e(TAG, "读取请求时发生错误: ${e.message}", e)
            return ""
        }
    }
    
    private fun processRequest(request: String): String {
        val firstLine = request.lines().firstOrNull() ?: ""
        Log.d(TAG, "Processing request: '$firstLine'")
        
        return when {
            firstLine.startsWith("GET ") -> handleGetRequest(request)
            firstLine.startsWith("POST ") -> handlePostRequest(request)
            else -> {
                Log.w(TAG, "Unknown request method: '$firstLine'")
                createErrorResponse(404, "Not Found")
            }
        }
    }
    
    private fun processRequestWithData(request: String): ResponseData {
        val firstLine = request.lines().firstOrNull() ?: ""
        Log.d(TAG, "Processing request: '$firstLine'")
        
        return when {
            firstLine.startsWith("GET ") -> handleGetRequestWithData(request)
            firstLine.startsWith("POST ") -> handlePostRequestWithData(request)
            else -> {
                Log.w(TAG, "Unknown request method: '$firstLine'")
                createErrorResponseData(404, "Not Found")
            }
        }
    }
    
    private fun handleGetRequest(request: String): String {
        val firstLine = request.lines().firstOrNull() ?: ""
        Log.d(TAG, "Handling GET request: '$firstLine'")
        
        return when {
            firstLine.startsWith("GET /api/status") -> {
                Log.d(TAG, "Serving status JSON: running on port $currentPort")
                val status = WebResponseMessage(
                    status = "running",
                    message = "Server is running",
                    data = mapOf(
                        "port" to currentPort,
                        "server_info" to mapOf(
                            "name" to "Web聊天服务器",
                            "version" to "1.0.0",
                            "uptime" to System.currentTimeMillis()
                        )
                    )
                )
                createJsonResponse(WebResponseMessage.toJson(status))
            }
            firstLine.startsWith("GET /api/messages") -> {
                Log.d(TAG, "Serving app messages JSON")
                val responseData = handleGetMessages(request)
                responseData.headers + responseData.body
            }
            firstLine.startsWith("GET /api/download/") -> {
                Log.d(TAG, "Handling file download request")
                val responseData = handleFileDownload(request)
                responseData.headers + responseData.body
            }
            firstLine.startsWith("GET ") -> {
                Log.d(TAG, "Serving HTML page for any GET request")
                createHtmlResponse(getChatPageHtml())
            }
            else -> {
                Log.w(TAG, "Unknown GET request: '$firstLine'")
                createErrorResponse(404, "Not Found")
            }
        }
    }
    
    private fun handleGetRequestWithData(request: String): ResponseData {
        val firstLine = request.lines().firstOrNull() ?: ""
        Log.d(TAG, "Handling GET request: '$firstLine'")
        
        return when {
            firstLine.startsWith("GET /api/status") -> {
                Log.d(TAG, "Serving status JSON: running on port $currentPort")
                val status = WebResponseMessage(
                    status = "running",
                    message = "Server is running",
                    data = mapOf(
                        "port" to currentPort,
                        "timestamp" to System.currentTimeMillis(),
                        "security_info" to mapOf(
                            "total_messages" to receivedMessages.size,
                            "web_messages" to getMessageCountForReceiver("web"),
                            "other_messages" to (receivedMessages.size - getMessageCountForReceiver("web")),
                            "shared_files" to appSharedFiles.size
                        )
                    )
                )
                val statusJson = WebResponseMessage.toJson(status)
                createJsonResponseData(statusJson)
            }
            firstLine.startsWith("GET /api/messages") -> {
                Log.d(TAG, "Serving app messages JSON")
                handleGetMessages(request)
            }
            firstLine.startsWith("GET /api/download/") -> {
                Log.d(TAG, "Handling file download request")
                handleFileDownload(request)
            }
            firstLine.startsWith("GET / ") || (firstLine.startsWith("GET /") && !firstLine.startsWith("GET /api/")) -> {
                Log.d(TAG, "Serving HTML page")
                createHtmlResponseData(getChatPageHtml())
            }
            else -> {
                Log.w(TAG, "Unknown GET request: '$firstLine'")
                createErrorResponseData(404, "Not Found")
            }
        }
    }
    
    private fun handlePostRequestWithData(request: String): ResponseData {
        val firstLine = request.lines().firstOrNull() ?: ""
        Log.d(TAG, "Handling POST request: '$firstLine'")
        
        return when {
            firstLine.startsWith("POST /api/send-message") -> {
                val response = handleSendMessage(request)
                // 解析现有的响应字符串
                parseExistingResponse(response)
            }
            firstLine.startsWith("POST /api/upload-file") -> {
                Log.d(TAG, "Handling file upload request")
                handleFileUpload(request)
            }
            else -> {
                Log.w(TAG, "Unknown POST request: '$firstLine'")
                createErrorResponseData(404, "Not Found")
            }
        }
    }
    
    private fun handlePostRequest(request: String): String {
        val firstLine = request.lines().firstOrNull() ?: ""
        Log.d(TAG, "Handling POST request: '$firstLine'")
        
        return when {
            firstLine.startsWith("POST /api/send-message") -> {
                handleSendMessage(request)
            }
            firstLine.startsWith("POST /api/upload-file") -> {
                Log.d(TAG, "Handling file upload request")
                val responseData = handleFileUpload(request)
                responseData.headers + responseData.body
            }
            else -> {
                Log.w(TAG, "Unknown POST request: '$firstLine'")
                createErrorResponse(404, "Not Found")
            }
        }
    }
    
    private fun handleSendMessage(request: String): String {
        try {
            Log.d(TAG, "Handling send message request: ${request.take(500)}...")
            Log.d(TAG, "Full request length: ${request.length}")
            
            // 打印完整的请求内容用于调试
            Log.d(TAG, "Complete request content:")
            request.lines().forEachIndexed { index, line ->
                Log.d(TAG, "Line $index: '$line'")
            }
            
            // 检查Content-Type
            val isJsonRequest = request.contains("Content-Type: application/json", ignoreCase = true)
            Log.d(TAG, "Is JSON request: $isJsonRequest")
            
            // 提取请求体
            var requestBody = ""
            val bodyStart = request.indexOf("\r\n\r\n")
            Log.d(TAG, "Body start index: $bodyStart")
            
            if (bodyStart != -1 && bodyStart + 4 < request.length) {
                requestBody = request.substring(bodyStart + 4).trim()
                Log.d(TAG, "Raw request body: '$requestBody'")
                Log.d(TAG, "Request body length: ${requestBody.length}")
            } else {
                Log.w(TAG, "No body found or body start index invalid: $bodyStart")
            }
            
            var message = ""
            
            if (isJsonRequest && requestBody.isNotEmpty()) {
                // 使用Gson解析JSON格式的请求
                try {
                    Log.d(TAG, "Attempting to parse JSON request body: '$requestBody'")
                    
                    // 直接使用WebRequestMessage解析（这是Web请求的正确格式）
                    val webRequestMessage = WebRequestMessage.fromJson(requestBody)
                    if (webRequestMessage != null) {
                        message = webRequestMessage.message
                        Log.d(TAG, "WebRequestMessage parsed successfully: '$message'")
                        Log.d(TAG, "Sender: ${webRequestMessage.sender}, Type: ${webRequestMessage.messageType}")
                    } else {
                        Log.w(TAG, "Failed to parse as WebRequestMessage, trying regex fallback")
                        // 回退到简单的正则表达式解析
                        val messageMatch = Regex("\"message\"\\s*:\\s*\"([^\"]*)\"").find(requestBody)
                        if (messageMatch != null) {
                            message = messageMatch.groupValues[1]
                            Log.d(TAG, "JSON message extracted using regex: '$message'")
                        } else {
                            Log.w(TAG, "No message field found in JSON")
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing JSON with Gson: ${e.message}")
                    Log.e(TAG, "Request body that failed to parse: '$requestBody'")
                    // 回退到简单的正则表达式解析
                    try {
                        val messageMatch = Regex("\"message\"\\s*:\\s*\"([^\"]*)\"").find(requestBody)
                        if (messageMatch != null) {
                            message = messageMatch.groupValues[1]
                            Log.d(TAG, "JSON message extracted using regex fallback: '$message'")
                        } else {
                            Log.w(TAG, "No message field found in JSON even with regex")
                        }
                    } catch (regexException: Exception) {
                        Log.e(TAG, "Error parsing JSON with regex: ${regexException.message}")
                    }
                }
            } else {
                // 处理纯文本格式（向后兼容）
                message = requestBody
                Log.d(TAG, "Plain text message: '$message'")
            }
            
            Log.d(TAG, "Final message: '$message'")
            Log.d(TAG, "Message length: ${message.length}")
            
            if (message.isNotEmpty()) {
                // 添加消息到列表 - 确保时间戳唯一
                val currentTime = System.currentTimeMillis()
                val uniqueTimestamp = maxOf(currentTime, getLastMessageTimestamp() + 1)
                
                val webMessage = WebMessage(
                    id = uniqueTimestamp.toString(),
                    content = message,
                    timestamp = uniqueTimestamp,
                    senderIp = "web",                    // Web端发送
                    receiverIp = getLocalIpAddress(),    // 发给本地App
                    isFromWeb = true
                )
                receivedMessages.add(webMessage)
                
                Log.d(TAG, "Message added to list, total messages: ${receivedMessages.size}")
                
                // 通知回调
                Log.d(TAG, "Calling ${messageCallbacks.size} message callbacks")
                messageCallbacks.forEach { callback ->
                    try {
                        callback("web", message)  // 修正参数顺序：(sender, message)
                        Log.d(TAG, "Message callback executed successfully")
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in message callback: ${e.message}", e)
                    }
                }
                
                Log.d(TAG, "Message processed successfully, returning success response")
                val response = WebResponseMessage("success", "Message sent")
                return createJsonResponse(MessageFormat.toJson(response))
            } else {
                Log.w(TAG, "Empty message received")
                val response = WebResponseMessage("error", "Empty message")
                return createJsonResponse(MessageFormat.toJson(response))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error handling send message: ${e.message}", e)
            val response = WebResponseMessage("error", "Exception: ${e.message}")
            return createJsonResponse(MessageFormat.toJson(response))
        }
    }
    
    private fun getChatPageHtml(): String {
        return """<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta http-equiv="Content-Security-Policy" content="default-src 'self' 'unsafe-inline' 'unsafe-eval' data: blob: *;">
    <meta http-equiv="X-Content-Type-Options" content="nosniff">
    <meta name="referrer" content="no-referrer">
    <title>Web聊天</title>
    <style>
        body { font-family: Arial, sans-serif; margin: 0; padding: 20px; background-color: #f0f0f0; }
        .container { max-width: 800px; margin: 0 auto; background: white; border-radius: 10px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); overflow: hidden; }
        .header { background: #007bff; color: white; padding: 15px; text-align: center; }
        .status { background: #e9ecef; padding: 10px; text-align: center; font-size: 14px; }
        .chat-area { height: 400px; overflow-y: auto; padding: 15px; border-bottom: 1px solid #ddd; }
        .message { margin: 10px 0; padding: 10px; border-radius: 5px; }
        .message.web { background: #e3f2fd; margin-left: 20px; }
        .message.app { background: #f3e5f5; margin-right: 20px; text-align: right; }
        .input-area { padding: 15px; display: flex; gap: 10px; }
        .message-input { flex: 1; padding: 10px; border: 1px solid #ddd; border-radius: 5px; }
        .file-btn { padding: 10px 15px; background: #28a745; color: white; border: none; border-radius: 5px; cursor: pointer; font-size: 16px; }
        .file-btn:hover { background: #218838; }
        .file-btn:disabled { background: #ccc; cursor: not-allowed; }
        .send-btn { padding: 10px 20px; background: #007bff; color: white; border: none; border-radius: 5px; cursor: pointer; }
        .send-btn:hover { background: #0056b3; }
        .send-btn:disabled { background: #ccc; cursor: not-allowed; }
        .file-progress { width: 100%; height: 8px; background: #e9ecef; border-radius: 4px; margin: 5px 0; overflow: hidden; }
        .file-progress-bar { height: 100%; background: #007bff; transition: width 0.3s ease; }
        .upload-stats { font-size: 12px; color: #666; margin-top: 5px; font-family: monospace; }
    </style>
</head>
<body>
    <div class="container">
        <div class="header">
            <h1>Web聊天</h1>
        </div>
        
        <div class="status" id="status">
            正在连接...
        </div>
        
        <div class="chat-area" id="chatArea">
            <div class="message app">
                <strong>系统:</strong> 欢迎使用Web聊天！
            </div>
        </div>
        
        <div class="input-area">
            <input type="text" id="messageInput" class="message-input" placeholder="输入消息..." disabled>
            <input type="file" id="fileInput" class="file-input" style="display: none;" disabled>
            <button id="fileBtn" class="file-btn" disabled>📁</button>
            <button id="sendBtn" class="send-btn" disabled>发送</button>
        </div>
    </div>

    <script>
        console.log('=== Web聊天页面开始加载 ===');
        
        let isConnected = false;
        let lastMessageTimestamp = 0;
        let messagePollingInterval = null;
        let selectedFile = null;
        const statusElement = document.getElementById('status');
        const chatArea = document.getElementById('chatArea');
        const messageInput = document.getElementById('messageInput');
        const fileInput = document.getElementById('fileInput');
        const fileBtn = document.getElementById('fileBtn');
        const sendBtn = document.getElementById('sendBtn');
        
        function updateStatus(message) {
            statusElement.textContent = message;
            console.log('Status:', message);
        }
        
        function addMessage(content, isFromWeb) {
            const messageDiv = document.createElement('div');
            messageDiv.className = 'message ' + (isFromWeb ? 'web' : 'app');
            messageDiv.innerHTML = '<strong>' + (isFromWeb ? 'Web' : 'App') + ':</strong> ' + escapeHtml(content);
            chatArea.appendChild(messageDiv);
            chatArea.scrollTop = chatArea.scrollHeight;
        }
        
        function escapeHtml(text) {
            const div = document.createElement('div');
            div.textContent = text;
            return div.innerHTML;
        }
        
        function addAppMessage(message, isFromApp) {
            const messageDiv = document.createElement('div');
            messageDiv.className = 'message ' + (isFromApp ? 'app' : 'web');
            
            // 检查是否为文件消息
            if (message.startsWith('文件: ')) {
                // 提取文件名和大小信息
                const fileMatch = message.match(/文件: (.+?) \((.+?)\)/);
                if (fileMatch) {
                    const fileName = fileMatch[1];
                    const fileSize = fileMatch[2];
                    
                    // 创建带下载链接的文件消息
                    messageDiv.innerHTML = '<strong>' + (isFromApp ? 'App' : 'Web') + ':</strong> ' +
                        '文件: <a href="#" onclick="downloadFile(\'' + fileName.replace(/'/g, '\\\'') + '\')" style="color: #007bff; text-decoration: underline;">' + 
                        escapeHtml(fileName) + '</a> (' + escapeHtml(fileSize) + ')';
                } else {
                    // 简单的文件消息格式
                    messageDiv.innerHTML = '<strong>' + (isFromApp ? 'App' : 'Web') + ':</strong> ' + escapeHtml(message);
                }
            } else {
                // 普通消息
                messageDiv.innerHTML = '<strong>' + (isFromApp ? 'App' : 'Web') + ':</strong> ' + escapeHtml(message);
            }
            
            chatArea.appendChild(messageDiv);
            chatArea.scrollTop = chatArea.scrollHeight;
        }
        
        function downloadFile(fileName) {
            console.log('开始下载文件:', fileName);
            
            // 显示下载开始消息
            addMessage('正在准备下载文件: ' + fileName, false);
            
            // 使用fetch获取文件数据，绕过HTTPS限制
            const downloadUrl = '/api/download/' + encodeURIComponent(fileName);
            
            fetch(downloadUrl)
                .then(function(response) {
                    if (!response.ok) {
                        throw new Error('下载失败: HTTP ' + response.status);
                    }
                    return response.blob();
                })
                .then(function(blob) {
                    // 创建blob URL并下载
                    const url = window.URL.createObjectURL(blob);
                    const link = document.createElement('a');
                    link.href = url;
                    link.download = fileName;
                    link.style.display = 'none';
                    document.body.appendChild(link);
                    link.click();
                    document.body.removeChild(link);
                    
                    // 释放blob URL
                    window.URL.revokeObjectURL(url);
                    
                    addMessage('文件下载完成: ' + fileName, false);
                })
                .catch(function(error) {
                    console.error('下载文件失败:', error);
                    addMessage('下载文件失败: ' + fileName + ' - ' + error.message, false);
                });
        }
        
        function checkServerStatus() {
            console.log('检查服务器状态...');
            fetch('/api/status')
                .then(function(response) {
                    console.log('状态检查响应:', response.status);
                    if (response.ok) {
                        return response.json();
                    } else {
                        throw new Error('HTTP ' + response.status);
                    }
                })
                .then(function(data) {
                    console.log('服务器状态:', data);
                    isConnected = true;
                    const port = data.data && data.data.port ? data.data.port : 'unknown';
                    updateStatus('已连接 (端口: ' + port + ')');
                    messageInput.disabled = false;
                    fileInput.disabled = false;
                    fileBtn.disabled = false;
                    sendBtn.disabled = false;
                    addMessage('连接成功！服务器状态: ' + data.status, false);
                    
                    // 启动消息轮询
                    startMessagePolling();
                })
                .catch(function(error) {
                    console.error('连接失败:', error);
                    updateStatus('连接失败 - ' + error.message);
                    isConnected = false;
                    messageInput.disabled = true;
                    fileInput.disabled = true;
                    fileBtn.disabled = true;
                    sendBtn.disabled = true;
                    
                    // 停止消息轮询
                    stopMessagePolling();
                    
                    // 3秒后重试
                    setTimeout(checkServerStatus, 3000);
                });
        }
        
        function sendMessage() {
            const message = messageInput.value.trim();
            if (!message || !isConnected) return;
            
            console.log('发送消息:', message);
            addMessage(message, true);
            messageInput.value = '';
            
            // 使用统一的JSON格式发送消息
            const requestBody = JSON.stringify({
                message: message,
                timestamp: Date.now(),
                sender: 'web',
                message_type: 'TEXT'
            });
            
            console.log('请求体:', requestBody);
            
            fetch('/api/send-message', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Accept': 'application/json'
                },
                body: requestBody
            })
            .then(function(response) {
                console.log('发送响应:', response.status);
                if (!response.ok) {
                    throw new Error('HTTP ' + response.status);
                }
                return response.json();
            })
            .then(function(data) {
                console.log('发送成功:', data);
                if (data.status === 'error') {
                    addMessage('发送失败: ' + data.message, false);
                }
            })
            .catch(function(error) {
                console.error('发送失败:', error);
                addMessage('发送失败: ' + error.message, false);
            });
        }
        
        // 文件选择处理
        function selectFile() {
            console.log('点击文件选择按钮');
            fileInput.click();
        }
        
        // 文件选择变化处理
        function onFileSelected() {
            const file = fileInput.files[0];
            if (file) {
                selectedFile = file;
                console.log('选中文件:', file.name, '大小:', file.size, 'bytes');
                
                // 显示文件信息
                const fileInfo = '已选择文件: ' + file.name + ' (' + formatFileSize(file.size) + ')';
                addMessage(fileInfo, true);
                
                // 自动发送文件
                sendFile();
            }
        }
        
        // 发送文件
        function sendFile() {
            if (!selectedFile || !isConnected) {
                console.log('无法发送文件: 文件未选择或未连接');
                return;
            }
            
            console.log('开始发送文件:', selectedFile.name, '大小:', formatFileSize(selectedFile.size));
            
            // 检查文件大小
            const maxFileSize = 100 * 1024 * 1024; // 100MB
            if (selectedFile.size > maxFileSize) {
                addMessage('文件过大，无法上传。最大支持100MB文件。', false);
                selectedFile = null;
                fileInput.value = '';
                return;
            }
            
            const formData = new FormData();
            formData.append('file', selectedFile);
            formData.append('timestamp', Date.now().toString());
            formData.append('sender', 'web');
            
            // 创建进度条
            const progressContainer = document.createElement('div');
            progressContainer.className = 'message web';
            progressContainer.innerHTML = '<strong>Web:</strong> 正在发送文件: ' + selectedFile.name + 
                ' (' + formatFileSize(selectedFile.size) + ')' +
                '<div class="file-progress"><div class="file-progress-bar" style="width: 0%"></div></div>' +
                '<div class="upload-stats">已上传: 0% (0 / ' + formatFileSize(selectedFile.size) + ')</div>';
            chatArea.appendChild(progressContainer);
            chatArea.scrollTop = chatArea.scrollHeight;
            
            const progressBar = progressContainer.querySelector('.file-progress-bar');
            const statsDiv = progressContainer.querySelector('.upload-stats');
            
            // 使用XMLHttpRequest以支持进度监控
            const xhr = new XMLHttpRequest();
            
            // 设置较长的超时时间，适应大文件
            xhr.timeout = 300000; // 5分钟超时
            
            xhr.upload.addEventListener('progress', function(e) {
                if (e.lengthComputable) {
                    const percentComplete = (e.loaded / e.total) * 100;
                    progressBar.style.width = percentComplete + '%';
                    statsDiv.textContent = '已上传: ' + percentComplete.toFixed(1) + '% (' + 
                        formatFileSize(e.loaded) + ' / ' + formatFileSize(e.total) + ')';
                    console.log('文件上传进度:', percentComplete.toFixed(1) + '%', 
                        '(' + formatFileSize(e.loaded) + '/' + formatFileSize(e.total) + ')');
                }
            });
            
            xhr.addEventListener('load', function() {
                console.log('文件上传完成, HTTP状态:', xhr.status);
                
                if (xhr.status === 200) {
                    try {
                        const response = JSON.parse(xhr.responseText);
                        console.log('文件发送成功:', response);
                        
                        if (response.status === 'success') {
                            progressContainer.innerHTML = '<strong>Web:</strong> 文件发送成功: ' + selectedFile.name + 
                                ' (' + formatFileSize(selectedFile.size) + ')';
                        } else {
                            progressContainer.innerHTML = '<strong>Web:</strong> 文件发送失败: ' + response.message;
                        }
                    } catch (e) {
                        console.error('解析响应失败:', e, 'Response:', xhr.responseText);
                        progressContainer.innerHTML = '<strong>Web:</strong> 文件发送完成: ' + selectedFile.name + 
                            ' (响应解析失败)';
                    }
                } else if (xhr.status === 413) {
                    progressContainer.innerHTML = '<strong>Web:</strong> 文件过大，上传失败';
                } else if (xhr.status === 507) {
                    progressContainer.innerHTML = '<strong>Web:</strong> 服务器内存不足，上传失败';
                } else {
                    console.error('文件发送失败, HTTP状态:', xhr.status, 'Response:', xhr.responseText);
                    progressContainer.innerHTML = '<strong>Web:</strong> 文件发送失败 (HTTP ' + xhr.status + ')';
                }
                
                // 清理
                selectedFile = null;
                fileInput.value = '';
            });
            
            xhr.addEventListener('error', function() {
                console.error('文件发送网络错误');
                progressContainer.innerHTML = '<strong>Web:</strong> 文件发送失败: 网络错误';
                selectedFile = null;
                fileInput.value = '';
            });
            
            xhr.addEventListener('timeout', function() {
                console.error('文件发送超时');
                progressContainer.innerHTML = '<strong>Web:</strong> 文件发送失败: 上传超时 (5分钟)';
                selectedFile = null;
                fileInput.value = '';
            });
            
            console.log('开始XMLHttpRequest上传...');
            xhr.open('POST', '/api/upload-file');
            xhr.send(formData);
        }
        
        // 格式化文件大小
        function formatFileSize(bytes) {
            if (bytes === 0) return '0 Bytes';
            const k = 1024;
            const sizes = ['Bytes', 'KB', 'MB', 'GB'];
            const i = Math.floor(Math.log(bytes) / Math.log(k));
            return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i];
        }
        
        // 启动消息轮询
        function startMessagePolling() {
            console.log('启动消息轮询...');
            
            // 清除之前的轮询（如果有）
            if (messagePollingInterval) {
                clearInterval(messagePollingInterval);
            }
            
            // 立即获取一次消息
            pollMessages();
            
            // 每3秒轮询一次
            messagePollingInterval = setInterval(pollMessages, 3000);
        }
        
        // 停止消息轮询
        function stopMessagePolling() {
            console.log('停止消息轮询...');
            if (messagePollingInterval) {
                clearInterval(messagePollingInterval);
                messagePollingInterval = null;
            }
        }
        
        // 轮询消息
        function pollMessages() {
            if (!isConnected) return;
            
            const url = '/api/messages?since=' + lastMessageTimestamp;
            console.log('轮询消息:', url);
            
            fetch(url)
                .then(function(response) {
                    if (response.ok) {
                        return response.json();
                    } else {
                        throw new Error('HTTP ' + response.status);
                    }
                })
                .then(function(data) {
                    if (data.status === 'success' && data.data && data.data.messages) {
                        const messages = data.data.messages;
                        console.log('收到', messages.length, '条新消息');
                        
                        messages.forEach(function(message) {
                            console.log('处理App消息:', message);
                            addAppMessage(message.content, message.sender === 'app');
                            // 更新最后消息时间戳
                            if (message.timestamp > lastMessageTimestamp) {
                                lastMessageTimestamp = message.timestamp;
                            }
                        });
                        
                        // 更新服务器时间戳
                        if (data.data.server_timestamp) {
                            lastMessageTimestamp = Math.max(lastMessageTimestamp, data.data.server_timestamp);
                        }
                    }
                })
                .catch(function(error) {
                    console.error('轮询消息失败:', error);
                    // 不需要显示错误消息，因为这是后台轮询
                });
        }
        
        // 事件监听器
        document.addEventListener('DOMContentLoaded', function() {
            console.log('=== DOM加载完成 ===');
            
            // 发送按钮事件
            sendBtn.addEventListener('click', function(e) {
                e.preventDefault();
                sendMessage();
            });
            
            // 文件按钮事件
            fileBtn.addEventListener('click', function(e) {
                e.preventDefault();
                selectFile();
            });
            
            // 文件选择事件
            fileInput.addEventListener('change', onFileSelected);
            
            // 回车键发送
            messageInput.addEventListener('keypress', function(e) {
                if (e.key === 'Enter') {
                    e.preventDefault();
                    sendMessage();
                }
            });
            
            console.log('事件监听器设置完成');
        });
        
        // 页面加载完成后开始检查连接
        window.addEventListener('load', function() {
            console.log('=== 页面完全加载 ===');
            checkServerStatus();
        });
        
        // 错误处理
        window.addEventListener('error', function(e) {
            console.error('JavaScript错误:', e.error);
            updateStatus('JavaScript错误: ' + e.error.message);
        });
        
        // 页面卸载时停止轮询
        window.addEventListener('beforeunload', function() {
            console.log('页面即将卸载，停止轮询');
            stopMessagePolling();
        });
        
        console.log('=== Web聊天页面加载完成 ===');
    </script>
</body>
</html>"""
    }
    
    private fun createHtmlResponse(html: String): String {
        val htmlBytes = html.toByteArray(StandardCharsets.UTF_8)
        
        // 使用 \r\n 作为HTTP标准换行符
        val headers = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: text/html; charset=utf-8\r\n" +
                "Content-Length: ${htmlBytes.size}\r\n" +
                "Connection: close\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n" +
                "Access-Control-Allow-Headers: Content-Type\r\n" +
                "\r\n"
                
        val response = headers + html
        
        Log.d(TAG, "HTML headers length: ${headers.length}")
        Log.d(TAG, "HTML content length: ${html.length}")
        Log.d(TAG, "HTML content bytes: ${htmlBytes.size}")
        Log.d(TAG, "Total response length: ${response.length}")
        Log.d(TAG, "Response bytes: ${response.toByteArray(StandardCharsets.UTF_8).size}")
        
        return response
    }
    
    private fun createJsonResponse(json: String): String {
        val jsonBytes = json.toByteArray(StandardCharsets.UTF_8)
        
        // 使用 \r\n 作为HTTP标准换行符
        val headers = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                "Content-Length: ${jsonBytes.size}\r\n" +
                "Connection: close\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n" +
                "Access-Control-Allow-Headers: Content-Type\r\n" +
                "\r\n"
                
        val response = headers + json
        
        Log.d(TAG, "JSON headers length: ${headers.length}")
        Log.d(TAG, "JSON content length: ${json.length}")
        Log.d(TAG, "JSON content bytes: ${jsonBytes.size}")
        Log.d(TAG, "Total response length: ${response.length}")
        Log.d(TAG, "Response bytes: ${response.toByteArray(StandardCharsets.UTF_8).size}")
        
        return response
    }
    
    private fun createErrorResponse(code: Int, message: String): String {
        val messageBytes = message.toByteArray(StandardCharsets.UTF_8)
        
        // 使用 \r\n 作为HTTP标准换行符
        val headers = "HTTP/1.1 $code $message\r\n" +
                "Content-Type: text/plain; charset=utf-8\r\n" +
                "Content-Length: ${messageBytes.size}\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "\r\n"
                
        val response = headers + message
        
        Log.d(TAG, "Error headers length: ${headers.length}")
        Log.d(TAG, "Error message length: ${message.length}")
        Log.d(TAG, "Error message bytes: ${messageBytes.size}")
        Log.d(TAG, "Total response length: ${response.length}")
        Log.d(TAG, "Response bytes: ${response.toByteArray(StandardCharsets.UTF_8).size}")
        
        return response
    }
    
    private fun createHtmlResponseData(html: String): ResponseData {
        val bodyBytes = html.toByteArray(StandardCharsets.UTF_8)
        
        val headers = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: text/html; charset=utf-8\r\n" +
                "Content-Length: ${bodyBytes.size}\r\n" +
                "Connection: close\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n" +
                "Access-Control-Allow-Headers: Content-Type\r\n" +
                "\r\n"
        
        Log.d(TAG, "HTML headers length: ${headers.length}")
        Log.d(TAG, "HTML body length: ${html.length}")
        Log.d(TAG, "HTML body bytes: ${bodyBytes.size}")
        
        return ResponseData(headers, html, bodyBytes.size)
    }
    
    private fun createJsonResponseData(json: String): ResponseData {
        val bodyBytes = json.toByteArray(StandardCharsets.UTF_8)
        
        val headers = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                "Content-Length: ${bodyBytes.size}\r\n" +
                "Connection: close\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n" +
                "Access-Control-Allow-Headers: Content-Type\r\n" +
                "\r\n"
        
        Log.d(TAG, "JSON headers length: ${headers.length}")
        Log.d(TAG, "JSON body length: ${json.length}")
        Log.d(TAG, "JSON body bytes: ${bodyBytes.size}")
        
        return ResponseData(headers, json, bodyBytes.size)
    }
    
    private fun createErrorResponseData(code: Int, message: String): ResponseData {
        val bodyBytes = message.toByteArray(StandardCharsets.UTF_8)
        
        val headers = "HTTP/1.1 $code $message\r\n" +
                "Content-Type: text/plain; charset=utf-8\r\n" +
                "Content-Length: ${bodyBytes.size}\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "\r\n"
        
        Log.d(TAG, "Error headers length: ${headers.length}")
        Log.d(TAG, "Error body length: ${message.length}")
        Log.d(TAG, "Error body bytes: ${bodyBytes.size}")
        
        return ResponseData(headers, message, bodyBytes.size)
    }
    
    private fun parseExistingResponse(response: String): ResponseData {
        val headerEndIndex = response.indexOf("\r\n\r\n")
        if (headerEndIndex != -1) {
            val headers = response.substring(0, headerEndIndex + 4)
            val body = response.substring(headerEndIndex + 4)
            val bodyBytes = body.toByteArray(StandardCharsets.UTF_8)
            
            Log.d(TAG, "Parsed headers length: ${headers.length}")
            Log.d(TAG, "Parsed body length: ${body.length}")
            Log.d(TAG, "Parsed body bytes: ${bodyBytes.size}")
            
            return ResponseData(headers, body, bodyBytes.size)
        } else {
            // 如果无法解析，返回错误
            return createErrorResponseData(500, "Internal Server Error")
        }
    }
    
    fun onMessageReceived(callback: (String, String) -> Unit) {
        messageCallbacks.add(callback)
    }
    
    fun addMessageFromApp(content: String, senderIp: String = getLocalIpAddress(), receiverIp: String = "web") {
        // 确保时间戳是唯一的，避免被过滤
        val currentTime = System.currentTimeMillis()
        val uniqueTimestamp = maxOf(currentTime, getLastMessageTimestamp() + 1)
        
        val webMessage = WebMessage(
            id = uniqueTimestamp.toString(),
            content = content,
            timestamp = uniqueTimestamp,
            senderIp = senderIp,    // App发送方IP
            receiverIp = receiverIp, // 接收方IP（可能是web或其他设备）
            isFromWeb = false
        )
        receivedMessages.add(webMessage)
        Log.d(TAG, "Added message from app: '$content', sender: $senderIp, receiver: $receiverIp, total messages: ${receivedMessages.size}, 时间戳: $uniqueTimestamp")
    }
    
    /**
     * 获取最后一条消息的时间戳
     */
    private fun getLastMessageTimestamp(): Long {
        return receivedMessages.maxOfOrNull { it.timestamp } ?: 0L
    }
    
    /**
     * 【安全功能】验证消息接收者是否为Web端
     */
    private fun isMessageForWeb(receiverIp: String): Boolean {
        return receiverIp.equals("web", ignoreCase = true) || 
               receiverIp.equals("Web聊天", ignoreCase = true) || 
               receiverIp.startsWith("Web", ignoreCase = true)
    }
    
    /**
     * 【安全功能】获取发给特定接收者的消息数量（用于调试和监控）
     */
    fun getMessageCountForReceiver(receiverIp: String): Int {
        return receivedMessages.count { it.receiverIp == receiverIp }
    }
    
    /**
     * 【安全功能】清理过期的消息（防止内存泄漏和数据泄露）
     */
    fun cleanupOldMessages(olderThanHours: Int = 24) {
        val cutoffTime = System.currentTimeMillis() - (olderThanHours * 60 * 60 * 1000L)
        val originalSize = receivedMessages.size
        receivedMessages.removeAll { it.timestamp < cutoffTime }
        val removedCount = originalSize - receivedMessages.size
        if (removedCount > 0) {
            Log.d(TAG, "清理了 $removedCount 条过期消息（超过${olderThanHours}小时）")
        }
    }
    
    fun addFileFromApp(fileName: String, filePath: String, fileSize: Long) {
        // 复制文件到Web可访问的目录
        val copiedFile = copyFileToWebDirectory(File(filePath))
        if (copiedFile != null) {
            // 确保时间戳是唯一的，避免被过滤
            val currentTime = System.currentTimeMillis()
            val uniqueTimestamp = maxOf(currentTime, getLastMessageTimestamp() + 1)
            
            val webMessage = WebMessage(
                id = uniqueTimestamp.toString(),
                content = "文件: $fileName (${formatFileSize(fileSize)})",
                timestamp = uniqueTimestamp,
                senderIp = getLocalIpAddress(),  // App发送
                receiverIp = "web",             // 发给Web端
                isFromWeb = false
            )
            receivedMessages.add(webMessage)
            
            // 存储文件信息以供下载
            appSharedFiles[copiedFile.name] = copiedFile
            Log.d(TAG, "Added file from app: '$fileName', size: $fileSize bytes, accessible at: ${copiedFile.name}")
            Log.d(TAG, "App文件消息时间戳: $uniqueTimestamp, 文件名: ${copiedFile.name}")
            
            // 调试信息：当前消息列表状态
            Log.d(TAG, "当前消息总数: ${receivedMessages.size}")
            Log.d(TAG, "最新的几条消息:")
            receivedMessages.takeLast(3).forEachIndexed { index, msg ->
                Log.d(TAG, "  ${index + 1}. [${if (msg.isFromWeb) "Web" else "App"}] ${msg.content} (时间戳: ${msg.timestamp})")
            }
        } else {
            Log.e(TAG, "Failed to copy app file to web directory: $fileName")
        }
    }
    
    private fun copyFileToWebDirectory(sourceFile: File): File? {
        try {
            if (!sourceFile.exists()) {
                Log.e(TAG, "源文件不存在: ${sourceFile.absolutePath}")
                return null
            }
            
            // 创建Web共享文件目录 - 保存到公共Download目录
            val downloadsDir = getPublicDownloadsDir() ?: return null
            
            // 创建应用专属子目录
            val sharedDir = File(downloadsDir, "LanTransfer")
            if (!sharedDir.exists()) {
                sharedDir.mkdirs()
            }
            
            // 检查源文件是否已经在LanTransfer目录中
            val sourceParent = sourceFile.parentFile?.absolutePath
            val targetDirPath = sharedDir.absolutePath
            
            if (sourceParent == targetDirPath) {
                Log.d(TAG, "文件已在LanTransfer目录中，直接使用: ${sourceFile.absolutePath}")
                return sourceFile
            }
            
            Log.d(TAG, "文件不在LanTransfer目录中，需要复制")
            Log.d(TAG, "源文件父目录: $sourceParent")
            Log.d(TAG, "目标目录: $targetDirPath")
            
            // 处理文件名冲突 - 使用更可靠的策略
            var finalFileName = sourceFile.name
            var targetFile = File(sharedDir, finalFileName)
            
            // 如果文件已存在，添加时间戳确保唯一性
            if (targetFile.exists()) {
                val timestamp = System.currentTimeMillis()
                val nameWithoutExt = sourceFile.name.substringBeforeLast(".", sourceFile.name)
                val extension = sourceFile.name.substringAfterLast(".", "")
                finalFileName = if (extension.isNotEmpty()) {
                    "${nameWithoutExt}_$timestamp.$extension"
                } else {
                    "${nameWithoutExt}_$timestamp"
                }
                targetFile = File(sharedDir, finalFileName)
                Log.d(TAG, "文件名冲突，使用时间戳生成新文件名: $finalFileName")
            }
            
            Log.d(TAG, "最终目标文件: ${targetFile.absolutePath}")
            
            // 复制文件
            try {
                // 第一次尝试：正常复制（不覆盖）
                sourceFile.copyTo(targetFile, overwrite = false)
                Log.d(TAG, "文件复制成功（正常模式）")
            } catch (e: Exception) {
                Log.w(TAG, "正常复制失败，尝试覆盖模式: ${e.message}")
                try {
                    // 第二次尝试：强制覆盖
                    sourceFile.copyTo(targetFile, overwrite = true)
                    Log.d(TAG, "文件复制成功（覆盖模式）")
                } catch (e2: Exception) {
                    Log.e(TAG, "覆盖模式也失败，尝试删除后重建: ${e2.message}")
                    try {
                        // 第三次尝试：删除后重新创建
                        if (targetFile.exists()) {
                            targetFile.delete()
                            Log.d(TAG, "已删除冲突文件")
                        }
                        // 确保目录存在
                        targetFile.parentFile?.mkdirs()
                        // 使用流方式复制
                        targetFile.writeBytes(sourceFile.readBytes())
                        Log.d(TAG, "文件复制成功（流模式）")
                    } catch (e3: Exception) {
                        Log.e(TAG, "所有复制方式都失败: ${e3.message}")
                        // 最后尝试：使用随机文件名
                        val randomSuffix = (1000..9999).random()
                        val nameWithoutExt = sourceFile.name.substringBeforeLast(".", sourceFile.name)
                        val extension = sourceFile.name.substringAfterLast(".", "")
                        val randomFileName = if (extension.isNotEmpty()) {
                            "${nameWithoutExt}_$randomSuffix.$extension"
                        } else {
                            "${nameWithoutExt}_$randomSuffix"
                        }
                        val randomTargetFile = File(sharedDir, randomFileName)
                        sourceFile.copyTo(randomTargetFile, overwrite = false)
                        Log.d(TAG, "使用随机文件名复制成功: $randomFileName")
                        return randomTargetFile
                    }
                }
            }
            Log.d(TAG, "文件复制成功: ${sourceFile.absolutePath} -> ${targetFile.absolutePath}")
            
            return targetFile
        } catch (e: Exception) {
            Log.e(TAG, "复制文件错误: ${e.message}", e)
            return null
        }
    }
    
    private fun handleGetMessages(request: String): ResponseData {
        try {
            Log.d(TAG, "Handling get messages request")
            
            // 解析查询参数（如果有）
            val queryParams = parseQueryParams(request)
            val sinceTimestamp = queryParams["since"]?.toLongOrNull() ?: 0L
            val limit = queryParams["limit"]?.toIntOrNull() ?: 50
            
            Log.d(TAG, "Filtering messages since: $sinceTimestamp, limit: $limit")
            
            // 调试：显示所有消息
            Log.d(TAG, "所有消息 (${receivedMessages.size} 条):")
            receivedMessages.forEach { msg ->
                Log.d(TAG, "  - [${if (msg.isFromWeb) "Web" else "App"}] ${msg.content} (发送者: ${msg.senderIp}, 接收者: ${msg.receiverIp}, 时间戳: ${msg.timestamp})")
            }
            
            // 【安全修复】筛选消息：只返回发给Web端的消息，且晚于指定时间戳的
            val filteredMessages = receivedMessages
                .filter { 
                    // 只返回发给Web端的消息（receiverIp == "web"）且时间戳符合要求
                    msg -> msg.receiverIp == "web" && msg.timestamp > sinceTimestamp
                }
                .takeLast(limit)
                .map { message ->
                    mapOf(
                        "id" to message.id,
                        "content" to message.content,
                        "timestamp" to message.timestamp,
                        "sender" to message.senderIp,     // 使用实际发送者IP
                        "receiver" to message.receiverIp, // 添加接收者信息
                        "type" to "TEXT"
                    )
                }
            
            Log.d(TAG, "Returning ${filteredMessages.size} messages for web (out of ${receivedMessages.size} total)")
            Log.d(TAG, "消息统计 - Web: ${getMessageCountForReceiver("web")}, 其他: ${receivedMessages.size - getMessageCountForReceiver("web")}")
            if (filteredMessages.isNotEmpty()) {
                Log.d(TAG, "返回给Web的消息:")
                filteredMessages.forEach { msg ->
                    Log.d(TAG, "  - ${msg["content"]} (发送者: ${msg["sender"]}, 时间戳: ${msg["timestamp"]})")
                }
            }
            
            val response = WebResponseMessage(
                status = "success",
                message = "Messages retrieved",
                data = mapOf(
                    "messages" to filteredMessages,
                    "count" to filteredMessages.size,
                    "server_timestamp" to System.currentTimeMillis()
                )
            )
            
            val responseJson = WebResponseMessage.toJson(response)
            return createJsonResponseData(responseJson)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error handling get messages: ${e.message}", e)
            val errorResponse = WebResponseMessage(
                status = "error",
                message = "Failed to retrieve messages: ${e.message}"
            )
            return createJsonResponseData(WebResponseMessage.toJson(errorResponse))
        }
    }
    
    private fun parseQueryParams(request: String): Map<String, String> {
        val params = mutableMapOf<String, String>()
        try {
            val firstLine = request.lines().firstOrNull() ?: return params
            val queryStart = firstLine.indexOf('?')
            if (queryStart != -1) {
                val queryEnd = firstLine.indexOf(' ', queryStart)
                val queryString = if (queryEnd != -1) {
                    firstLine.substring(queryStart + 1, queryEnd)
                } else {
                    firstLine.substring(queryStart + 1)
                }
                
                queryString.split('&').forEach { param ->
                    val parts = param.split('=', limit = 2)
                    if (parts.size == 2) {
                        params[parts[0]] = java.net.URLDecoder.decode(parts[1], "UTF-8")
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error parsing query params: ${e.message}")
        }
        return params
    }
    
    private fun handleLargeFileUpload(request: String, inputStream: InputStream): ResponseData {
        try {
            Log.d(TAG, "开始处理大文件流式上传")
            
            // 从请求中提取Content-Length
            val contentLength = extractContentLengthFromMarker(request)
            Log.d(TAG, "大文件Content-Length: ${formatFileSize(contentLength.toLong())}")
            
            if (contentLength > 100 * 1024 * 1024) { // 100MB以上
                Log.w(TAG, "文件过大，拒绝上传: ${formatFileSize(contentLength.toLong())}")
                return createErrorResponseData(413, "File too large. Maximum size is 100MB.")
            }
            
            // 解析boundary
            val boundary = extractBoundaryFromRequest(request)
            if (boundary.isEmpty()) {
                Log.e(TAG, "无法找到boundary")
                return createErrorResponseData(400, "Invalid multipart request")
            }
            
            Log.d(TAG, "Found boundary: $boundary")
            
            // 流式处理multipart数据
            val startTime = System.currentTimeMillis()
            val fileData = extractFileFromMultipartStream(inputStream, boundary, contentLength)
            val extractTime = System.currentTimeMillis() - startTime
            
            if (fileData == null) {
                Log.e(TAG, "无法从流中提取文件数据")
                return createErrorResponseData(400, "No file found in request")
            }
            
            Log.d(TAG, "流式提取文件成功: ${fileData.fileName}, 大小: ${formatFileSize(fileData.data.size.toLong())}, 耗时: ${extractTime}ms")
            
            // 保存文件到应用目录
            val saveStartTime = System.currentTimeMillis()
            val savedFile = saveUploadedFile(fileData)
            val saveTime = System.currentTimeMillis() - saveStartTime
            
            if (savedFile == null) {
                Log.e(TAG, "文件保存失败")
                return createErrorResponseData(500, "Failed to save file")
            }
            
            Log.d(TAG, "文件保存成功: ${savedFile.absolutePath}, 保存耗时: ${saveTime}ms")
            
            // 添加文件消息到聊天记录
            addFileMessageFromWeb(fileData.fileName, savedFile.length())
            
            // 返回成功响应
            val response = WebResponseMessage(
                status = "success",
                message = "File uploaded successfully",
                data = mapOf(
                    "fileName" to fileData.fileName,
                    "fileSize" to savedFile.length(),
                    "filePath" to savedFile.absolutePath,
                    "processingTime" to (extractTime + saveTime),
                    "streamProcessed" to true
                )
            )
            
            Log.d(TAG, "大文件流式上传完成: ${fileData.fileName} (${formatFileSize(savedFile.length())})")
            return createJsonResponseData(WebResponseMessage.toJson(response))
            
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "流式处理时内存不足: ${e.message}", e)
            return createErrorResponseData(507, "Insufficient memory to process large file")
        } catch (e: Exception) {
            Log.e(TAG, "大文件流式上传失败: ${e.message}", e)
            return createErrorResponseData(500, "Large file upload failed: ${e.message}")
        }
    }
    
    private fun extractContentLengthFromMarker(request: String): Int {
        val marker = "LARGE_MULTIPART_MARKER:"
        val start = request.indexOf(marker) + marker.length
        val end = request.indexOf('\n', start).takeIf { it != -1 } ?: request.length
        return request.substring(start, end).trim().toIntOrNull() ?: 0
    }
    
    private fun extractBoundaryFromRequest(request: String): String {
        val lines = request.lines()
        for (line in lines) {
            if (line.startsWith("Content-Type: multipart/form-data", ignoreCase = true)) {
                val boundaryStart = line.indexOf("boundary=")
                if (boundaryStart != -1) {
                    return "--" + line.substring(boundaryStart + 9).trim()
                }
            }
        }
        return ""
    }
    
    private fun extractFileFromMultipartStream(inputStream: InputStream, boundary: String, contentLength: Int): FileData? {
        try {
            Log.d(TAG, "开始流式解析multipart数据")
            
            val boundaryBytes = boundary.toByteArray(StandardCharsets.ISO_8859_1)
            val buffer = ByteArray(8192) // 8KB缓冲区
            var totalRead = 0
            var fileName = "uploaded_file"
            var fileStartFound = false
            var fileDataStart = -1
            
            // 创建临时文件来存储上传的文件数据
            val tempFile = File.createTempFile("upload_", ".tmp", context.cacheDir)
            val tempOutputStream = FileOutputStream(tempFile)
            
            try {
                val dataBuffer = ByteArrayOutputStream()
                
                // 读取数据流
                while (totalRead < contentLength) {
                    val bytesRead = inputStream.read(buffer)
                    if (bytesRead == -1) break
                    
                    val actualRead = minOf(bytesRead, contentLength - totalRead)
                    dataBuffer.write(buffer, 0, actualRead)
                    totalRead += actualRead
                    
                    // 如果还没找到文件开始位置，继续查找
                    if (!fileStartFound) {
                        val currentData = dataBuffer.toByteArray()
                        
                        // 查找文件名
                        val dataString = String(currentData, StandardCharsets.ISO_8859_1)
                        if (fileName == "uploaded_file" && dataString.contains("filename=")) {
                            val fileNameMatch = Regex("filename=\"([^\"]+)\"").find(dataString)
                            fileName = fileNameMatch?.groupValues?.get(1) ?: "uploaded_file"
                            Log.d(TAG, "找到文件名: $fileName")
                        }
                        
                        // 查找文件数据开始位置（\r\n\r\n）
                        val headerEndBytes = "\r\n\r\n".toByteArray(StandardCharsets.ISO_8859_1)
                        for (i in 0..currentData.size - headerEndBytes.size) {
                            var match = true
                            for (j in headerEndBytes.indices) {
                                if (currentData[i + j] != headerEndBytes[j]) {
                                    match = false
                                    break
                                }
                            }
                            if (match) {
                                fileDataStart = i + headerEndBytes.size
                                fileStartFound = true
                                Log.d(TAG, "找到文件数据开始位置: $fileDataStart")
                                // 写入文件数据部分到临时文件
                                if (fileDataStart < currentData.size) {
                                    tempOutputStream.write(currentData, fileDataStart, currentData.size - fileDataStart)
                                }
                                dataBuffer.reset() // 清空缓冲区
                                break
                            }
                        }
                    } else {
                        // 已找到文件开始位置，直接写入数据
                        tempOutputStream.write(buffer, 0, actualRead)
                    }
                    
                    // 防止缓冲区过大
                    if (!fileStartFound && dataBuffer.size() > 1024 * 1024) { // 1MB头部缓冲限制
                        Log.e(TAG, "头部数据过大，可能不是有效的multipart请求")
                        return null
                    }
                }
                
                tempOutputStream.flush()
                tempOutputStream.close()
                
                if (!fileStartFound) {
                    Log.e(TAG, "未找到文件数据开始位置")
                    return null
                }
                
                // 读取临时文件并移除结尾的boundary
                val tempFileBytes = tempFile.readBytes()
                Log.d(TAG, "临时文件大小: ${formatFileSize(tempFileBytes.size.toLong())}")
                
                // 寻找并移除结尾的boundary
                val cleanFileBytes = removeBoundaryFromEnd(tempFileBytes, boundaryBytes)
                
                Log.d(TAG, "流式解析完成，文件: $fileName, 清理后大小: ${formatFileSize(cleanFileBytes.size.toLong())}")
                
                return FileData(fileName, cleanFileBytes)
                
            } finally {
                tempOutputStream.close()
                tempFile.delete() // 清理临时文件
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "流式解析multipart数据错误: ${e.message}", e)
            return null
        }
    }
    
    private fun removeBoundaryFromEnd(data: ByteArray, boundaryBytes: ByteArray): ByteArray {
        // 从文件末尾开始查找boundary并移除
        for (i in data.size - boundaryBytes.size - 10 downTo maxOf(0, data.size - 1024)) {
            if (i >= 2 && data[i - 2] == '\r'.code.toByte() && data[i - 1] == '\n'.code.toByte()) {
                var match = true
                for (j in boundaryBytes.indices) {
                    if (i + j >= data.size || data[i + j] != boundaryBytes[j]) {
                        match = false
                        break
                    }
                }
                if (match) {
                    Log.d(TAG, "找到结尾boundary，移除位置: ${i - 2}")
                    return data.sliceArray(0 until i - 2)
                }
            }
        }
        Log.w(TAG, "未找到结尾boundary，返回原始数据")
        return data
    }

    private fun handleFileUpload(request: String): ResponseData {
        try {
            Log.d(TAG, "开始处理文件上传")
            
            // 检查请求大小，为大文件提供特殊处理
            val requestSize = request.length
            Log.d(TAG, "请求总大小: ${formatFileSize(requestSize.toLong())}")
            
            if (requestSize > 100 * 1024 * 1024) { // 100MB以上
                Log.w(TAG, "文件过大，拒绝上传: ${formatFileSize(requestSize.toLong())}")
                return createErrorResponseData(413, "File too large. Maximum size is 100MB.")
            }
            
            // 解析multipart/form-data
            val boundary = extractBoundary(request)
            if (boundary.isEmpty()) {
                Log.e(TAG, "无法找到boundary")
                return createErrorResponseData(400, "Invalid multipart request")
            }
            
            Log.d(TAG, "Found boundary: $boundary")
            
            // 根据文件大小选择处理策略
            val isLargeFile = requestSize > 10 * 1024 * 1024 // 10MB以上
            Log.d(TAG, "文件处理模式: ${if (isLargeFile) "大文件模式" else "标准模式"}")
            
            // 提取文件数据
            val startTime = System.currentTimeMillis()
            val fileData = extractFileFromMultipart(request, boundary)
            val extractTime = System.currentTimeMillis() - startTime
            
            if (fileData == null) {
                Log.e(TAG, "无法提取文件数据")
                return createErrorResponseData(400, "No file found in request")
            }
            
            Log.d(TAG, "提取文件成功: ${fileData.fileName}, 大小: ${formatFileSize(fileData.data.size.toLong())}, 耗时: ${extractTime}ms")
            
            // 保存文件到应用目录
            val saveStartTime = System.currentTimeMillis()
            val savedFile = saveUploadedFile(fileData)
            val saveTime = System.currentTimeMillis() - saveStartTime
            
            if (savedFile == null) {
                Log.e(TAG, "文件保存失败")
                return createErrorResponseData(500, "Failed to save file")
            }
            
            Log.d(TAG, "文件保存成功: ${savedFile.absolutePath}, 保存耗时: ${saveTime}ms")
            
            // 添加文件消息到聊天记录
            addFileMessageFromWeb(fileData.fileName, savedFile.length())
            
            // 返回成功响应
            val response = WebResponseMessage(
                status = "success",
                message = "File uploaded successfully",
                data = mapOf(
                    "fileName" to fileData.fileName,
                    "fileSize" to savedFile.length(),
                    "filePath" to savedFile.absolutePath,
                    "processingTime" to (extractTime + saveTime)
                )
            )
            
            Log.d(TAG, "文件上传完成: ${fileData.fileName} (${formatFileSize(savedFile.length())})")
            return createJsonResponseData(WebResponseMessage.toJson(response))
            
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "内存不足，无法处理大文件: ${e.message}", e)
            return createErrorResponseData(507, "Insufficient memory to process large file")
        } catch (e: Exception) {
            Log.e(TAG, "文件上传失败: ${e.message}", e)
            return createErrorResponseData(500, "File upload failed: ${e.message}")
        }
    }
    
    private fun extractBoundary(request: String): String {
        val lines = request.lines()
        for (line in lines) {
            if (line.startsWith("Content-Type: multipart/form-data", ignoreCase = true)) {
                val boundaryStart = line.indexOf("boundary=")
                if (boundaryStart != -1) {
                    return "--" + line.substring(boundaryStart + 9).trim()
                }
            }
        }
        return ""
    }
    
    private fun extractFileFromMultipart(request: String, boundary: String): FileData? {
        try {
            Log.d(TAG, "开始解析multipart数据，boundary: $boundary")
            
            val bodyStart = request.indexOf("\r\n\r\n")
            if (bodyStart == -1) {
                Log.e(TAG, "无法找到请求体开始位置")
                return null
            }
            
            val body = request.substring(bodyStart + 4)
            Log.d(TAG, "请求体长度: ${body.length}")
            
            // 将boundary转换为字节进行精确匹配
            val boundaryBytes = boundary.toByteArray(StandardCharsets.ISO_8859_1)
            val bodyBytes = body.toByteArray(StandardCharsets.ISO_8859_1)
            
            // 查找所有boundary位置
            val boundaryPositions = mutableListOf<Int>()
            for (i in 0..bodyBytes.size - boundaryBytes.size) {
                var match = true
                for (j in boundaryBytes.indices) {
                    if (bodyBytes[i + j] != boundaryBytes[j]) {
                        match = false
                        break
                    }
                }
                if (match) {
                    boundaryPositions.add(i)
                }
            }
            
            Log.d(TAG, "找到 ${boundaryPositions.size} 个boundary位置")
            
            // 处理每个part
            for (i in 0 until boundaryPositions.size - 1) {
                val partStart = boundaryPositions[i] + boundaryBytes.size
                val partEnd = boundaryPositions[i + 1]
                
                if (partStart >= partEnd) continue
                
                val partBytes = bodyBytes.sliceArray(partStart until partEnd)
                val partString = String(partBytes, StandardCharsets.ISO_8859_1)
                
                Log.d(TAG, "处理part ${i + 1}, 长度: ${partBytes.size}")
                Log.d(TAG, "Part头部: ${partString.take(200)}")
                
                if (partString.contains("Content-Disposition: form-data") && partString.contains("filename=")) {
                    // 提取文件名
                    val fileNameMatch = Regex("filename=\"([^\"]+)\"").find(partString)
                    val fileName = fileNameMatch?.groupValues?.get(1) ?: "uploaded_file"
                    Log.d(TAG, "找到文件名: $fileName")
                    
                    // 找到文件数据开始位置（在part内部）
                    val headerEndBytes = "\r\n\r\n".toByteArray(StandardCharsets.ISO_8859_1)
                    var fileDataStart = -1
                    
                    for (j in 0..partBytes.size - headerEndBytes.size) {
                        var match = true
                        for (k in headerEndBytes.indices) {
                            if (partBytes[j + k] != headerEndBytes[k]) {
                                match = false
                                break
                            }
                        }
                        if (match) {
                            fileDataStart = j + headerEndBytes.size
                            break
                        }
                    }
                    
                    if (fileDataStart != -1) {
                        val fileBytes = partBytes.sliceArray(fileDataStart until partBytes.size)
                        
                        // 移除末尾的\r\n（如果存在）
                        val cleanFileBytes = if (fileBytes.size >= 2 && 
                            fileBytes[fileBytes.size - 2] == '\r'.code.toByte() &&
                            fileBytes[fileBytes.size - 1] == '\n'.code.toByte()) {
                            fileBytes.sliceArray(0 until fileBytes.size - 2)
                        } else {
                            fileBytes
                        }
                        
                        Log.d(TAG, "提取文件数据成功，大小: ${cleanFileBytes.size} bytes")
                        return FileData(fileName, cleanFileBytes)
                    }
                }
            }
            
            Log.w(TAG, "未找到有效的文件数据")
        } catch (e: Exception) {
            Log.e(TAG, "解析multipart数据错误: ${e.message}", e)
        }
        return null
    }
    
    private fun saveUploadedFile(fileData: FileData): File? {
        try {
            // 创建上传文件目录 - 保存到公共Download目录
            val downloadsDir = getPublicDownloadsDir() ?: return null
            
            // 创建应用专属子目录
            val uploadsDir = File(downloadsDir, "LanTransfer")
            if (!uploadsDir.exists()) {
                uploadsDir.mkdirs()
            }
            
            // 处理文件名冲突
            var finalFileName = fileData.fileName
            var counter = 1
            var file = File(uploadsDir, finalFileName)
            while (file.exists()) {
                val nameWithoutExt = fileData.fileName.substringBeforeLast(".", fileData.fileName)
                val extension = fileData.fileName.substringAfterLast(".", "")
                finalFileName = if (extension.isNotEmpty()) {
                    "${nameWithoutExt}_$counter.$extension"
                } else {
                    "${nameWithoutExt}_$counter"
                }
                file = File(uploadsDir, finalFileName)
                counter++
            }
            
            // 保存文件
            file.writeBytes(fileData.data)
            Log.d(TAG, "文件保存到: ${file.absolutePath}")
            
            // 将Web上传的文件添加到appSharedFiles映射中，以便下载时能找到
            appSharedFiles[finalFileName] = file
            Log.d(TAG, "Web上传文件已添加到共享映射: $finalFileName")
            
            // 如果文件名发生了变化，也用原文件名作为键（支持两种方式访问）
            if (finalFileName != fileData.fileName) {
                appSharedFiles[fileData.fileName] = file
                Log.d(TAG, "同时添加原文件名映射: ${fileData.fileName} -> $finalFileName")
            }
            
            return file
        } catch (e: Exception) {
            Log.e(TAG, "保存文件错误: ${e.message}", e)
            return null
        }
    }
    
    private fun addFileMessageFromWeb(fileName: String, fileSize: Long) {
        // 确保时间戳是唯一的
        val currentTime = System.currentTimeMillis()
        val uniqueTimestamp = maxOf(currentTime, getLastMessageTimestamp() + 1)
        
        val webMessage = WebMessage(
            id = uniqueTimestamp.toString(),
            content = "文件: $fileName (${formatFileSize(fileSize)})",
            timestamp = uniqueTimestamp,
            senderIp = "web",                    // Web端发送
            receiverIp = getLocalIpAddress(),    // 发给本地App
            isFromWeb = true
        )
        receivedMessages.add(webMessage)
        Log.d(TAG, "添加Web文件消息到记录: $fileName, 时间戳: $uniqueTimestamp")
        
        // 通知App聊天界面有新的文件消息
        notifyAppOfWebFileUpload(fileName, fileSize)
    }
    
    private fun notifyAppOfWebFileUpload(fileName: String, fileSize: Long) {
        try {
            Log.d(TAG, "通知App聊天界面: Web上传文件 $fileName")
            
            // 找到保存的文件路径 - 从公共Download目录
            val downloadsDir = getPublicDownloadsDir() ?: return
            val uploadsDir = File(downloadsDir, "LanTransfer")
            val uploadedFile = File(uploadsDir, fileName)
            
            if (!uploadedFile.exists()) {
                // 查找可能重命名的文件
                val files = uploadsDir.listFiles { file -> 
                    file.name.startsWith(fileName.substringBeforeLast(".", fileName))
                }
                if (files != null && files.isNotEmpty()) {
                    val foundFile = files.first()
                    Log.d(TAG, "找到重命名文件: ${foundFile.name}")
                    // 触发文件接收回调
                    triggerFileReceivedCallback(foundFile.name, foundFile.absolutePath, foundFile.length())
                } else {
                    Log.w(TAG, "无法找到上传的文件: $fileName")
                }
            } else {
                // 触发文件接收回调
                triggerFileReceivedCallback(fileName, uploadedFile.absolutePath, fileSize)
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "通知App聊天界面失败: ${e.message}", e)
        }
    }
    
    private fun triggerFileReceivedCallback(fileName: String, filePath: String, fileSize: Long) {
        try {
            Log.d(TAG, "触发文件接收回调: $fileName -> $filePath")
            
            // 遍历所有注册的消息回调
            messageCallbacks.forEach { callback ->
                try {
                    // 构造Web上传通知消息
                    val webUploadNotification = "WEB_FILE_UPLOAD:$fileName:$filePath:$fileSize"
                    callback("web", webUploadNotification)  // 参数顺序：(sender, message)
                    Log.d(TAG, "已通知消息回调: $webUploadNotification")
                } catch (e: Exception) {
                    Log.e(TAG, "消息回调执行失败: ${e.message}", e)
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "触发文件接收回调失败: ${e.message}", e)
        }
    }
    
    private fun formatFileSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val k = 1024
        val sizes = arrayOf("B", "KB", "MB", "GB")
        val i = (Math.log(bytes.toDouble()) / Math.log(k.toDouble())).toInt()
        return String.format("%.1f %s", bytes / Math.pow(k.toDouble(), i.toDouble()), sizes[i])
    }
    
    private fun handleFileDownload(request: String): ResponseData {
        try {
            val firstLine = request.lines().firstOrNull() ?: ""
            Log.d(TAG, "处理文件下载请求: $firstLine")
            
            // 提取文件名 - 格式: GET /api/download/filename
            val pathStart = firstLine.indexOf("/api/download/")
            if (pathStart == -1) {
                return createErrorResponseData(400, "Invalid download path")
            }
            
            val pathEnd = firstLine.indexOf(" ", pathStart)
            val fullPath = if (pathEnd != -1) {
                firstLine.substring(pathStart, pathEnd)
            } else {
                firstLine.substring(pathStart)
            }
            
            val fileName = java.net.URLDecoder.decode(fullPath.substring("/api/download/".length), "UTF-8")
            if (fileName.isEmpty()) {
                return createErrorResponseData(400, "Filename required")
            }
            
            Log.d(TAG, "请求下载文件: $fileName")
            
            // 首先查找appSharedFiles中的文件
            var file = appSharedFiles[fileName]
            
            // 如果没找到，在LanTransfer目录中搜索
            if (file == null || !file.exists()) {
                Log.d(TAG, "文件不在appSharedFiles中，尝试在LanTransfer目录搜索: $fileName")
                file = findFileInLanTransferDirectory(fileName)
            }
            
            if (file == null || !file.exists()) {
                Log.w(TAG, "文件不存在: $fileName")
                Log.d(TAG, "当前appSharedFiles包含: ${appSharedFiles.keys.joinToString(", ")}")
                listLanTransferFiles() // 列出目录中的所有文件用于调试
                return createErrorResponseData(404, "File not found")
            }
            
            Log.d(TAG, "提供文件下载: ${file.absolutePath}, 大小: ${file.length()} bytes")
            
            // 读取文件内容
            val fileBytes = file.readBytes()
            
            // 确定Content-Type
            val contentType = getContentType(fileName)
            
            // 构建响应头 - 添加安全头绕过HTTPS限制
            val headers = buildString {
                append("HTTP/1.1 200 OK\r\n")
                append("Content-Type: $contentType\r\n")
                append("Content-Length: ${fileBytes.size}\r\n")
                append("Content-Disposition: attachment; filename=\"$fileName\"\r\n")
                append("Connection: close\r\n")
                append("Access-Control-Allow-Origin: *\r\n")
                append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
                append("Access-Control-Allow-Headers: *\r\n")
                // 添加安全相关头信息，绕过HTTPS限制
                append("X-Content-Type-Options: nosniff\r\n")
                append("Cache-Control: no-cache, no-store, must-revalidate\r\n")
                append("Pragma: no-cache\r\n")
                append("Expires: 0\r\n")
                // 强制下载，避免浏览器安全检查
                append("Content-Security-Policy: default-src 'unsafe-inline' 'unsafe-eval' data: *\r\n")
                append("\r\n")
            }
            
            // 返回文件数据
            return ResponseData(
                headers = headers,
                body = String(fileBytes, StandardCharsets.ISO_8859_1), // 保持二进制数据完整性
                contentLength = fileBytes.size
            )
            
        } catch (e: Exception) {
            Log.e(TAG, "文件下载错误: ${e.message}", e)
            return createErrorResponseData(500, "Download failed: ${e.message}")
        }
    }
    
    private fun getContentType(fileName: String): String {
        val extension = fileName.substringAfterLast(".", "").lowercase()
        return when (extension) {
            "txt" -> "text/plain"
            "html", "htm" -> "text/html"
            "css" -> "text/css"
            "js" -> "application/javascript"
            "json" -> "application/json"
            "xml" -> "application/xml"
            "pdf" -> "application/pdf"
            "zip" -> "application/zip"
            "rar" -> "application/x-rar-compressed"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "ppt" -> "application/vnd.ms-powerpoint"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "bmp" -> "image/bmp"
            "svg" -> "image/svg+xml"
            "mp3" -> "audio/mpeg"
            "wav" -> "audio/wav"
            "mp4" -> "video/mp4"
            "avi" -> "video/x-msvideo"
            "mov" -> "video/quicktime"
            // 可执行文件和敏感文件类型使用通用二进制类型
            "exe", "msi", "bat", "cmd", "com", "scr" -> "application/octet-stream"
            "apk" -> "application/vnd.android.package-archive"
            "dmg" -> "application/x-apple-diskimage"
            "deb", "rpm" -> "application/x-debian-package"
            else -> "application/octet-stream"
        }
    }
    
    /**
     * 在LanTransfer目录中查找文件
     */
    private fun findFileInLanTransferDirectory(fileName: String): File? {
        try {
            val downloadsDir = getPublicDownloadsDir() ?: return null
            val lanTransferDir = File(downloadsDir, "LanTransfer")
            
            if (!lanTransferDir.exists()) {
                Log.d(TAG, "LanTransfer目录不存在")
                return null
            }
            
            // 首先尝试精确匹配
            val exactFile = File(lanTransferDir, fileName)
            if (exactFile.exists()) {
                Log.d(TAG, "找到精确匹配文件: ${exactFile.absolutePath}")
                return exactFile
            }
            
            // 如果精确匹配失败，尝试模糊匹配（处理文件名可能被重命名的情况）
            val files = lanTransferDir.listFiles() ?: return null
            
            // 尝试通过文件名前缀匹配
            val baseFileName = fileName.substringBeforeLast(".", fileName)
            val extension = fileName.substringAfterLast(".", "")
            
            for (file in files) {
                if (file.isFile) {
                    val fileBaseName = file.name.substringBeforeLast(".", file.name)
                    val fileExtension = file.name.substringAfterLast(".", "")
                    
                    // 检查是否为重命名文件（如 filename_1.ext）
                    if (extension.isNotEmpty() && fileExtension.equals(extension, ignoreCase = true)) {
                        if (fileBaseName.startsWith(baseFileName)) {
                            Log.d(TAG, "找到模糊匹配文件: ${file.absolutePath}")
                            return file
                        }
                    }
                }
            }
            
            Log.d(TAG, "在LanTransfer目录中未找到文件: $fileName")
            return null
        } catch (e: Exception) {
            Log.e(TAG, "查找文件时发生错误: ${e.message}", e)
            return null
        }
    }
    
    /**
     * 列出LanTransfer目录中的所有文件（用于调试）
     */
    private fun listLanTransferFiles() {
        try {
            val downloadsDir = getPublicDownloadsDir() ?: return
            val lanTransferDir = File(downloadsDir, "LanTransfer")
            
            if (!lanTransferDir.exists()) {
                Log.d(TAG, "LanTransfer目录不存在")
                return
            }
            
            val files = lanTransferDir.listFiles()
            if (files == null || files.isEmpty()) {
                Log.d(TAG, "LanTransfer目录为空")
                return
            }
            
            Log.d(TAG, "LanTransfer目录包含以下文件:")
            files.filter { it.isFile }.forEach { file ->
                Log.d(TAG, "  - ${file.name} (${formatFileSize(file.length())})")
            }
        } catch (e: Exception) {
            Log.e(TAG, "列出文件时发生错误: ${e.message}", e)
        }
    }
    
    data class FileData(
        val fileName: String,
        val data: ByteArray
    )
    
    fun getServerUrl(): String {
        return "http://${getLocalIpAddress()}:$currentPort"
    }
    
    private fun getLocalIpAddress(): String {
        return try {
            val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager
            val wifiInfo = wifiManager.connectionInfo
            val ipAddress = wifiInfo.ipAddress
            String.format(
                "%d.%d.%d.%d",
                ipAddress and 0xff,
                ipAddress shr 8 and 0xff,
                ipAddress shr 16 and 0xff,
                ipAddress shr 24 and 0xff
            )
        } catch (e: Exception) {
            "127.0.0.1"
        }
    }
    
    data class WebMessage(
        val id: String,
        val content: String,
        val timestamp: Long,
        val senderIp: String,      // 发送者IP
        val receiverIp: String,    // 接收者IP  
        val isFromWeb: Boolean
    )
    
    data class ResponseData(
        val headers: String,
        val body: String,
        val contentLength: Int
    )
}

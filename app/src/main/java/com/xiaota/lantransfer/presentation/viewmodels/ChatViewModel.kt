package com.xiaota.lantransfer.presentation.viewmodels

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import com.xiaota.lantransfer.data.models.ConnectionHistory
import com.xiaota.lantransfer.data.models.ChatMessage
import com.xiaota.lantransfer.data.models.MessageType
import com.xiaota.lantransfer.data.models.ConnectionType
import com.xiaota.lantransfer.utils.network.NetworkPermissionHelper
import com.xiaota.lantransfer.network.services.ChatService
import com.xiaota.lantransfer.data.repositories.ConnectionHistoryManager
import com.xiaota.lantransfer.network.services.WebServerService
import com.xiaota.lantransfer.test.helpers.PortTestHelper
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    
    private val chatService = ChatService(application)
    private val historyManager = ConnectionHistoryManager(application)
    private val webServerService = WebServerService(application)
    private val portTestHelper = PortTestHelper(application)
    private var currentReceiverIp: String = ""
    
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()
    
    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()
    
    private val _fileProgress = MutableStateFlow(0f)
    val fileProgress: StateFlow<Float> = _fileProgress.asStateFlow()
    
    private val _selectedFile = MutableStateFlow<File?>(null)
    val selectedFile: StateFlow<File?> = _selectedFile.asStateFlow()
    
    private val _serverStatus = MutableStateFlow("")
    val serverStatus: StateFlow<String> = _serverStatus.asStateFlow()
    
    private val _incomingMessage = MutableStateFlow<ChatMessage?>(null)
    val incomingMessage: StateFlow<ChatMessage?> = _incomingMessage.asStateFlow()
    
    private val _webServerStatus = MutableStateFlow("")
    val webServerStatus: StateFlow<String> = _webServerStatus.asStateFlow()
    
    private val _webServerRunning = MutableStateFlow(false)
    val webServerRunning: StateFlow<Boolean> = _webServerRunning.asStateFlow()
    
    init {
        Log.d("ChatViewModel", "Initializing ChatViewModel")
        setupChatService()
        checkNetworkPermissions()
        
        // 注意：为了避免Web界面显示测试消息，这些测试被注释掉了
        // 如果需要调试，可以临时启用特定的测试
        
        /*
        // 测试消息格式
        viewModelScope.launch {
            kotlinx.coroutines.delay(1000) // 等待1秒后测试消息格式
            MessageTestHelper.runAllTests()
        }
        
        // 测试HTTP请求读取
        viewModelScope.launch {
            kotlinx.coroutines.delay(1500) // 等待1.5秒后测试HTTP请求
            HttpRequestTestHelper.runAllTests()
        }
        
        // 测试HTTP响应格式
        viewModelScope.launch {
            kotlinx.coroutines.delay(2000) // 等待2秒后测试HTTP响应
            HttpResponseTestHelper.runAllTests()
        }
        
        // 测试HTTP响应格式验证
        viewModelScope.launch {
            kotlinx.coroutines.delay(2100) // 等待2.1秒后测试HTTP响应格式
            HttpResponseFormatTestHelper.runAllTests()
        }
        
        // 测试HTTP格式验证
        viewModelScope.launch {
            kotlinx.coroutines.delay(2200) // 等待2.2秒后测试HTTP格式验证
            HttpFormatValidator.runAllTests()
        }
        
        // 测试响应数据处理
        viewModelScope.launch {
            kotlinx.coroutines.delay(2250) // 等待2.25秒后测试响应数据
            ResponseDataTestHelper.runAllTests()
        }
        
        // 测试HTTP请求读取
        viewModelScope.launch {
            kotlinx.coroutines.delay(2270) // 等待2.27秒后测试请求读取
            HttpRequestReaderTestHelper.runAllTests()
        }
        
        // 测试API响应格式
        viewModelScope.launch {
            kotlinx.coroutines.delay(2280) // 等待2.28秒后测试API响应
            ApiResponseTestHelper.runAllTests()
        }
        
        // 测试Web消息解析
        viewModelScope.launch {
            kotlinx.coroutines.delay(2290) // 等待2.29秒后测试Web消息解析
            WebMessageParsingTestHelper.runAllTests()
        }
        
        // 测试App到Web消息传递
        viewModelScope.launch {
            kotlinx.coroutines.delay(2400) // 等待2.4秒后测试App到Web消息传递
            AppToWebMessagingTestHelper.runAllTests(webServerService)
        }
        
        // 测试双向文件传输
        viewModelScope.launch {
            kotlinx.coroutines.delay(2800) // 等待2.8秒后测试双向文件传输
            BidirectionalFileTransferTestHelper.runAllTests(webServerService, application)
        }
        
        // 文件传输调试诊断
        viewModelScope.launch {
            kotlinx.coroutines.delay(3000) // 等待3秒后运行文件传输诊断
            FileTransferDebugHelper.runFullDiagnosis()
        }
        
        // 测试路由匹配逻辑
        viewModelScope.launch {
            kotlinx.coroutines.delay(2500) // 等待2.5秒后测试路由
            RouteTestHelper.runAllTests()
        }
        
        // 测试Web服务器连接
        viewModelScope.launch {
            kotlinx.coroutines.delay(2600) // 等待2.6秒后测试Web服务器
            WebServerTestHelper.runAllTests()
        }
        
        // 测试端口配置
        viewModelScope.launch {
            kotlinx.coroutines.delay(2700) // 等待2.7秒后测试端口
            portTestHelper.testAllPorts { result ->
                Log.d("ChatViewModel", "Port test result: $result")
                if (result.hasConflicts) {
                    Log.e("ChatViewModel", "Port conflicts detected!")
                }
            }
        }
        */
    }
    
    private fun setupChatService() {
        Log.d("ChatViewModel", "Setting up chat service")
        
        chatService.onMessageReceived { message ->
            viewModelScope.launch {
                try {
                    Log.d("ChatViewModel", "Message received: ${message.content}")
                    
                    // 设置发送者IP为当前聊天对象
                    currentReceiverIp = message.senderIp
                    
                    // 创建接收到的消息，确保isFromMe为false
                    val receivedMessage = ChatMessage(
                        id = message.id,
                        senderIp = message.senderIp,
                        receiverIp = message.receiverIp,
                        messageType = message.messageType,
                        content = message.content,
                        fileName = message.fileName,
                        fileSize = message.fileSize,
                        timestamp = message.timestamp,
                        isFromMe = false  // 接收到的消息应该设置为false
                    )
                    
                    // 通知有新消息到达，触发UI更新
                    _incomingMessage.value = receivedMessage
                    
                    val currentMessages = _messages.value.toMutableList()
                    currentMessages.add(receivedMessage)
                    _messages.value = currentMessages
                    
                    // 更新连接历史
                    viewModelScope.launch {
                        // 先检查是否已有该IP的历史记录
                        val existingHistory = historyManager.getHistoryByIp(receivedMessage.senderIp)
                        if (existingHistory == null) {
                            // 如果没有历史记录，创建一个新的
                            historyManager.addConnectionHistory(
                                deviceName = "来自 ${receivedMessage.senderIp}",
                                ipAddress = receivedMessage.senderIp,
                                connectionType = ConnectionType.MANUAL_CONNECTION
                            )
                        } else {
                            // 如果有历史记录，更新最后消息
                            historyManager.updateLastMessage(
                                ipAddress = receivedMessage.senderIp,
                                messageContent = receivedMessage.content,
                                messageCount = currentMessages.size
                            )
                        }
                    }
                    
                    Log.d("ChatViewModel", "Message processed successfully")
                    
                    // 延迟清除新消息状态，避免重复触发
                    kotlinx.coroutines.delay(100)
                    _incomingMessage.value = null
                    
                } catch (e: Exception) {
                    Log.e("ChatViewModel", "Error processing received message: ${e.message}", e)
                }
            }
        }
        
        chatService.onFileReceived { fileName, filePath, fileSize, senderIp ->
            viewModelScope.launch {
                try {
                    Log.d("ChatViewModel", "File received: $fileName, size: $fileSize, from: $senderIp")
                    
                    val fileMessage = ChatMessage(
                        senderIp = senderIp,
                        receiverIp = getLocalIpAddress(),
                        messageType = MessageType.FILE,
                        content = filePath,
                        fileName = fileName,
                        fileSize = fileSize,
                        isFromMe = false
                    )
                    
                    // 如果这是第一个消息，设置发送者IP为当前聊天对象
                    if (currentReceiverIp.isEmpty()) {
                        currentReceiverIp = senderIp
                    }
                    
                    // 通知有新文件到达，触发UI更新
                    _incomingMessage.value = fileMessage
                    
                    val currentMessages = _messages.value.toMutableList()
                    currentMessages.add(fileMessage)
                    _messages.value = currentMessages
                    
                    // 更新连接历史
                    viewModelScope.launch {
                        // 先检查是否已有该IP的历史记录
                        val existingHistory = historyManager.getHistoryByIp(fileMessage.senderIp)
                        if (existingHistory == null) {
                            // 如果没有历史记录，创建一个新的
                            historyManager.addConnectionHistory(
                                deviceName = "来自 ${fileMessage.senderIp}",
                                ipAddress = fileMessage.senderIp,
                                connectionType = ConnectionType.MANUAL_CONNECTION
                            )
                        } else {
                            // 如果有历史记录，更新最后消息
                            historyManager.updateLastMessage(
                                ipAddress = fileMessage.senderIp,
                                messageContent = "文件: ${fileMessage.fileName ?: "未知文件"}",
                                messageCount = currentMessages.size
                            )
                        }
                    }
                    
                    Log.d("ChatViewModel", "File message processed successfully")
                    
                    // 延迟清除新消息状态，避免重复触发
                    kotlinx.coroutines.delay(100)
                    _incomingMessage.value = null
                    
                } catch (e: Exception) {
                    Log.e("ChatViewModel", "Error processing received file: ${e.message}", e)
                }
            }
        }
        
        // 延迟启动服务器，确保权限检查完成
        viewModelScope.launch {
            kotlinx.coroutines.delay(1000) // 等待1秒
            Log.d("ChatViewModel", "Starting chat server...")
            chatService.startChatServer()
            Log.d("ChatViewModel", "Chat server start command sent")
            
            // 先设置Web服务器消息回调，确保在服务器启动前就准备好
            Log.d("ChatViewModel", "Setting up web server message callback...")
            webServerService.onMessageReceived { sender, message ->
                Log.d("ChatViewModel", "Message received from web: '$message' from sender: '$sender'")
                Log.d("ChatViewModel", "Message length: ${message.length}")
                
                viewModelScope.launch {
                    try {
                        // 检查是否是Web文件上传通知
                        if (message.startsWith("WEB_FILE_UPLOAD:")) {
                            handleWebFileUpload(message)
                        } else {
                            // 处理普通Web消息
                            handleWebTextMessage(message, sender)
                        }
                    } catch (e: Exception) {
                        Log.e("ChatViewModel", "Error processing web message: ${e.message}", e)
                    }
                }
            }
            
            // 启动Web服务器
            kotlinx.coroutines.delay(500) // 等待500ms
            Log.d("ChatViewModel", "Starting web server...")
            webServerService.startServer()
            
            // 等待服务器启动并检查状态
            kotlinx.coroutines.delay(2000) // 等待2秒让服务器启动
            Log.d("ChatViewModel", "Checking web server status...")
            
            if (webServerService.isServerRunning()) {
                // 测试端口连接
                val portAccessible = webServerService.testPortConnection()
                Log.d("ChatViewModel", "Port connection test result: $portAccessible")
                
                // 只要服务器在运行，就认为它是可用的
                _webServerStatus.value = webServerService.getServerUrl()
                _webServerRunning.value = true
                Log.d("ChatViewModel", "Web server is running at: ${webServerService.getServerUrl()}")
                Log.d("ChatViewModel", "Web server port: ${webServerService.getCurrentPort()}")
                Log.d("ChatViewModel", webServerService.getServerStatusInfo())
                
                if (!portAccessible) {
                    Log.w("ChatViewModel", "Web server is running but port test failed - this might be normal")
                }
            } else {
                Log.e("ChatViewModel", "Web server failed to start!")
                _webServerStatus.value = "Web服务器启动失败"
                _webServerRunning.value = false
            }
            
            // 发送测试消息验证Web服务器回调
            kotlinx.coroutines.delay(500) // 等待500ms
            Log.d("ChatViewModel", "Sending test message to verify web server callback...")
            webServerService.addMessageFromApp("Web服务器启动成功！")
            
            // 检查服务器状态
            kotlinx.coroutines.delay(1500) // 等待1.5秒
            val status = chatService.getServerStatus()
            _serverStatus.value = status
            Log.d("ChatViewModel", "Server status: $status")
        }
    }
    
    fun startChat(receiverIp: String) {
        currentReceiverIp = receiverIp
        // 不要清空消息列表，保留已有的消息
        // 如果消息列表为空，说明是第一次聊天，保持空列表
        // 如果消息列表不为空，说明已经有消息了，保留它们
        Log.d("ChatViewModel", "Starting chat with $receiverIp, current messages count: ${_messages.value.size}")
    }
    
    fun startNewChat(receiverIp: String, deviceName: String = "未知设备", connectionType: ConnectionType = ConnectionType.MANUAL_CONNECTION) {
        currentReceiverIp = receiverIp
        _messages.value = emptyList()
        
        // 记录连接历史
        viewModelScope.launch {
            historyManager.addConnectionHistory(deviceName, receiverIp, connectionType)
        }
        
        Log.d("ChatViewModel", "Starting new chat with $receiverIp, cleared messages")
    }
    
    fun sendTextMessage(text: String) {
        if (text.trim().isEmpty() || currentReceiverIp.isEmpty()) return
        
        val message = ChatMessage(
            senderIp = getLocalIpAddress(),
            receiverIp = currentReceiverIp,
            messageType = MessageType.TEXT,
            content = text,
            isFromMe = true
        )
        
        // 先添加到本地消息列表
        val currentMessages = _messages.value.toMutableList()
        currentMessages.add(message)
        _messages.value = currentMessages
        
        // 更新连接历史
        viewModelScope.launch {
            historyManager.updateLastMessage(
                ipAddress = currentReceiverIp,
                messageContent = text,
                messageCount = currentMessages.size
            )
        }
        
        // 发送消息
        _isSending.value = true
        chatService.sendTextMessage(currentReceiverIp, text) { success ->
            viewModelScope.launch {
                _isSending.value = false
                if (!success) {
                    // 发送失败，可以在这里处理重试逻辑
                }
            }
        }
        
        // 【安全修复】只有发给Web端的消息才同步到Web服务器
        if (currentReceiverIp == "web" || currentReceiverIp == "Web聊天" || currentReceiverIp.startsWith("Web")) {
            Log.d("ChatViewModel", "Syncing message to web server: receiver is web")
            webServerService.addMessageFromApp(
                content = text,
                senderIp = getLocalIpAddress(),
                receiverIp = "web"
            )
        } else {
            Log.d("ChatViewModel", "NOT syncing to web server: receiver is $currentReceiverIp (not web)")
        }
    }
    
    fun selectFile(uri: Uri) {
        viewModelScope.launch {
            try {
                val inputStream = getApplication<Application>().contentResolver.openInputStream(uri)
                val fileName = getFileName(uri)
                val tempFile = File(getApplication<Application>().cacheDir, fileName)
                
                Log.d("ChatViewModel", "Selected file: $fileName, URI: $uri")
                
                inputStream?.use { input ->
                    tempFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                
                Log.d("ChatViewModel", "File saved to: ${tempFile.absolutePath}, size: ${tempFile.length()}")
                _selectedFile.value = tempFile
            } catch (e: Exception) {
                Log.e("ChatViewModel", "Error selecting file: ${e.message}", e)
                // 处理文件选择错误
            }
        }
    }
    
    fun sendSelectedFile() {
        val file = _selectedFile.value ?: return
        if (currentReceiverIp.isEmpty()) return
        
        Log.d("ChatViewModel", "Sending file: ${file.name}, size: ${file.length()}, to: $currentReceiverIp")
        
        // 检查是否是Web聊天
        if (currentReceiverIp == "web" || currentReceiverIp == "Web聊天" || currentReceiverIp.startsWith("Web")) {
            Log.d("ChatViewModel", "Sending file to Web - using direct sharing instead of socket connection")
            handleWebFileSharing(file)
            return
        }
        
        // 对于真实IP地址，使用socket连接发送
        // 先测试连接
        chatService.testConnection(currentReceiverIp) { connectionSuccess ->
            if (!connectionSuccess) {
                Log.e("ChatViewModel", "Connection test failed, cannot send file")
                viewModelScope.launch {
                    _isSending.value = false
                    _fileProgress.value = 0f
                }
                return@testConnection
            }
            
            Log.d("ChatViewModel", "Connection test successful, proceeding with file transfer")
            
            val message = ChatMessage(
                senderIp = getLocalIpAddress(),
                receiverIp = currentReceiverIp,
                messageType = MessageType.FILE,
                content = file.absolutePath,
                fileName = file.name,
                fileSize = file.length(),
                isFromMe = true
            )
            
            // 先添加到本地消息列表
            viewModelScope.launch {
                val currentMessages = _messages.value.toMutableList()
                currentMessages.add(message)
                _messages.value = currentMessages
                
                // 更新连接历史
                historyManager.updateLastMessage(
                    ipAddress = currentReceiverIp,
                    messageContent = "文件: ${file.name}",
                    messageCount = currentMessages.size
                )
            }
            
            // 发送文件
            _isSending.value = true
            _fileProgress.value = 0f
            
            chatService.sendFile(
                receiverIp = currentReceiverIp,
                filePath = file.absolutePath,
                onProgress = { progress ->
                    viewModelScope.launch {
                        _fileProgress.value = progress
                        Log.d("ChatViewModel", "File transfer progress: ${(progress * 100).toInt()}%")
                    }
                },
                onResult = { success ->
                    viewModelScope.launch {
                        _isSending.value = false
                        _fileProgress.value = 0f
                        _selectedFile.value = null
                        
                        if (success) {
                            Log.d("ChatViewModel", "File sent successfully")
                            // 【安全修复】只有发给Web端的文件才同步到Web服务器
                            if (currentReceiverIp == "web" || currentReceiverIp == "Web聊天" || currentReceiverIp.startsWith("Web")) {
                                Log.d("ChatViewModel", "Syncing file to web server: receiver is web")
                                webServerService.addFileFromApp(file.name, file.absolutePath, file.length())
                            } else {
                                Log.d("ChatViewModel", "NOT syncing file to web server: receiver is $currentReceiverIp (not web)")
                            }
                        } else {
                            Log.e("ChatViewModel", "File send failed")
                            // 发送失败，可以在这里处理重试逻辑
                        }
                    }
                }
            )
        }
    }
    
    private fun handleWebFileSharing(file: File) {
        viewModelScope.launch {
            try {
                Log.d("ChatViewModel", "Handling Web file sharing for: ${file.name}")
                
                // 模拟发送过程，显示进度
                _isSending.value = true
                _fileProgress.value = 0f
                
                // 模拟进度更新
                for (i in 1..10) {
                    kotlinx.coroutines.delay(50) // 模拟传输时间
                    _fileProgress.value = i / 10f
                }
                
                // 创建文件消息
                val message = ChatMessage(
                    senderIp = getLocalIpAddress(),
                    receiverIp = "web",
                    messageType = MessageType.FILE,
                    content = file.absolutePath,
                    fileName = file.name,
                    fileSize = file.length(),
                    isFromMe = true
                )
                
                // 添加到本地消息列表
                val currentMessages = _messages.value.toMutableList()
                currentMessages.add(message)
                _messages.value = currentMessages
                
                // 直接添加到Web服务器的共享文件
                webServerService.addFileFromApp(file.name, file.absolutePath, file.length())
                
                // 更新连接历史
                historyManager.updateLastMessage(
                    ipAddress = "web",
                    messageContent = "文件: ${file.name}",
                    messageCount = currentMessages.size
                )
                
                Log.d("ChatViewModel", "Web file sharing completed successfully")
                
            } catch (e: Exception) {
                Log.e("ChatViewModel", "Error in Web file sharing: ${e.message}", e)
            } finally {
                _isSending.value = false
                _fileProgress.value = 0f
                _selectedFile.value = null
            }
        }
    }
    
    fun clearSelectedFile() {
        _selectedFile.value = null
    }
    
    fun testConnection(targetIp: String, onResult: (Boolean) -> Unit) {
        chatService.testConnection(targetIp, onResult)
    }
    
    fun testLocalServer(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val localIp = getLocalIpAddress()
                Log.d("ChatViewModel", "Testing local server on $localIp")
                chatService.testConnection(localIp) { success ->
                    Log.d("ChatViewModel", "Local server test result: $success")
                    onResult(success)
                }
            } catch (e: Exception) {
                Log.e("ChatViewModel", "Local server test error: ${e.message}")
                onResult(false)
            }
        }
    }
    
    fun clearIncomingMessage() {
        _incomingMessage.value = null
    }
    
    private fun handleWebFileUpload(uploadMessage: String) {
        try {
            Log.d("ChatViewModel", "Processing web file upload: $uploadMessage")
            
            // 解析上传消息格式: WEB_FILE_UPLOAD:fileName:filePath:fileSize
            val parts = uploadMessage.split(":")
            if (parts.size >= 4) {
                val fileName = parts[1]
                val filePath = parts[2]
                val fileSize = parts[3].toLongOrNull() ?: 0L
                
                Log.d("ChatViewModel", "Web file uploaded: $fileName, size: $fileSize")
                
                // 创建文件消息
                val fileMessage = ChatMessage(
                    senderIp = "web",
                    receiverIp = getLocalIpAddress(),
                    messageType = MessageType.FILE,
                    content = filePath,
                    fileName = fileName,
                    fileSize = fileSize,
                    isFromMe = false
                )
                
                // 如果当前没有聊天对象，设置为web
                if (currentReceiverIp.isEmpty()) {
                    currentReceiverIp = "web"
                }
                
                // 通知有新文件到达，触发UI更新
                _incomingMessage.value = fileMessage
                
                val currentMessages = _messages.value.toMutableList()
                currentMessages.add(fileMessage)
                _messages.value = currentMessages
                
                Log.d("ChatViewModel", "Web file message added to chat: $fileName")
                
                // 更新连接历史
                viewModelScope.launch {
                    val existingHistory = historyManager.getHistoryByIp("web")
                    if (existingHistory == null) {
                        historyManager.addConnectionHistory(
                            deviceName = "Web浏览器",
                            ipAddress = "web",
                            connectionType = ConnectionType.MANUAL_CONNECTION
                        )
                    } else {
                        historyManager.updateLastMessage(
                            ipAddress = "web",
                            messageContent = "文件: $fileName",
                            messageCount = currentMessages.size
                        )
                    }
                }
                
                // 延迟清除新消息状态
                viewModelScope.launch {
                    kotlinx.coroutines.delay(100)
                    _incomingMessage.value = null
                }
                
            } else {
                Log.w("ChatViewModel", "Invalid web file upload message format: $uploadMessage")
            }
            
        } catch (e: Exception) {
            Log.e("ChatViewModel", "Error handling web file upload: ${e.message}", e)
        }
    }
    
    private fun handleWebTextMessage(message: String, sender: String) {
        try {
            Log.d("ChatViewModel", "Processing web text message: $message from $sender")
            
            // 如果当前没有对话，自动开始与Web的对话
            if (currentReceiverIp.isEmpty()) {
                currentReceiverIp = "web"
                Log.d("ChatViewModel", "Auto-starting chat with web, current receiver IP: $currentReceiverIp")
            }
            
            // 将Web消息转换为ChatMessage并添加到消息列表
            val webMessage = ChatMessage(
                senderIp = "web",
                receiverIp = getLocalIpAddress(),
                messageType = MessageType.TEXT,
                content = message,
                isFromMe = false
            )
            
            Log.d("ChatViewModel", "Created ChatMessage: senderIp='${webMessage.senderIp}', content='${webMessage.content}', isFromMe=${webMessage.isFromMe}")
            
            val currentMessages = _messages.value.toMutableList()
            currentMessages.add(webMessage)
            _messages.value = currentMessages
            
            Log.d("ChatViewModel", "Web message added to chat, total messages: ${currentMessages.size}")
            
            // 通知有新消息到达，触发UI自动切换到聊天页面
            _incomingMessage.value = webMessage
            viewModelScope.launch {
                try {
                    kotlinx.coroutines.delay(100)
                } finally {
                    _incomingMessage.value = null
                }
            }
            
            // 更新连接历史
            viewModelScope.launch {
                val existingHistory = historyManager.getHistoryByIp("web")
                if (existingHistory == null) {
                    historyManager.addConnectionHistory(
                        deviceName = "Web浏览器",
                        ipAddress = "web",
                        connectionType = ConnectionType.MANUAL_CONNECTION
                    )
                } else {
                    historyManager.updateLastMessage(
                        ipAddress = "web",
                        messageContent = message,
                        messageCount = currentMessages.size
                    )
                }
            }
            
        } catch (e: Exception) {
            Log.e("ChatViewModel", "Error handling web text message: ${e.message}", e)
        }
    }
    
    fun getFileSavePathInfo(): String {
        return ChatService.getFileSavePathInfo(getApplication())
    }
    
    // 获取连接历史
    fun getConnectionHistory() = historyManager.getAllHistory()
    
    // 删除连接历史
    fun deleteConnectionHistory(history: ConnectionHistory) {
        viewModelScope.launch {
            historyManager.deleteHistory(history)
        }
    }
    
    // 清空所有连接历史
    fun clearAllConnectionHistory() {
        viewModelScope.launch {
            historyManager.clearAllHistory()
        }
    }
    
    private fun getFileName(uri: Uri): String {
        val cursor = getApplication<Application>().contentResolver.query(uri, null, null, null, null)
        return cursor?.use {
            val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            it.moveToFirst()
            it.getString(nameIndex)
        } ?: "unknown_file"
    }
    
    private fun getLocalIpAddress(): String {
        return try {
            val wifiManager = getApplication<Application>().getSystemService(android.content.Context.WIFI_SERVICE) as android.net.wifi.WifiManager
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
    
    private fun checkNetworkPermissions() {
        val permissionHelper = NetworkPermissionHelper(getApplication())
        val hasPermissions = permissionHelper.checkNetworkPermissions()
        val isNetworkAvailable = permissionHelper.isNetworkAvailable()
        val networkType = permissionHelper.getNetworkType()
        
        Log.d("ChatViewModel", "Network permissions: $hasPermissions")
        Log.d("ChatViewModel", "Network available: $isNetworkAvailable")
        Log.d("ChatViewModel", "Network type: $networkType")
        
        if (!hasPermissions) {
            Log.e("ChatViewModel", "Missing network permissions!")
        }
        
        if (!isNetworkAvailable) {
            Log.e("ChatViewModel", "No network connection available!")
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        chatService.stopChatServer()
        webServerService.stopServer()
    }
}

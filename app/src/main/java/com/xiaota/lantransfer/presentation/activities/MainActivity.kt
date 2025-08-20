package com.xiaota.lantransfer.presentation.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Web

import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.Bitmap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.List
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xiaota.lantransfer.presentation.ui.theme.MyApplicationTheme
import com.xiaota.lantransfer.presentation.viewmodels.ChatViewModel
import com.xiaota.lantransfer.presentation.viewmodels.NetworkViewModel
import com.xiaota.lantransfer.presentation.screens.ChatScreen
import com.xiaota.lantransfer.presentation.screens.DeviceListScreen
import com.xiaota.lantransfer.presentation.screens.ConnectionHistoryScreen
import com.xiaota.lantransfer.network.services.NetworkDeviceService
import com.xiaota.lantransfer.utils.qr.QRCodeUtils
import com.xiaota.lantransfer.data.models.ConnectionType
import com.xiaota.lantransfer.data.models.ChatMessage
import com.xiaota.lantransfer.data.models.MessageType
import com.xiaota.lantransfer.utils.network.NetworkDiagnosticDialog
import com.xiaota.lantransfer.utils.network.NetworkDiagnostic

class MainActivity : ComponentActivity() {
    
    private val networkViewModel: NetworkViewModel by viewModels()
    private val chatViewModel: ChatViewModel by viewModels()
    
    private var showDeviceList by mutableStateOf(false)
    private var currentChatDevice by mutableStateOf<NetworkDeviceService.DeviceInfo?>(null)
    private var showIpInput by mutableStateOf(false)
    private var isConnecting by mutableStateOf(false)
    private var showNetworkDiagnostic by mutableStateOf(false)
    private var showConnectionHistory by mutableStateOf(false)
    private var showWebServerInfo by mutableStateOf(false) // Added for web server info
    private var showQRCode by mutableStateOf(false) // Added for QR code display
    private var showWebQRCode by mutableStateOf(false) // Added for Web QR code display
    
    // 二维码扫描结果处理
    private val qrScanLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.let { data ->
                val deviceName = data.getStringExtra("deviceName") ?: "扫描设备"
                val ipAddress = data.getStringExtra("ipAddress")
                val port = data.getIntExtra("port", -1)
                val timestamp = data.getLongExtra("timestamp", System.currentTimeMillis())
                
                if (ipAddress != null) {
                    Log.d("MainActivity", "QR扫描成功: $deviceName, $ipAddress")
                    // 创建虚拟设备信息并连接
                    val virtualDevice = NetworkDeviceService.DeviceInfo(
                        deviceName = deviceName,
                        ipAddress = ipAddress,
                        timestamp = timestamp
                    )
                    currentChatDevice = virtualDevice
                    // 启动新的聊天会话
                    chatViewModel.startNewChat(ipAddress, deviceName, ConnectionType.QR_CODE_SCAN)
                    Toast.makeText(this@MainActivity, "通过二维码连接到 $deviceName", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                NetworkTransferApp()
            }
        }
    }
    
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun NetworkTransferApp() {
        val isSearching by networkViewModel.isSearching.collectAsState(initial = false)
        val discoveredDevices by networkViewModel.discoveredDevices.collectAsState(initial = emptyList())
        val searchMessage by networkViewModel.searchMessage.collectAsState(initial = "")
        val serverStatus by chatViewModel.serverStatus.collectAsState(initial = "")
        val incomingMessage by chatViewModel.incomingMessage.collectAsState(initial = null)
        val connectionHistory by chatViewModel.getConnectionHistory().collectAsState(initial = emptyList())
        val webServerStatus by chatViewModel.webServerStatus.collectAsState(initial = "") // Observe web server status
        val webServerRunning by chatViewModel.webServerRunning.collectAsState(initial = false) // Observe web server running status
        var processedMessageId by remember { mutableStateOf<String?>(null) }
        
        var ipInput by remember { mutableStateOf("") }
        var ipInputError by remember { mutableStateOf("") }
        
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            floatingActionButton = {
                // 只在非聊天页面显示悬浮按钮
                if (currentChatDevice == null) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // IP连接按钮
                        FloatingActionButton(
                            onClick = {
                                showIpInput = !showIpInput
                                if (!showIpInput) {
                                    ipInput = ""
                                    ipInputError = ""
                                }
                            },
                            containerColor = if (showIpInput) MaterialTheme.colorScheme.errorContainer 
                                           else MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = if (showIpInput) MaterialTheme.colorScheme.onErrorContainer 
                                         else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add                             ,
                                contentDescription = "输入IP连接"
                            )
                        }
                        
                        // 二维码扫描按钮
                        FloatingActionButton(
                            onClick = { 
                                Log.d("MainActivity", "启动二维码扫描")
                                val intent = Intent(this@MainActivity, QRScanActivity::class.java)
                                qrScanLauncher.launch(intent)
                            },
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = "扫描二维码"
                            )
                        }
                        
                        // 显示二维码按钮
                        FloatingActionButton(
                            onClick = { 
                                Log.d("MainActivity", "显示设备二维码")
                                showQRCode = true
                            },
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCode,
                                contentDescription = "显示二维码"
                            )
                        }
                        
                        // Web二维码按钮 (仅在web服务器运行时显示)
                        if (webServerRunning) {
                            FloatingActionButton(
                                onClick = { 
                                    Log.d("MainActivity", "显示Web二维码")
                                    showWebQRCode = true
                                },
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(56.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Web,
                                    contentDescription = "显示Web二维码"
                                )
                            }
                        }
                        
                        // 历史记录按钮
                        FloatingActionButton(
                            onClick = { showConnectionHistory = true },
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.List,
                                contentDescription = "连接历史"
                            )
                        }
                        
                        // 搜索设备按钮
                        FloatingActionButton(
                            onClick = {
                                if (isSearching) {
                                    networkViewModel.stopSearch()
                                    showDeviceList = false
                                } else {
                                    networkViewModel.startSearch()
                                    showDeviceList = true
                                }
                            },
                            containerColor = if (isSearching) MaterialTheme.colorScheme.errorContainer 
                                           else MaterialTheme.colorScheme.primaryContainer,
                            contentColor = if (isSearching) MaterialTheme.colorScheme.onErrorContainer 
                                         else MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            if (isSearching) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "搜索设备"
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // 主界面内容
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // 应用图标
                    Surface(
                        modifier = Modifier.size(120.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "📱",
                                fontSize = 60.sp
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    // 应用标题
                    Text(
                        text = "局域网传输",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // 应用描述
                    Text(
                        text = "点击右下角按钮搜索设备、扫描或显示二维码、分享Web聊天、直接输入IP连接",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // 本地IP地址
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "本机IP地址",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = getLocalIpAddress(),
                                fontSize = 14.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            
                            if (serverStatus.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "服务器: $serverStatus",
                                    fontSize = 10.sp,
                                    color = if (serverStatus.contains("Running")) 
                                        MaterialTheme.colorScheme.primary 
                                    else 
                                        MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                    
                    // Web服务器状态显示
                    if (webServerRunning) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showWebServerInfo = true },
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Language,
                                        contentDescription = "Web服务器",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (webServerStatus.isNotEmpty()) {
                                            "Web聊天服务已启动 (端口: ${webServerStatus.substringAfterLast(":").substringBefore("/")})"
                                        } else {
                                            "Web聊天服务已启动"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Text(
                                    text = "点击查看访问地址",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // 网络诊断按钮
                    Button(
                        onClick = { showNetworkDiagnostic = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("网络诊断")
                    }
                    
                    Spacer(modifier = Modifier.height(32.dp))
                    
                    // 状态信息
                    if (searchMessage.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isSearching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = searchMessage,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
                
                // 聊天页面
                currentChatDevice?.let { device ->
                    ChatScreen(
                        deviceInfo = device,
                        viewModel = chatViewModel,
                        onBack = {
                            currentChatDevice = null
                        }
                    )
                }
                
                // 监听新消息，自动切换到聊天页面
                incomingMessage?.let { message: ChatMessage ->
                    val messageId = "${message.senderIp}_${message.timestamp}"
                    if (processedMessageId != messageId) {
                        LaunchedEffect(messageId) {
                            try {
                                Log.d("MainActivity", "Processing incoming message from ${message.senderIp}")
                                Log.d("MainActivity", "Message content: '${message.content}'")
                                Log.d("MainActivity", "Message senderIp: '${message.senderIp}'")
                                Log.d("MainActivity", "Is web message: ${message.senderIp == "web"}")
                                processedMessageId = messageId
                                
                                if (currentChatDevice == null) {
                                    // 创建虚拟设备信息
                                    val deviceName = if (message.senderIp == "web") "Web浏览器" else "来自 ${message.senderIp} 的消息"
                                    val ipAddress = if (message.senderIp == "web") "web" else message.senderIp
                                    
                                    Log.d("MainActivity", "Creating virtual device: name='$deviceName', ip='$ipAddress'")
                                    
                                    val virtualDevice = NetworkDeviceService.DeviceInfo(
                                        deviceName = deviceName,
                                        ipAddress = ipAddress,
                                        timestamp = System.currentTimeMillis()
                                    )
                                    currentChatDevice = virtualDevice
                                    Log.d("MainActivity", "Auto-switched to chat with ${message.senderIp}")
                                }
                            } catch (e: Exception) {
                                Log.e("MainActivity", "Error switching to chat: ${e.message}", e)
                            }
                        }
                    }
                }
                
                // IP输入弹窗
                if (showIpInput && currentChatDevice == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "直接连接",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                Text(
                                    text = "输入目标设备的IP地址",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                OutlinedTextField(
                                    value = ipInput,
                                    onValueChange = { 
                                        ipInput = it
                                        ipInputError = ""
                                    },
                                    label = { Text("IP地址") },
                                    placeholder = { Text("例如: 192.168.1.100") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Done
                                    ),
                                    isError = ipInputError.isNotEmpty(),
                                    supportingText = if (ipInputError.isNotEmpty()) {
                                        { Text(ipInputError, color = MaterialTheme.colorScheme.error) }
                                    } else null,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            showIpInput = false
                                            ipInput = ""
                                            ipInputError = ""
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    ) {
                                        Text("取消")
                                    }
                                    
                                    Button(
                                        onClick = {
                                            if (ipInput.trim().isEmpty()) {
                                                ipInputError = "请输入IP地址"
                                                return@Button
                                            }
                                            
                                            if (!isValidIpAddress(ipInput.trim())) {
                                                ipInputError = "IP地址格式不正确"
                                                return@Button
                                            }
                                            
                                            // 创建虚拟设备信息并连接
                                            val targetIp = ipInput.trim()
                                            isConnecting = true
                                            
                                            // 测试连接
                                            chatViewModel.testConnection(targetIp) { success ->
                                                isConnecting = false
                                                if (success) {
                                                    val virtualDevice = NetworkDeviceService.DeviceInfo(
                                                        deviceName = "手动连接设备",
                                                        ipAddress = targetIp,
                                                        timestamp = System.currentTimeMillis()
                                                    )
                                                    currentChatDevice = virtualDevice
                                                    // 启动新的聊天会话
                                                    chatViewModel.startNewChat(targetIp, "手动连接设备", ConnectionType.MANUAL_CONNECTION)
                                                    showIpInput = false
                                                    ipInput = ""
                                                    ipInputError = ""
                                                    Log.d("MainActivity", "Successfully connected to $targetIp")
                                                } else {
                                                    ipInputError = "连接失败，请检查IP地址和网络。确保目标设备已启动应用并处于同一网络。"
                                                    Log.e("MainActivity", "Failed to connect to $targetIp")
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        enabled = !isConnecting
                                    ) {
                                        if (isConnecting) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        } else {
                                            Text("连接")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                
                // 网络诊断弹窗
                if (showNetworkDiagnostic) {
                    NetworkDiagnosticDialog(
                        onClose = { showNetworkDiagnostic = false },
                        onTestConnection = { targetIp, onResult ->
                            val diagnostic = NetworkDiagnostic(this@MainActivity)
                            diagnostic.testNetworkConnectivity(targetIp) { result ->
                                Log.d("MainActivity", "Network diagnostic result: $result")
                                onResult(result)
                            }
                        },
                        onTestLocalServer = { onResult ->
                            chatViewModel.testLocalServer(onResult)
                        }
                    )
                }
                
                // 设备列表弹窗
                if (showDeviceList && currentChatDevice == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        DeviceListScreen(
                            devices = discoveredDevices,
                            searchMessage = searchMessage,
                            isSearching = isSearching,
                            onDeviceClick = { device ->
                                currentChatDevice = device
                                // 启动新的聊天会话
                                chatViewModel.startNewChat(device.ipAddress, device.deviceName, ConnectionType.DEVICE_DISCOVERY)
                                showDeviceList = false
                                networkViewModel.stopSearch()
                            },
                            onClose = {
                                showDeviceList = false
                                networkViewModel.stopSearch()
                            }
                        )
                    }
                }
                
                // Web服务器信息弹窗
                if (showWebServerInfo && currentChatDevice == null) {
                    var testResult by remember { mutableStateOf<String?>(null) }
                    var isTesting by remember { mutableStateOf(false) }
                    
                    AlertDialog(
                        onDismissRequest = { showWebServerInfo = false },
                        title = {
                            Text("Web聊天服务")
                        },
                        text = {
                            Column {
                                Text("您可以通过以下地址在浏览器中访问聊天页面：")
                                Spacer(modifier = Modifier.height(8.dp))
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Text(
                                        text = webServerStatus,
                                        modifier = Modifier.padding(12.dp),
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                        fontSize = 14.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                
                                // 测试结果显示
                                testResult?.let { result ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (result.contains("成功")) 
                                                MaterialTheme.colorScheme.primaryContainer 
                                            else 
                                                MaterialTheme.colorScheme.errorContainer
                                        )
                                    ) {
                                        Text(
                                            text = result,
                                            modifier = Modifier.padding(12.dp),
                                            fontSize = 12.sp,
                                            color = if (result.contains("成功")) 
                                                MaterialTheme.colorScheme.onPrimaryContainer 
                                            else 
                                                MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                                
                                Text(
                                    text = "• 确保您的设备与电脑在同一局域网内\n• 在浏览器中输入上述地址即可访问\n• 支持文本消息发送和接收\n• 如果无法访问，请点击下方测试按钮",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        confirmButton = {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TextButton(
                                    onClick = {
                                        isTesting = true
                                        testResult = null
                                        // 测试Web服务器
                                        // 这里可以添加测试逻辑
                                    }
                                ) {
                                    if (isTesting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text("测试连接")
                                    }
                                }
                                TextButton(
                                    onClick = { showWebServerInfo = false }
                                ) {
                                    Text("确定")
                                }
                            }
                        }
                    )
                }
                
                // 连接历史弹窗
                if (showConnectionHistory && currentChatDevice == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ConnectionHistoryScreen(
                            histories = connectionHistory,
                            onHistoryClick = { history ->
                                // 创建虚拟设备信息并连接
                                val virtualDevice = NetworkDeviceService.DeviceInfo(
                                    deviceName = history.deviceName,
                                    ipAddress = history.ipAddress,
                                    timestamp = System.currentTimeMillis()
                                )
                                currentChatDevice = virtualDevice
                                // 启动新的聊天会话
                                chatViewModel.startNewChat(history.ipAddress, history.deviceName, history.connectionType)
                                showConnectionHistory = false
                            },
                            onDeleteHistory = { history ->
                                chatViewModel.deleteConnectionHistory(history)
                            },
                            onClearAllHistory = {
                                chatViewModel.clearAllConnectionHistory()
                            },
                            onClose = {
                                showConnectionHistory = false
                            }
                        )
                    }
                }
                
                // 二维码显示弹窗
                if (showQRCode && currentChatDevice == null) {
                    QRCodeDisplayDialog(
                        onClose = { showQRCode = false }
                    )
                }
                
                // Web二维码显示弹窗
                if (showWebQRCode && currentChatDevice == null) {
                    WebQRCodeDisplayDialog(
                        webServerStatus = webServerStatus,
                        onClose = { showWebQRCode = false }
                    )
                }

        }
    }
    }
    
    private fun getLocalIpAddress(): String {
        return try {
            val wifiManager = getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager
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
    
    private fun isValidIpAddress(ip: String): Boolean {
        val ipPattern = Regex("^((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$")
        return ipPattern.matches(ip)
    }
    
    @Composable
    fun QRCodeDisplayDialog(onClose: () -> Unit) {
        var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
        var isGenerating by remember { mutableStateOf(true) }
        
        // 生成二维码
        LaunchedEffect(Unit) {
            try {
                val localIp = getLocalIpAddress()
                val deviceName = android.os.Build.MODEL ?: "Android设备"
                
                Log.d("MainActivity", "生成二维码: $deviceName, $localIp")
                
                val qrContent = QRCodeUtils.generateConnectionQRContent(
                    deviceName = deviceName,
                    ipAddress = localIp,
                    port = null
                )
                
                val bitmap = QRCodeUtils.generateQRCode(qrContent, 400, 400)
                qrBitmap = bitmap
                isGenerating = false
                
                if (bitmap == null) {
                    Log.e("MainActivity", "二维码生成失败")
                }
            } catch (e: Exception) {
                Log.e("MainActivity", "生成二维码时出错: ${e.message}", e)
                isGenerating = false
            }
        }
        
        AlertDialog(
            onDismissRequest = onClose,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCode,
                        contentDescription = "二维码",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text("设备连接二维码")
                }
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("正在生成二维码...")
                    } else {
                        qrBitmap?.let { bitmap ->
                            Card(
                                modifier = Modifier
                                    .size(300.dp)
                                    .padding(8.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                            ) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "连接二维码",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp)
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Text(
                                text = "设备名称: ${android.os.Build.MODEL ?: "Android设备"}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "IP地址: ${getLocalIpAddress()}",
                                fontSize = 14.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Text(
                                text = "其他设备可以扫描此二维码连接到你的设备",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        } ?: run {
                            Text(
                                text = "二维码生成失败",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onClose) {
                    Text("关闭")
                }
            }
        )
    }
    
    @Composable
    fun WebQRCodeDisplayDialog(
        webServerStatus: String,
        onClose: () -> Unit
    ) {
        var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
        var isGenerating by remember { mutableStateOf(true) }
        var webUrl by remember { mutableStateOf("") }
        
        // 生成Web地址二维码
        LaunchedEffect(webServerStatus) {
            try {
                if (webServerStatus.isNotEmpty()) {
                    webUrl = webServerStatus
                    Log.d("MainActivity", "生成Web二维码: $webUrl")
                    
                    val bitmap = QRCodeUtils.generateQRCode(webUrl, 400, 400)
                    qrBitmap = bitmap
                    isGenerating = false
                    
                    if (bitmap == null) {
                        Log.e("MainActivity", "Web二维码生成失败")
                    }
                } else {
                    Log.w("MainActivity", "Web服务器地址为空")
                    isGenerating = false
                }
            } catch (e: Exception) {
                Log.e("MainActivity", "生成Web二维码时出错: ${e.message}", e)
                isGenerating = false
            }
        }
        
        AlertDialog(
            onDismissRequest = onClose,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Web,
                        contentDescription = "Web二维码",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text("Web聊天二维码")
                }
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("正在生成Web二维码...")
                    } else {
                        qrBitmap?.let { bitmap ->
                            Card(
                                modifier = Modifier
                                    .size(300.dp)
                                    .padding(8.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Web聊天二维码",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp)
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Text(
                                text = "Web聊天地址",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            ) {
                                Text(
                                    text = webUrl,
                                    modifier = Modifier.padding(12.dp),
                                    fontSize = 12.sp,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            Text(
                                text = "📱 扫描此二维码，在浏览器中打开Web聊天页面",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            
                            Spacer(modifier = Modifier.height(6.dp))
                            
                            Text(
                                text = "💡 无需安装应用，任何设备都可以通过浏览器与你聊天",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } ?: run {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Web二维码生成失败",
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 16.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "请确保Web聊天服务已启动",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onClose) {
                    Text("关闭")
                }
            }
        )
    }
}
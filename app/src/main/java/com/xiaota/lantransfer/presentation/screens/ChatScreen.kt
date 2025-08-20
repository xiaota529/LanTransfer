package com.xiaota.lantransfer.presentation.screens

import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import java.util.Calendar
import com.xiaota.lantransfer.network.services.NetworkDeviceService
import com.xiaota.lantransfer.presentation.viewmodels.ChatViewModel
import com.xiaota.lantransfer.data.models.*
import com.xiaota.lantransfer.data.models.ChatMessage
import com.xiaota.lantransfer.data.models.MessageType

// 可选择的文本组件
@Composable
fun SelectableText(
    text: String,
    fontSize: androidx.compose.ui.unit.TextUnit,
    color: androidx.compose.ui.graphics.Color,
    fontWeight: androidx.compose.ui.text.font.FontWeight = androidx.compose.ui.text.font.FontWeight.Normal
) {
    SelectionContainer {
        androidx.compose.material3.Text(
            text = text,
            fontSize = fontSize,
            color = color,
            fontWeight = fontWeight
        )
    }
}

// 复制文本到剪贴板
private fun copyTextToClipboard(context: Context, text: String) {
    try {
        val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clipData = ClipData.newPlainText("聊天消息", text)
        clipboardManager.setPrimaryClip(clipData)
        Toast.makeText(context, "已复制到剪贴板", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "复制失败", Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    deviceInfo: NetworkDeviceService.DeviceInfo,
    viewModel: ChatViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val messages by viewModel.messages.collectAsState()
    val isSending by viewModel.isSending.collectAsState()
    val fileProgress by viewModel.fileProgress.collectAsState()
    val selectedFile by viewModel.selectedFile.collectAsState()
    
    var textInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    
    // 添加调试日志
    LaunchedEffect(messages) {
        Log.d("ChatScreen", "Messages updated: count=${messages.size}")
        messages.forEachIndexed { index: Int, message: ChatMessage ->
            Log.d("ChatScreen", "Message[$index]: senderIp='${message.senderIp}', content='${message.content}', isFromMe=${message.isFromMe}")
            Log.d("ChatScreen", "Message[$index] content length: ${message.content.length}")
            Log.d("ChatScreen", "Message[$index] content bytes: ${message.content.toByteArray().contentToString()}")
        }
    }
    
    LaunchedEffect(deviceInfo) {
        Log.d("ChatScreen", "DeviceInfo updated: name='${deviceInfo.deviceName}', ip='${deviceInfo.ipAddress}'")
    }
    
    // 文件选择器
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.selectFile(it) }
    }
    
    // 启动聊天
    LaunchedEffect(deviceInfo) {
        viewModel.startChat(deviceInfo.ipAddress)
    }
    
    // 自动滚动到底部
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            coroutineScope.launch {
                try {
                    // 延迟一点时间确保列表已经更新
                    kotlinx.coroutines.delay(200)
                    val lastIndex = messages.size - 1
                    if (lastIndex >= 0 && lastIndex < messages.size) {
                        listState.scrollToItem(lastIndex)
                    }
                } catch (e: Exception) {
                    // 忽略滚动错误，避免崩溃
                }
            }
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = deviceInfo.deviceName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = deviceInfo.ipAddress,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "返回"
                        )
                    }
                }
            )
        },
        bottomBar = {
            ChatInputBar(
                textInput = textInput,
                onTextChange = { textInput = it },
                onSendClick = {
                    if (textInput.trim().isNotEmpty()) {
                        viewModel.sendTextMessage(textInput.trim())
                        textInput = ""
                    }
                },
                onFileSelect = { filePicker.launch("*/*") },
                selectedFile = selectedFile,
                onFileSend = { viewModel.sendSelectedFile() },
                onFileClear = { viewModel.clearSelectedFile() },
                isSending = isSending,
                fileProgress = fileProgress
            )
        }
    ) { paddingValues ->
        if (messages.isEmpty()) {
            // 空状态显示
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Chat,
                        contentDescription = "开始聊天",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "开始聊天吧！",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                    Text(
                        text = "发送消息或文件开始对话",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 8.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(
                    items = messages,
                    key = { message -> "${message.senderIp}_${message.timestamp}" }
                ) { message ->
                    ChatMessageItem(message = message)
                }
            }
        }
    }
}

@Composable
fun ChatMessageItem(message: ChatMessage) {
    val isFromMe = message.isFromMe
    val alignment = if (isFromMe) Alignment.End else Alignment.Start
    val context = LocalContext.current
    
    // 添加调试日志
    LaunchedEffect(message) {
        Log.d("ChatMessageItem", "Rendering message: senderIp='${message.senderIp}', content='${message.content}', isFromMe=${message.isFromMe}")
    }
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        // 发送者标识（仅对接收的消息显示）
        if (!isFromMe) {
            val senderDisplayName = when (message.senderIp) {
                "web" -> "Web浏览器"
                else -> "来自 ${message.senderIp}"
            }
            Text(
                text = senderDisplayName,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.padding(start = 8.dp, bottom = 2.dp)
            )
        }
        
        // 消息气泡
        Card(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .pointerInput(message.id) {
                    detectTapGestures(
                        onLongPress = {
                            // 长按复制功能
                            when (message.messageType) {
                                MessageType.TEXT -> {
                                    copyTextToClipboard(context, message.content)
                                }
                                MessageType.FILE -> {
                                    val fileInfo = "文件名: ${message.fileName ?: "未知文件"}\n" +
                                            "大小: ${message.fileSize?.let { formatFileSize(it) } ?: "未知"}\n" +
                                            "路径: ${message.content}"
                                    copyTextToClipboard(context, fileInfo)
                                }
                            }
                        }
                    )
                },
            colors = CardDefaults.cardColors(
                containerColor = if (isFromMe) 
                    MaterialTheme.colorScheme.primary 
                else 
                    MaterialTheme.colorScheme.surfaceVariant
            ),
            shape = RoundedCornerShape(
                topStart = if (isFromMe) 16.dp else 4.dp,
                topEnd = if (isFromMe) 4.dp else 16.dp,
                bottomStart = if (isFromMe) 16.dp else 4.dp,
                bottomEnd = if (isFromMe) 4.dp else 16.dp
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = if (isFromMe) 2.dp else 1.dp
            )
        ) {
            Column(
                modifier = Modifier.padding(12.dp)
            ) {
                when (message.messageType) {
                    MessageType.TEXT -> {
                        SelectableText(
                            text = message.content,
                            fontSize = 14.sp,
                            color = if (isFromMe) 
                                MaterialTheme.colorScheme.onPrimary 
                            else 
                                MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    MessageType.FILE -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.InsertDriveFile,
                                contentDescription = "文件",
                                modifier = Modifier.size(20.dp),
                                tint = if (isFromMe) 
                                    MaterialTheme.colorScheme.onPrimary 
                                else 
                                    MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                SelectableText(
                                    text = message.fileName ?: "未知文件",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isFromMe) 
                                        MaterialTheme.colorScheme.onPrimary 
                                    else 
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                message.fileSize?.let { size ->
                                    SelectableText(
                                        text = formatFileSize(size),
                                        fontSize = 12.sp,
                                        color = if (isFromMe) 
                                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                        else 
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(6.dp))
                
                // 时间显示
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isFromMe) Arrangement.End else Arrangement.Start
                ) {
                    Text(
                        text = formatTime(message.timestamp),
                        fontSize = 10.sp,
                        color = if (isFromMe) 
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        else 
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        textAlign = if (isFromMe) TextAlign.End else TextAlign.Start
                    )
                }
            }
        }
        
        // 底部间距
        Spacer(modifier = Modifier.height(if (isFromMe) 4.dp else 8.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInputBar(
    textInput: String,
    onTextChange: (String) -> Unit,
    onSendClick: () -> Unit,
    onFileSelect: () -> Unit,
    selectedFile: java.io.File?,
    onFileSend: () -> Unit,
    onFileClear: () -> Unit,
    isSending: Boolean,
    fileProgress: Float
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        // 选中的文件显示
        selectedFile?.let { file ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.InsertDriveFile,
                        contentDescription = "文件",
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                                         Column(modifier = Modifier.weight(1f)) {
                         SelectableText(
                             text = file.name,
                             fontSize = 14.sp,
                             fontWeight = FontWeight.Medium,
                             color = MaterialTheme.colorScheme.onSurface
                         )
                         SelectableText(
                             text = formatFileSize(file.length()),
                             fontSize = 12.sp,
                             color = MaterialTheme.colorScheme.onSurfaceVariant
                         )
                     }
                    IconButton(onClick = onFileClear) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "清除"
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
        
        // 文件传输进度
        if (isSending && fileProgress > 0f) {
            LinearProgressIndicator(
                progress = fileProgress,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        
        // 输入栏
        Row(
            verticalAlignment = Alignment.Bottom
        ) {
             // 文件选择按钮
             IconButton(
                 onClick = onFileSelect,
                 enabled = !isSending
             ) {
                 Icon(
                     imageVector = Icons.Default.InsertDriveFile,
                     contentDescription = "选择文件",
                     tint = if (!isSending) 
                         MaterialTheme.colorScheme.primary 
                     else 
                         MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                 )
             }
            
                                                   // 文本输入框
              val context = LocalContext.current
              OutlinedTextField(
                  value = textInput,
                  onValueChange = onTextChange,
                  modifier = Modifier
                      .weight(1f)
                      .pointerInput(textInput) {
                          detectTapGestures(
                              onLongPress = {
                                  if (textInput.isNotEmpty()) {
                                      copyTextToClipboard(context, textInput)
                                  }
                              }
                          )
                      },
                  placeholder = {
                      Text("输入消息...")
                  },
                  maxLines = 4,
                  keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                  keyboardActions = KeyboardActions(
                      onSend = { onSendClick() }
                  ),
                  enabled = !isSending
              )
            
            Spacer(modifier = Modifier.width(8.dp))
            
             // 发送按钮
             IconButton(
                 onClick = {
                     if (selectedFile != null) {
                         onFileSend()
                     } else if (textInput.trim().isNotEmpty()) {
                         onSendClick()
                     }
                 },
                 enabled = !isSending && (textInput.trim().isNotEmpty() || selectedFile != null)
             ) {
                 if (isSending) {
                     CircularProgressIndicator(
                         modifier = Modifier.size(24.dp),
                         strokeWidth = 2.dp,
                         color = MaterialTheme.colorScheme.primary
                     )
                 } else {
                     Icon(
                         imageVector = Icons.Default.Send,
                         contentDescription = "发送",
                         tint = if (!isSending && (textInput.trim().isNotEmpty() || selectedFile != null)) 
                             MaterialTheme.colorScheme.primary 
                         else 
                             MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                     )
                 }
             }
        }
    }
}

private fun formatTime(timestamp: Long): String {
    val date = Date(timestamp)
    val now = Date()
    val calendar = Calendar.getInstance()
    calendar.time = date
    
    val nowCalendar = Calendar.getInstance()
    nowCalendar.time = now
    
    return when {
        // 如果是今天，只显示时间
        calendar.get(Calendar.YEAR) == nowCalendar.get(Calendar.YEAR) &&
        calendar.get(Calendar.DAY_OF_YEAR) == nowCalendar.get(Calendar.DAY_OF_YEAR) -> {
            val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())
            timeFormatter.format(date)
        }
        // 如果是昨天，显示"昨天 HH:mm"
        calendar.get(Calendar.YEAR) == nowCalendar.get(Calendar.YEAR) &&
        calendar.get(Calendar.DAY_OF_YEAR) == nowCalendar.get(Calendar.DAY_OF_YEAR) - 1 -> {
            val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())
            "昨天 ${timeFormatter.format(date)}"
        }
        // 其他情况显示完整日期和时间
        else -> {
            val dateFormatter = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
            dateFormatter.format(date)
        }
    }
}

private fun formatFileSize(size: Long): String {
    return when {
        size < 1024 -> "$size B"
        size < 1024 * 1024 -> "${size / 1024} KB"
        size < 1024 * 1024 * 1024 -> "${size / (1024 * 1024)} MB"
        else -> "${size / (1024 * 1024 * 1024)} GB"
    }
}

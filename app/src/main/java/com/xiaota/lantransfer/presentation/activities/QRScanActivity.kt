package com.xiaota.lantransfer.presentation.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xiaota.lantransfer.presentation.ui.theme.MyApplicationTheme
import com.xiaota.lantransfer.utils.qr.QRCodeUtils
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

/**
 * 二维码扫描Activity
 */
class QRScanActivity : ComponentActivity() {
    
    companion object {
        const val TAG = "QRScanActivity"
        const val EXTRA_CONNECTION_INFO = "connection_info"
    }
    
    private var isScanning by mutableStateOf(false)
    private var scanResult by mutableStateOf<String?>(null)
    private var connectionInfo by mutableStateOf<QRCodeUtils.ConnectionInfo?>(null)
    
    // 二维码扫描启动器
    private val scanLauncher = registerForActivityResult(ScanContract()) { result ->
        Log.d(TAG, "扫描结果: ${result.contents}")
        
        if (result.contents != null) {
            scanResult = result.contents
            handleScanResult(result.contents)
        } else {
            Log.d(TAG, "扫描被取消")
            isScanning = false
            Toast.makeText(this, "扫描被取消", Toast.LENGTH_SHORT).show()
        }
    }
    
    // 相机权限请求启动器
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Log.d(TAG, "相机权限已授予，开始扫描")
            startQRScan()
        } else {
            Log.w(TAG, "相机权限被拒绝")
            Toast.makeText(this, "需要相机权限才能扫描二维码", Toast.LENGTH_LONG).show()
            finish()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        Log.d(TAG, "QRScanActivity启动")
        
        setContent {
            MyApplicationTheme {
                QRScanScreen()
            }
        }
        
        // 检查权限并开始扫描
        checkPermissionAndScan()
    }
    
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun QRScanScreen() {
        val context = LocalContext.current
        
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { 
                        Text(
                            text = "扫描二维码",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { finish() }) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "返回"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                when {
                    isScanning -> {
                        // 扫描进行中
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Text(
                            text = "正在扫描二维码...",
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        
                        Spacer(modifier = Modifier.height(32.dp))
                        
                        Button(
                            onClick = { 
                                isScanning = false
                                finish()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        ) {
                            Text("取消扫描")
                        }
                    }
                    
                    connectionInfo != null -> {
                        // 显示扫描结果
                        ScanResultCard(connectionInfo!!)
                    }
                    
                    else -> {
                        // 准备扫描状态
                        Text(
                            text = "📷",
                            fontSize = 72.sp
                        )
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        Text(
                            text = "扫描设备二维码",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Text(
                            text = "对准设备显示的二维码进行扫描",
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        
                        Spacer(modifier = Modifier.height(32.dp))
                        
                        Button(
                            onClick = { checkPermissionAndScan() },
                            modifier = Modifier.fillMaxWidth(0.8f)
                        ) {
                            Text(
                                text = "开始扫描",
                                fontSize = 18.sp
                            )
                        }
                    }
                }
            }
        }
    }
    
    @Composable
    fun ScanResultCard(info: QRCodeUtils.ConnectionInfo) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "✅",
                    fontSize = 48.sp
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "扫描成功",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // 设备信息
                InfoRow("设备名称", info.deviceName)
                InfoRow("IP地址", info.ipAddress)
                info.port?.let { InfoRow("端口", it.toString()) }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { 
                            // 重新扫描
                            connectionInfo = null
                            scanResult = null
                            checkPermissionAndScan()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("重新扫描")
                    }
                    
                    Button(
                        onClick = { 
                            // 连接设备
                            connectToDevice(info)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("连接设备")
                    }
                }
            }
        }
    }
    
    @Composable
    fun InfoRow(label: String, value: String) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$label:",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
    
    private fun checkPermissionAndScan() {
        Log.d(TAG, "检查相机权限")
        
        if (checkSelfPermission(android.Manifest.permission.CAMERA) == 
            android.content.pm.PackageManager.PERMISSION_GRANTED) {
            Log.d(TAG, "相机权限已授予，开始扫描")
            startQRScan()
        } else {
            Log.d(TAG, "请求相机权限")
            requestPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }
    
    private fun startQRScan() {
        Log.d(TAG, "启动二维码扫描")
        isScanning = true
        
        val options = ScanOptions().apply {
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            setPrompt("扫描设备二维码")
            setCameraId(0) // 使用后置摄像头
            setBeepEnabled(true)
            setBarcodeImageEnabled(true)
            setOrientationLocked(true)
        }
        
        scanLauncher.launch(options)
    }
    
    private fun handleScanResult(content: String) {
        Log.d(TAG, "处理扫描结果: $content")
        isScanning = false
        
        // 解析二维码内容
        val info = QRCodeUtils.parseConnectionQRContent(content)
        
        if (info != null) {
            Log.d(TAG, "解析连接信息成功: $info")
            connectionInfo = info
        } else {
            Log.w(TAG, "无法解析二维码内容")
            Toast.makeText(this, "这不是有效的设备连接二维码", Toast.LENGTH_LONG).show()
            // 显示重新扫描选项
            scanResult = content
        }
    }
    
    private fun connectToDevice(info: QRCodeUtils.ConnectionInfo) {
        Log.d(TAG, "连接到设备: $info")
        
        // 验证IP地址
        if (!QRCodeUtils.isValidIpAddress(info.ipAddress)) {
            Toast.makeText(this, "无效的IP地址", Toast.LENGTH_SHORT).show()
            return
        }
        
        // 返回连接信息给MainActivity
        val intent = Intent().apply {
            putExtra("deviceName", info.deviceName)
            putExtra("ipAddress", info.ipAddress)
            info.port?.let { putExtra("port", it) }
            putExtra("timestamp", info.timestamp)
        }
        
        setResult(RESULT_OK, intent)
        finish()
    }
}

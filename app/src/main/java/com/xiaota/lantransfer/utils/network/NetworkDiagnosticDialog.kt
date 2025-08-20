package com.xiaota.lantransfer.utils.network

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import com.xiaota.lantransfer.test.helpers.PortTestHelper
import com.xiaota.lantransfer.test.helpers.SimpleConnectionTest
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun NetworkDiagnosticDialog(
    onClose: () -> Unit,
    onTestConnection: (String, (NetworkDiagnostic.NetworkTestResult) -> Unit) -> Unit,
    onTestLocalServer: ((Boolean) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var ipInput by remember { mutableStateOf("") }
    var ipInputError by remember { mutableStateOf("") }
    var isTesting by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<NetworkDiagnostic.NetworkTestResult?>(null) }
    var portTestResult by remember { mutableStateOf<PortTestHelper.PortTestResult?>(null) }
    var isPortTesting by remember { mutableStateOf(false) }
    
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
                    text = "网络诊断",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "输入目标IP地址进行网络连接测试",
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
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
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
                
                // 测试结果显示
                testResult?.let { result ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "测试结果",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                                                         Text("基本连通性: ${if (result.isReachable) "✅ 成功" else "❌ 失败"}")
                             Text("聊天端口(${result.localChatPort}): ${if (result.isChatPortOpen) "✅ 开放" else "❌ 关闭"}")
                             Text("文件端口(${result.localFilePort}): ${if (result.isFilePortOpen) "✅ 开放" else "❌ 关闭"}")
                             Text("本地IP: ${result.localIpAddress}")
                             
                             // 显示网络权限状态
                             val permissionHelper = NetworkPermissionHelper(androidx.compose.ui.platform.LocalContext.current)
                             val hasPermissions = permissionHelper.checkNetworkPermissions()
                             val isNetworkAvailable = permissionHelper.isNetworkAvailable()
                             val networkType = permissionHelper.getNetworkType()
                             
                             Spacer(modifier = Modifier.height(8.dp))
                             Text("网络权限: ${if (hasPermissions) "✅ 已授权" else "❌ 未授权"}")
                             Text("网络连接: ${if (isNetworkAvailable) "✅ 可用" else "❌ 不可用"}")
                             Text("网络类型: $networkType")
                            
                            result.error?.let { error ->
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "错误: $error",
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                }
                
                                 // 本地服务器测试按钮
                 Button(
                     onClick = {
                         isPortTesting = true
                         onTestLocalServer { success ->
                             Log.d("NetworkDiagnostic", "Local server test: $success")
                             isPortTesting = false
                         }
                     },
                     modifier = Modifier.fillMaxWidth(),
                     enabled = !isPortTesting
                 ) {
                     if (isPortTesting) {
                         CircularProgressIndicator(
                             modifier = Modifier.size(16.dp),
                             strokeWidth = 2.dp,
                             color = MaterialTheme.colorScheme.onPrimary
                         )
                     } else {
                         Text("测试本地服务器")
                     }
                 }
                 
                 Spacer(modifier = Modifier.height(8.dp))
                 
                 // 简单连接测试按钮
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
                         
                         isPortTesting = true
                         val simpleTest = SimpleConnectionTest()
                         simpleTest.testBasicConnectivity(ipInput.trim()) { success, message ->
                             Log.d("NetworkDiagnostic", "Basic connectivity test: $success - $message")
                             // 这里可以显示结果
                             isPortTesting = false
                         }
                     },
                     modifier = Modifier.fillMaxWidth(),
                     enabled = !isPortTesting
                 ) {
                     if (isPortTesting) {
                         CircularProgressIndicator(
                             modifier = Modifier.size(16.dp),
                             strokeWidth = 2.dp,
                             color = MaterialTheme.colorScheme.onPrimary
                         )
                     } else {
                         Text("简单连接测试")
                     }
                 }
                 
                 Spacer(modifier = Modifier.height(8.dp))
                 
                                 // 端口测试按钮
                Button(
                    onClick = {
                        isPortTesting = true
                        val portHelper = PortTestHelper(context)
                        portHelper.testAllPorts { result ->
                            portTestResult = result
                            isPortTesting = false
                        }
                    },
                     modifier = Modifier.fillMaxWidth(),
                     enabled = !isPortTesting
                 ) {
                     if (isPortTesting) {
                         CircularProgressIndicator(
                             modifier = Modifier.size(16.dp),
                             strokeWidth = 2.dp,
                             color = MaterialTheme.colorScheme.onPrimary
                         )
                     } else {
                         Text("测试本地端口")
                     }
                 }
                
                // 端口测试结果显示
                portTestResult?.let { result ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "端口测试结果",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Text("聊天端口 (8080): ${if (result.chatPortAvailable) "可用" else "不可用"}")
                            Text("文件端口 (8081): ${if (result.filePortAvailable) "可用" else "不可用"}")
                            Text("Web端口 (8083): ${if (result.webPortAvailable) "可用" else "不可用"}")
                            Text("Web备用端口 (8084): ${if (result.webBackupPortAvailable) "可用" else "不可用"}")
                            
                            if (result.hasConflicts) {
                                Text(
                                    text = "⚠️ 检测到端口冲突",
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            
                            result.error?.let { error ->
                                Text(
                                    text = "错误: $error",
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onClose,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text("关闭")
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
                            
                                                         isTesting = true
                             testResult = null
                             
                             onTestConnection(ipInput.trim()) { result ->
                                 testResult = result
                                 isTesting = false
                             }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = !isTesting
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("测试")
                        }
                    }
                }
            }
        }
    }
}

private fun isValidIpAddress(ip: String): Boolean {
    val ipPattern = Regex("^((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$")
    return ipPattern.matches(ip)
}

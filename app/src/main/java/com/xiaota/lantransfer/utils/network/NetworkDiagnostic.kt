package com.xiaota.lantransfer.utils.network

import android.content.Context
import android.util.Log
import kotlinx.coroutines.*
import java.io.IOException
import java.net.*
import com.xiaota.lantransfer.test.helpers.PortTestHelper
import com.xiaota.lantransfer.test.helpers.SimpleConnectionTest

class NetworkDiagnostic(private val context: Context) {
    
    companion object {
        private const val TAG = "NetworkDiagnostic"
        private const val CHAT_PORT = 8080  // 使用更常用的端口
        private const val FILE_PORT = 8081  // 使用更常用的端口
    }
    
    fun testNetworkConnectivity(targetIp: String, onResult: (NetworkTestResult) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            val result = NetworkTestResult()
            
            try {
                // 测试基本网络连通性
                Log.d(TAG, "Testing basic connectivity to $targetIp")
                val inetAddress = InetAddress.getByName(targetIp)
                result.isReachable = inetAddress.isReachable(5000)
                Log.d(TAG, "Basic connectivity test result: ${result.isReachable}")
                
                if (result.isReachable) {
                    // 测试聊天端口
                    Log.d(TAG, "Testing chat port $CHAT_PORT on $targetIp")
                    result.isChatPortOpen = testPort(targetIp, CHAT_PORT)
                    Log.d(TAG, "Chat port test result: ${result.isChatPortOpen}")
                    
                    // 测试文件传输端口
                    Log.d(TAG, "Testing file port $FILE_PORT on $targetIp")
                    result.isFilePortOpen = testPort(targetIp, FILE_PORT)
                    Log.d(TAG, "File port test result: ${result.isFilePortOpen}")
                }
                
                // 获取本地IP信息
                result.localIpAddress = getLocalIpAddress()
                result.localChatPort = CHAT_PORT
                result.localFilePort = FILE_PORT
                
            } catch (e: Exception) {
                Log.e(TAG, "Network diagnostic error: ${e.message}", e)
                result.error = e.message ?: "Unknown error"
            }
            
            onResult(result)
        }
    }
    
    private fun testPort(ip: String, port: Int): Boolean {
        return try {
            val socket = Socket()
            socket.connect(InetSocketAddress(ip, port), 5000)
            socket.close()
            true
        } catch (e: Exception) {
            Log.d(TAG, "Port $port test failed for $ip: ${e.message}")
            false
        }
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
    
    data class NetworkTestResult(
        var isReachable: Boolean = false,
        var isChatPortOpen: Boolean = false,
        var isFilePortOpen: Boolean = false,
        var localIpAddress: String = "",
        var localChatPort: Int = 0,
        var localFilePort: Int = 0,
        var error: String? = null
    ) {
        fun isFullyConnected(): Boolean = isReachable && isChatPortOpen && isFilePortOpen
        
        override fun toString(): String {
            return "NetworkTestResult(" +
                    "reachable=$isReachable, " +
                    "chatPort=$isChatPortOpen, " +
                    "filePort=$isFilePortOpen, " +
                    "localIP=$localIpAddress, " +
                    "error=$error)"
        }
    }
}

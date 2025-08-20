package com.xiaota.lantransfer.test.helpers

import android.util.Log
import kotlinx.coroutines.*
import java.net.*
import com.xiaota.lantransfer.network.services.NetworkDeviceService

class SimpleConnectionTest {
    
    companion object {
        private const val TAG = "SimpleConnectionTest"
    }
    
    fun testBasicConnectivity(targetIp: String, onResult: (Boolean, String) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d(TAG, "Testing basic connectivity to $targetIp")
                
                // ���Ի���������ͨ��
                val inetAddress = InetAddress.getByName(targetIp)
                val isReachable = inetAddress.isReachable(3000) // 3�볬ʱ
                
                if (isReachable) {
                    Log.d(TAG, "Basic connectivity test successful for $targetIp")
                    onResult(true, "������ͨ������")
                } else {
                    Log.d(TAG, "Basic connectivity test failed for $targetIp")
                    onResult(false, "�޷�����Ŀ��IP��ַ")
                }
                
            } catch (e: Exception) {
                Log.e(TAG, "Basic connectivity test error for $targetIp: ${e.message}")
                onResult(false, "�������ʧ��: ${e.message}")
            }
        }
    }
    
    fun testPortConnectivity(targetIp: String, port: Int, onResult: (Boolean, String) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d(TAG, "Testing port $port connectivity to $targetIp")
                
                val socket = Socket()
                socket.connect(InetSocketAddress(targetIp, port), 3000) // 3�볬ʱ
                socket.close()
                
                Log.d(TAG, "Port $port connectivity test successful for $targetIp")
                onResult(true, "�˿� $port ��������")
                
            } catch (e: Exception) {
                Log.d(TAG, "Port $port connectivity test failed for $targetIp: ${e.message}")
                onResult(false, "�˿� $port ����ʧ��: ${e.message}")
            }
        }
    }
    
    fun testAllPorts(targetIp: String, onResult: (Map<Int, Boolean>, String) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d(TAG, "Testing all ports for $targetIp")
                
                val portsToTest = listOf(8080, 8081, 8082, 8083, 8084, 8085)
                val results = mutableMapOf<Int, Boolean>()
                
                for (port in portsToTest) {
                    try {
                        val socket = Socket()
                        socket.connect(InetSocketAddress(targetIp, port), 2000) // 2�볬ʱ
                        socket.close()
                        results[port] = true
                        Log.d(TAG, "Port $port is open on $targetIp")
                    } catch (e: Exception) {
                        results[port] = false
                        Log.d(TAG, "Port $port is closed on $targetIp: ${e.message}")
                    }
                }
                
                val openPorts = results.filter { it.value }.keys
                val message = if (openPorts.isNotEmpty()) {
                    "���ֿ��Ŷ˿�: ${openPorts.joinToString(", ")}"
                } else {
                    "δ���ֿ��Ŷ˿�"
                }
                
                Log.d(TAG, "Port test completed for $targetIp: $message")
                onResult(results, message)
                
            } catch (e: Exception) {
                Log.e(TAG, "Port test error for $targetIp: ${e.message}")
                onResult(emptyMap(), "�˿ڲ���ʧ��: ${e.message}")
            }
        }
    }
}

package com.xiaota.lantransfer.test.helpers

import android.content.Context
import android.util.Log
import kotlinx.coroutines.*
import java.net.*
import com.xiaota.lantransfer.network.services.NetworkDeviceService

class PortTestHelper(private val context: Context) {
    
    companion object {
        private const val TAG = "PortTestHelper"
        
        // ��������ʹ�õĶ˿�
        const val CHAT_PORT = 8080
        const val FILE_PORT = 8081
        const val WEB_PORT = 8083
        const val WEB_BACKUP_PORT = 8084
        val CHAT_BACKUP_PORTS = listOf(8082, 8085, 8086, 8087)
        val FILE_BACKUP_PORTS = listOf(8088, 8089, 8090, 8091)
    }
    
    fun testAllPorts(onResult: (PortTestResult) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            val result = PortTestResult()
            
            try {
                Log.d(TAG, "Testing all ports for conflicts...")
                
                // �������˿�
                result.chatPortAvailable = testPort(CHAT_PORT)
                result.filePortAvailable = testPort(FILE_PORT)
                result.webPortAvailable = testPort(WEB_PORT)
                result.webBackupPortAvailable = testPort(WEB_BACKUP_PORT)
                
                // ���Ա��ö˿�
                result.chatBackupPortsAvailable = CHAT_BACKUP_PORTS.map { port ->
                    port to testPort(port)
                }.toMap()
                
                result.fileBackupPortsAvailable = FILE_BACKUP_PORTS.map { port ->
                    port to testPort(port)
                }.toMap()
                
                // ����ͻ
                result.hasConflicts = checkForConflicts(result)
                
                Log.d(TAG, "Port test completed: $result")
                
            } catch (e: Exception) {
                Log.e(TAG, "Port test error: ${e.message}", e)
                result.error = e.message ?: "Unknown error"
            }
            
            onResult(result)
        }
    }
    
    private fun testPort(port: Int): Boolean {
        return try {
            val serverSocket = ServerSocket()
            serverSocket.reuseAddress = true
            serverSocket.bind(InetSocketAddress("127.0.0.1", port))
            serverSocket.close()
            Log.d(TAG, "Port $port is available")
            true
        } catch (e: Exception) {
            Log.d(TAG, "Port $port is not available: ${e.message}")
            false
        }
    }
    
    private fun checkForConflicts(result: PortTestResult): Boolean {
        // ������˿�֮���Ƿ��г�ͻ
        val mainPorts = listOf(CHAT_PORT, FILE_PORT, WEB_PORT, WEB_BACKUP_PORT)
        val usedPorts = mutableSetOf<Int>()
        
        // ������˿�
        if (result.chatPortAvailable) usedPorts.add(CHAT_PORT)
        if (result.filePortAvailable) usedPorts.add(FILE_PORT)
        if (result.webPortAvailable) usedPorts.add(WEB_PORT)
        if (result.webBackupPortAvailable) usedPorts.add(WEB_BACKUP_PORT)
        
        // ��鱸�ö˿�
        result.chatBackupPortsAvailable.forEach { (port, available) ->
            if (available) usedPorts.add(port)
        }
        
        result.fileBackupPortsAvailable.forEach { (port, available) ->
            if (available) usedPorts.add(port)
        }
        
        // ����Ƿ����ظ��Ķ˿�
        val allPorts = mainPorts + CHAT_BACKUP_PORTS + FILE_BACKUP_PORTS
        val duplicates = allPorts.groupingBy { it }.eachCount().filter { it.value > 1 }
        
        if (duplicates.isNotEmpty()) {
            Log.e(TAG, "Port conflicts detected: $duplicates")
            return true
        }
        
        return false
    }
    
    data class PortTestResult(
        var chatPortAvailable: Boolean = false,
        var filePortAvailable: Boolean = false,
        var webPortAvailable: Boolean = false,
        var webBackupPortAvailable: Boolean = false,
        var chatBackupPortsAvailable: Map<Int, Boolean> = emptyMap(),
        var fileBackupPortsAvailable: Map<Int, Boolean> = emptyMap(),
        var hasConflicts: Boolean = false,
        var error: String? = null
    ) {
        override fun toString(): String {
            return "PortTestResult(" +
                    "chatPort=$chatPortAvailable, " +
                    "filePort=$filePortAvailable, " +
                    "webPort=$webPortAvailable, " +
                    "webBackupPort=$webBackupPortAvailable, " +
                    "chatBackups=$chatBackupPortsAvailable, " +
                    "fileBackups=$fileBackupPortsAvailable, " +
                    "conflicts=$hasConflicts, " +
                    "error=$error)"
        }
    }
}

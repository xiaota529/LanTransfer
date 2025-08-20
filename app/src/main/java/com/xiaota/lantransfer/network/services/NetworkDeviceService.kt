package com.xiaota.lantransfer.network.services

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Log
import kotlinx.coroutines.*
import java.io.IOException
import java.net.*
import java.util.concurrent.ConcurrentHashMap

class NetworkDeviceService(private val context: Context) {
    
    companion object {
        private const val TAG = "NetworkDeviceService"
        private const val DISCOVERY_PORT = 8888
        private const val APP_IDENTIFIER = "MyApplication"
        private const val BROADCAST_TIMEOUT = 5000L
    }
    
    private val discoveredDevices = ConcurrentHashMap<String, DeviceInfo>()
    private var discoveryJob: Job? = null
    private var serverJob: Job? = null
    
    data class DeviceInfo(
        val ipAddress: String,
        val deviceName: String,
        val timestamp: Long = System.currentTimeMillis()
    )
    
    fun startDiscovery(onDeviceFound: (DeviceInfo) -> Unit) {
        stopDiscovery()
        
        discoveryJob = CoroutineScope(Dispatchers.IO).launch {
            try {
                // 启动UDP服务器监听其他设备的广播
                startUdpServer(onDeviceFound)
                
                // 发送广播寻找其他设备
                sendBroadcast()
                
                // 定期清理过期设备
                while (isActive) {
                    delay(10000) // 每10秒清理一次
                    cleanupExpiredDevices()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Discovery error: ${e.message}")
            }
        }
    }
    
    fun stopDiscovery() {
        discoveryJob?.cancel()
        serverJob?.cancel()
        discoveredDevices.clear()
    }
    
    private fun startUdpServer(onDeviceFound: (DeviceInfo) -> Unit) {
        serverJob = CoroutineScope(Dispatchers.IO).launch {
            val socket = DatagramSocket(DISCOVERY_PORT)
            socket.broadcast = true
            socket.soTimeout = 1000
            
            val buffer = ByteArray(1024)
            
            while (isActive) {
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    
                    val message = String(packet.data, 0, packet.length)
                    if (message.startsWith("DISCOVER:$APP_IDENTIFIER")) {
                        val deviceInfo = DeviceInfo(
                            ipAddress = packet.address.hostAddress ?: "",
                            deviceName = android.os.Build.MODEL
                        )
                        
                        discoveredDevices[deviceInfo.ipAddress] = deviceInfo
                        onDeviceFound(deviceInfo)
                        
                        // 发送响应
                        val response = "RESPONSE:$APP_IDENTIFIER:${android.os.Build.MODEL}"
                        val responseData = response.toByteArray()
                        val responsePacket = DatagramPacket(
                            responseData,
                            responseData.size,
                            packet.address,
                            DISCOVERY_PORT
                        )
                        socket.send(responsePacket)
                    } else if (message.startsWith("RESPONSE:$APP_IDENTIFIER")) {
                        val parts = message.split(":")
                        if (parts.size >= 3) {
                            val deviceInfo = DeviceInfo(
                                ipAddress = packet.address.hostAddress ?: "",
                                deviceName = parts[2]
                            )
                            
                            discoveredDevices[deviceInfo.ipAddress] = deviceInfo
                            onDeviceFound(deviceInfo)
                        }
                    }
                } catch (e: SocketTimeoutException) {
                    // 超时继续循环
                } catch (e: Exception) {
                    Log.e(TAG, "UDP server error: ${e.message}")
                }
            }
            socket.close()
        }
    }
    
    private fun sendBroadcast() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val socket = DatagramSocket()
                socket.broadcast = true
                
                val message = "DISCOVER:$APP_IDENTIFIER"
                val data = message.toByteArray()
                
                // 获取广播地址
                val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as WifiManager
                val dhcpInfo = wifiManager.dhcpInfo
                val broadcastAddress = getBroadcastAddress(dhcpInfo.gateway, dhcpInfo.netmask)
                
                val packet = DatagramPacket(
                    data,
                    data.size,
                    InetAddress.getByName(broadcastAddress),
                    DISCOVERY_PORT
                )
                
                socket.send(packet)
                socket.close()
                
                Log.d(TAG, "Broadcast sent to $broadcastAddress")
            } catch (e: Exception) {
                Log.e(TAG, "Broadcast error: ${e.message}")
            }
        }
    }
    
    private fun getBroadcastAddress(gateway: Int, netmask: Int): String {
        val broadcast = gateway and netmask or (netmask.inv())
        return String.format(
            "%d.%d.%d.%d",
            broadcast and 0xff,
            broadcast shr 8 and 0xff,
            broadcast shr 16 and 0xff,
            broadcast shr 24 and 0xff
        )
    }
    
    private fun cleanupExpiredDevices() {
        val currentTime = System.currentTimeMillis()
        val expiredDevices = discoveredDevices.filter { 
            currentTime - it.value.timestamp > 30000 // 30秒过期
        }
        
        expiredDevices.forEach { (ip, _) ->
            discoveredDevices.remove(ip)
        }
    }
    
    fun getDiscoveredDevices(): List<DeviceInfo> {
        return discoveredDevices.values.toList()
    }
}

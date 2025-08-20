package com.xiaota.lantransfer.utils.qr

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.WriterException
import com.google.zxing.common.BitMatrix
import java.util.Hashtable

/**
 * 二维码生成和处理工具类
 */
object QRCodeUtils {
    
    private const val TAG = "QRCodeUtils"
    
    /**
     * 生成二维码Bitmap
     * @param content 二维码内容
     * @param width 宽度
     * @param height 高度
     * @return 二维码Bitmap，失败返回null
     */
    fun generateQRCode(content: String, width: Int = 512, height: Int = 512): Bitmap? {
        try {
            Log.d(TAG, "生成二维码: $content, 尺寸: ${width}x${height}")
            
            // 设置二维码参数
            val hints = Hashtable<EncodeHintType, Any>()
            hints[EncodeHintType.CHARACTER_SET] = "UTF-8" // 字符编码
            hints[EncodeHintType.ERROR_CORRECTION] = com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.H // 容错级别
            hints[EncodeHintType.MARGIN] = 1 // 边距
            
            // 生成二维码矩阵
            val writer = MultiFormatWriter()
            val bitMatrix: BitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, width, height, hints)
            
            // 创建位图
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
            
            // 填充位图数据
            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
            
            Log.d(TAG, "二维码生成成功")
            return bitmap
            
        } catch (e: WriterException) {
            Log.e(TAG, "生成二维码失败: ${e.message}", e)
            return null
        } catch (e: Exception) {
            Log.e(TAG, "生成二维码时发生错误: ${e.message}", e)
            return null
        }
    }
    
    /**
     * 生成连接信息的二维码内容
     * @param deviceName 设备名称
     * @param ipAddress IP地址
     * @param port 端口号（可选）
     * @return JSON格式的连接信息字符串
     */
    fun generateConnectionQRContent(deviceName: String, ipAddress: String, port: Int? = null): String {
        val connectionInfo = mutableMapOf<String, Any>()
        connectionInfo["type"] = "lan_transfer_connection"
        connectionInfo["deviceName"] = deviceName
        connectionInfo["ipAddress"] = ipAddress
        connectionInfo["timestamp"] = System.currentTimeMillis()
        
        if (port != null) {
            connectionInfo["port"] = port
        }
        
        val content = com.google.gson.Gson().toJson(connectionInfo)
        Log.d(TAG, "生成连接二维码内容: $content")
        return content
    }
    
    /**
     * 解析连接信息二维码内容
     * @param content 二维码内容
     * @return 解析出的连接信息，失败返回null
     */
    fun parseConnectionQRContent(content: String): ConnectionInfo? {
        try {
            Log.d(TAG, "解析二维码内容: $content")
            
            val gson = com.google.gson.Gson()
            val jsonObject = gson.fromJson(content, Map::class.java) as Map<String, Any>
            
            // 验证是否是有效的连接信息
            if (jsonObject["type"] != "lan_transfer_connection") {
                Log.w(TAG, "不是有效的连接信息二维码")
                return null
            }
            
            val deviceName = jsonObject["deviceName"] as? String ?: "未知设备"
            val ipAddress = jsonObject["ipAddress"] as? String
            val port = (jsonObject["port"] as? Double)?.toInt()
            val timestamp = (jsonObject["timestamp"] as? Double)?.toLong() ?: System.currentTimeMillis()
            
            if (ipAddress == null) {
                Log.e(TAG, "二维码中缺少IP地址信息")
                return null
            }
            
            val connectionInfo = ConnectionInfo(
                deviceName = deviceName,
                ipAddress = ipAddress,
                port = port,
                timestamp = timestamp
            )
            
            Log.d(TAG, "解析连接信息成功: $connectionInfo")
            return connectionInfo
            
        } catch (e: Exception) {
            Log.e(TAG, "解析二维码内容失败: ${e.message}", e)
            return null
        }
    }
    
    /**
     * 连接信息数据类
     */
    data class ConnectionInfo(
        val deviceName: String,
        val ipAddress: String,
        val port: Int? = null,
        val timestamp: Long
    )
    
    /**
     * 验证IP地址格式
     */
    fun isValidIpAddress(ip: String): Boolean {
        val parts = ip.split(".")
        if (parts.size != 4) return false
        
        return parts.all { part ->
            try {
                val num = part.toInt()
                num in 0..255
            } catch (e: NumberFormatException) {
                false
            }
        }
    }
}

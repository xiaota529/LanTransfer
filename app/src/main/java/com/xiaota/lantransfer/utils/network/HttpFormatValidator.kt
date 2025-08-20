package com.xiaota.lantransfer.utils.network

import android.util.Log
import java.nio.charset.StandardCharsets

/**
 * HTTP格式验证工具，用于验证HTTP响应格式是否正确
 */
object HttpFormatValidator {
    private const val TAG = "HttpFormatValidator"
    
    /**
     * 验证HTTP响应格式
     */
    fun validateHttpResponse(response: String, expectedContentType: String): Boolean {
        Log.d(TAG, "=== 开始验证HTTP响应格式 ===")
        
        var isValid = true
        
        // 1. 检查是否以HTTP状态行开始
        if (!response.startsWith("HTTP/1.1")) {
            Log.e(TAG, "❌ 响应不以HTTP/1.1开始")
            isValid = false
        } else {
            Log.d(TAG, "✅ HTTP状态行格式正确")
        }
        
        // 2. 检查是否包含正确的换行符
        if (!response.contains("\r\n")) {
            Log.e(TAG, "❌ 响应不包含正确的HTTP换行符(\\r\\n)")
            isValid = false
        } else {
            Log.d(TAG, "✅ HTTP换行符格式正确")
        }
        
        // 3. 检查头部和正文分隔符
        val headerEndIndex = response.indexOf("\r\n\r\n")
        if (headerEndIndex == -1) {
            Log.e(TAG, "❌ 未找到头部和正文分隔符(\\r\\n\\r\\n)")
            isValid = false
            return isValid
        } else {
            Log.d(TAG, "✅ 头部和正文分隔符正确")
        }
        
        // 4. 分离头部和正文
        val headers = response.substring(0, headerEndIndex)
        val body = response.substring(headerEndIndex + 4)
        
        Log.d(TAG, "头部长度: ${headers.length}")
        Log.d(TAG, "正文长度: ${body.length}")
        
        // 5. 检查Content-Type头部
        val contentTypeRegex = Regex("Content-Type: (.+?)\r\n", RegexOption.IGNORE_CASE)
        val contentTypeMatch = contentTypeRegex.find(headers)
        if (contentTypeMatch != null) {
            val contentType = contentTypeMatch.groupValues[1]
            Log.d(TAG, "Content-Type: $contentType")
            if (contentType.contains(expectedContentType)) {
                Log.d(TAG, "✅ Content-Type正确")
            } else {
                Log.e(TAG, "❌ Content-Type错误: 期望包含$expectedContentType, 实际$contentType")
                isValid = false
            }
        } else {
            Log.e(TAG, "❌ 未找到Content-Type头部")
            isValid = false
        }
        
        // 6. 检查Content-Length头部
        val contentLengthRegex = Regex("Content-Length: (\\d+)\r\n", RegexOption.IGNORE_CASE)
        val contentLengthMatch = contentLengthRegex.find(headers)
        if (contentLengthMatch != null) {
            val contentLength = contentLengthMatch.groupValues[1].toInt()
            val actualBodyBytes = body.toByteArray(StandardCharsets.UTF_8).size
            Log.d(TAG, "Content-Length头部值: $contentLength")
            Log.d(TAG, "实际正文字节数: $actualBodyBytes")
            
            if (contentLength == actualBodyBytes) {
                Log.d(TAG, "✅ Content-Length正确")
            } else {
                Log.e(TAG, "❌ Content-Length错误: 期望$contentLength, 实际$actualBodyBytes")
                isValid = false
            }
        } else {
            Log.e(TAG, "❌ 未找到Content-Length头部")
            isValid = false
        }
        
        // 7. 检查Connection头部
        if (headers.contains("Connection:", ignoreCase = true)) {
            Log.d(TAG, "✅ Connection头部存在")
        } else {
            Log.e(TAG, "❌ Connection头部缺失")
            isValid = false
        }
        
        // 8. 检查CORS头部
        if (headers.contains("Access-Control-Allow-Origin:", ignoreCase = true)) {
            Log.d(TAG, "✅ CORS头部存在")
        } else {
            Log.e(TAG, "❌ CORS头部缺失")
            isValid = false
        }
        
        if (isValid) {
            Log.d(TAG, "✅ HTTP响应格式验证通过")
        } else {
            Log.e(TAG, "❌ HTTP响应格式验证失败")
        }
        
        Log.d(TAG, "=== HTTP响应格式验证完成 ===")
        return isValid
    }
    
    /**
     * 测试HTML响应格式
     */
    fun testHtmlResponseFormat() {
        Log.d(TAG, "--- 测试HTML响应格式 ---")
        
        val htmlContent = "<!DOCTYPE html><html><head><title>Test</title></head><body><h1>Hello</h1></body></html>"
        val htmlBytes = htmlContent.toByteArray(StandardCharsets.UTF_8)
        
        val headers = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: text/html; charset=utf-8\r\n" +
                "Content-Length: ${htmlBytes.size}\r\n" +
                "Connection: close\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n" +
                "Access-Control-Allow-Headers: Content-Type\r\n" +
                "\r\n"
        
        val response = headers + htmlContent
        
        validateHttpResponse(response, "text/html")
    }
    
    /**
     * 测试JSON响应格式
     */
    fun testJsonResponseFormat() {
        Log.d(TAG, "--- 测试JSON响应格式 ---")
        
        val jsonContent = """{"status":"success","message":"test"}"""
        val jsonBytes = jsonContent.toByteArray(StandardCharsets.UTF_8)
        
        val headers = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                "Content-Length: ${jsonBytes.size}\r\n" +
                "Connection: close\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n" +
                "Access-Control-Allow-Headers: Content-Type\r\n" +
                "\r\n"
        
        val response = headers + jsonContent
        
        validateHttpResponse(response, "application/json")
    }
    
    /**
     * 运行所有测试
     */
    fun runAllTests() {
        Log.d(TAG, "开始运行HTTP格式验证测试...")
        testHtmlResponseFormat()
        testJsonResponseFormat()
        Log.d(TAG, "HTTP格式验证测试完成")
    }
}

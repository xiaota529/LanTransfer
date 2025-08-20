package com.xiaota.lantransfer.test.helpers

import android.util.Log
import java.io.ByteArrayInputStream
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import com.xiaota.lantransfer.data.models.*

/**
 * HTTP�����ȡ���Թ��ߣ�������֤�µ������ȡ�߼�
 */
object HttpRequestReaderTestHelper {
    private const val TAG = "HttpRequestReaderTest"
    
    /**
     * ����GET�����ȡ
     */
    fun testGetRequestReading() {
        Log.d(TAG, "=== ����GET�����ȡ ===")
        
        val getRequest = "GET / HTTP/1.1\r\n" +
                "Host: 10.10.122.7:8083\r\n" +
                "Connection: keep-alive\r\n" +
                "User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36\r\n" +
                "Accept: text/html,application/xhtml+xml,application/xml;q=0.9\r\n" +
                "\r\n"
        
        Log.d(TAG, "ģ��GET����:")
        Log.d(TAG, getRequest)
        
        val inputStream = ByteArrayInputStream(getRequest.toByteArray(StandardCharsets.UTF_8))
        val result = simulateReadRequest(inputStream)
        
        Log.d(TAG, "��ȡ�������: ${result.length}")
        Log.d(TAG, "��ȡ���: ${result.take(200)}...")
        
        if (result.contains("GET / HTTP/1.1")) {
            Log.d(TAG, "? GET�����ȡ�ɹ�")
        } else {
            Log.e(TAG, "? GET�����ȡʧ��")
        }
        
        Log.d(TAG, "=== GET�����ȡ������� ===")
    }
    
    /**
     * ����POST�����ȡ
     */
    fun testPostRequestReading() {
        Log.d(TAG, "=== ����POST�����ȡ ===")
        
        val postBody = """{"message":"test","timestamp":1234567890}"""
        val postRequest = "POST /api/send-message HTTP/1.1\r\n" +
                "Host: 10.10.122.7:8083\r\n" +
                "Content-Type: application/json\r\n" +
                "Content-Length: ${postBody.toByteArray(StandardCharsets.UTF_8).size}\r\n" +
                "Connection: keep-alive\r\n" +
                "\r\n" +
                postBody
        
        Log.d(TAG, "ģ��POST����:")
        Log.d(TAG, postRequest)
        
        val inputStream = ByteArrayInputStream(postRequest.toByteArray(StandardCharsets.UTF_8))
        val result = simulateReadRequest(inputStream)
        
        Log.d(TAG, "��ȡ�������: ${result.length}")
        Log.d(TAG, "��ȡ���: ${result.take(300)}...")
        
        if (result.contains("POST /api/send-message HTTP/1.1") && result.contains(postBody)) {
            Log.d(TAG, "? POST�����ȡ�ɹ�")
        } else {
            Log.e(TAG, "? POST�����ȡʧ��")
        }
        
        Log.d(TAG, "=== POST�����ȡ������� ===")
    }
    
    /**
     * ���Գ��������ȡ
     */
    fun testLargeRequestReading() {
        Log.d(TAG, "=== ���Գ��������ȡ ===")
        
        val largeBody = "x".repeat(1000) // 1000�ַ�������
        val postRequest = "POST /api/send-message HTTP/1.1\r\n" +
                "Host: 10.10.122.7:8083\r\n" +
                "Content-Type: text/plain\r\n" +
                "Content-Length: ${largeBody.toByteArray(StandardCharsets.UTF_8).size}\r\n" +
                "Connection: keep-alive\r\n" +
                "\r\n" +
                largeBody
        
        Log.d(TAG, "ģ�ⳬ��POST�������ĳ���: ${largeBody.length}")
        
        val inputStream = ByteArrayInputStream(postRequest.toByteArray(StandardCharsets.UTF_8))
        val result = simulateReadRequest(inputStream)
        
        Log.d(TAG, "��ȡ�������: ${result.length}")
        Log.d(TAG, "��ȡ���ͷ��: ${result.take(200)}...")
        Log.d(TAG, "��ȡ���β��: ...${result.takeLast(50)}")
        
        if (result.contains("POST /api/send-message HTTP/1.1") && result.contains(largeBody)) {
            Log.d(TAG, "? ���������ȡ�ɹ�")
        } else {
            Log.e(TAG, "? ���������ȡʧ��")
        }
        
        Log.d(TAG, "=== ���������ȡ������� ===")
    }
    
    /**
     * ģ��readRequest����
     */
    private fun simulateReadRequest(input: java.io.InputStream): String {
        Log.d(TAG, "��ʼģ���ȡHTTP����...")
        
        try {
            val reader = BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8))
            val request = StringBuilder()
            var line: String?
            var headerEndFound = false
            var contentLength = 0
            
            // ��ȡHTTPͷ��
            Log.d(TAG, "��ȡHTTPͷ��...")
            while (reader.readLine().also { line = it } != null) {
                request.append(line).append("\r\n")
                Log.d(TAG, "Header line: $line")
                
                // ����Ƿ���Content-Lengthͷ��
                if (line!!.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = line!!.substringAfter("Content-Length:", "0").trim().toIntOrNull() ?: 0
                    Log.d(TAG, "Found Content-Length: $contentLength")
                }
                
                // ����Ƿ񵽴�ͷ�����������У�
                if (line!!.isEmpty()) {
                    Log.d(TAG, "����ͷ������")
                    request.append("\r\n")
                    headerEndFound = true
                    break
                }
            }
            
            // ������������ģ���ȡָ�����ȵ�����
            if (headerEndFound && contentLength > 0) {
                Log.d(TAG, "��ȡ�������ģ�����: $contentLength")
                val bodyBuffer = CharArray(contentLength)
                val bytesRead = reader.read(bodyBuffer, 0, contentLength)
                if (bytesRead > 0) {
                    val body = String(bodyBuffer, 0, bytesRead)
                    request.append(body)
                    Log.d(TAG, "��ȡ������ɣ�ʵ�ʳ���: $bytesRead")
                    Log.d(TAG, "��������: '$body'")
                }
            }
            
            val fullRequest = request.toString()
            Log.d(TAG, "�����ȡ��ɣ��ܳ���: ${fullRequest.length}")
            
            return fullRequest
            
        } catch (e: Exception) {
            Log.e(TAG, "ģ���ȡ����ʱ��������: ${e.message}", e)
            return ""
        }
    }
    
    /**
     * �������в���
     */
    fun runAllTests() {
        Log.d(TAG, "��ʼ����HTTP�����ȡ����...")
        testGetRequestReading()
        testPostRequestReading()
        testLargeRequestReading()
        Log.d(TAG, "HTTP�����ȡ�������")
    }
}

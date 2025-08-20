package com.xiaota.lantransfer.test.helpers

import android.util.Log
import com.xiaota.lantransfer.data.models.*
import java.io.ByteArrayInputStream
import java.io.InputStream

/**
 * HTTP������Թ��ߣ�������֤�����ȡ�߼�
 */
object HttpRequestTestHelper {
    private const val TAG = "HttpRequestTestHelper"
    
    /**
     * ����HTTP�����ȡ
     */
    fun testHttpRequestReading() {
        Log.d(TAG, "=== ��ʼ����HTTP�����ȡ ===")
        
        // ģ��һ��������HTTP POST����
        val testRequest = """POST /api/send-message HTTP/1.1
Host: 10.10.122.7:8083
Connection: keep-alive
Content-Length: 83
User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36
Accept: application/json
Content-Type: application/json
Origin: http://10.10.122.7:8083
Referer: http://10.10.122.7:8083/
Accept-Encoding: gzip, deflate
Accept-Language: zh-CN,zh;q=0.9,en;q=0.8

{"message":"234234","timestamp":1755505233931,"sender":"web","message_type":"TEXT"}"""
        
        Log.d(TAG, "�������󳤶�: ${testRequest.length}")
        Log.d(TAG, "������������:")
        testRequest.lines().forEachIndexed { index, line ->
            Log.d(TAG, "Line $index: '$line'")
        }
        
        // ת��ΪInputStream
        val inputStream = ByteArrayInputStream(testRequest.toByteArray())
        
        // ���Զ�ȡ�߼�
        val readRequest = readRequestTest(inputStream)
        Log.d(TAG, "��ȡ�������: ${readRequest.length}")
        Log.d(TAG, "��ȡ�������:")
        readRequest.lines().forEachIndexed { index, line ->
            Log.d(TAG, "Line $index: '$line'")
        }
        
        // ������������ȡ
        val bodyStart = readRequest.indexOf("\r\n\r\n")
        Log.d(TAG, "Body start index: $bodyStart")
        
        if (bodyStart != -1 && bodyStart + 4 < readRequest.length) {
            val requestBody = readRequest.substring(bodyStart + 4).trim()
            Log.d(TAG, "��ȡ��������: '$requestBody'")
            Log.d(TAG, "�����峤��: ${requestBody.length}")
            
            // ����JSON����
            try {
                val gson = com.google.gson.Gson()
                val webRequestMessage = gson.fromJson(requestBody, WebRequestMessage::class.java)
                Log.d(TAG, "JSON�����ɹ�: message='${webRequestMessage.message}', sender='${webRequestMessage.sender}'")
            } catch (e: Exception) {
                Log.e(TAG, "JSON����ʧ��: ${e.message}")
            }
        } else {
            Log.e(TAG, "�޷��ҵ�������")
        }
        
        Log.d(TAG, "=== HTTP�����ȡ������� ===")
    }
    
    /**
     * ���Զ�ȡ����ķ�����ģ��WebServerService�е��߼���
     */
    private fun readRequestTest(input: InputStream): String {
        // ���ȶ�ȡ�������ݵ��ֽ�����
        val allData = input.readAllBytes()
        Log.d(TAG, "Total bytes read: ${allData.size}")
        
        // ���ֽ�����ת��Ϊ�ַ���
        val fullRequest = String(allData, java.nio.charset.StandardCharsets.UTF_8)
        Log.d(TAG, "Full request as string: ${fullRequest.take(500)}...")
        
        // ����HTTPͷ�������ĵķָ���
        val headerEndIndex = fullRequest.indexOf("\r\n\r\n")
        if (headerEndIndex != -1) {
            val headers = fullRequest.substring(0, headerEndIndex + 4)
            val body = fullRequest.substring(headerEndIndex + 4)
            
            Log.d(TAG, "Headers: ${headers.take(200)}...")
            Log.d(TAG, "Body: '$body'")
            Log.d(TAG, "Body length: ${body.length}")
            
            return fullRequest
        } else {
            Log.w(TAG, "No header-body separator found")
            return fullRequest
        }
    }
    
    /**
     * �������в���
     */
    fun runAllTests() {
        Log.d(TAG, "��ʼ����HTTP�������...")
        
        try {
            testHttpRequestReading()
            Log.d(TAG, "����HTTP���������ɣ�")
        } catch (e: Exception) {
            Log.e(TAG, "HTTP������Թ����з�������: ${e.message}", e)
        }
    }
}

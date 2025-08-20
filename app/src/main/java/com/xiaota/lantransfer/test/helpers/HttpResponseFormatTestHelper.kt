package com.xiaota.lantransfer.test.helpers

import android.util.Log
import java.nio.charset.StandardCharsets
import com.xiaota.lantransfer.data.models.*

/**
 * HTTP��Ӧ��ʽ���Թ��ߣ�������֤��Ӧ��ʽ�Ƿ���ȷ
 */
object HttpResponseFormatTestHelper {
    private const val TAG = "HttpResponseFormatTest"
    
    /**
     * ����HTTP��Ӧ��ʽ
     */
    fun testHttpResponseFormat() {
        Log.d(TAG, "=== ��ʼ����HTTP��Ӧ��ʽ ===")
        
        // ����HTML��Ӧ��ʽ
        testHtmlResponseFormat()
        
        // ����JSON��Ӧ��ʽ
        testJsonResponseFormat()
        
        // ���Դ�����Ӧ��ʽ
        testErrorResponseFormat()
        
        Log.d(TAG, "=== HTTP��Ӧ��ʽ������� ===")
    }
    
    private fun testHtmlResponseFormat() {
        Log.d(TAG, "--- ����HTML��Ӧ��ʽ ---")
        
        val htmlContent = """<!DOCTYPE html>
<html>
<head>
    <title>Test</title>
</head>
<body>
    <h1>Hello World</h1>
</body>
</html>"""
        
        val htmlBytes = htmlContent.toByteArray(StandardCharsets.UTF_8)
        val response = """HTTP/1.1 200 OK
Content-Type: text/html; charset=utf-8
Content-Length: ${htmlBytes.size}
Connection: close
Access-Control-Allow-Origin: *
Access-Control-Allow-Methods: GET, POST, OPTIONS
Access-Control-Allow-Headers: Content-Type

$htmlContent"""
        
        Log.d(TAG, "HTML��Ӧ�ܳ���: ${response.length}")
        Log.d(TAG, "HTML���ݳ���: ${htmlContent.length}")
        Log.d(TAG, "HTML�����ֽ���: ${htmlBytes.size}")
        Log.d(TAG, "Content-Lengthͷ��ֵ: ${htmlBytes.size}")
        
        // ��֤Content-Length�Ƿ���ȷ
        val contentLengthMatch = Regex("Content-Length: (\\d+)").find(response)
        if (contentLengthMatch != null) {
            val contentLength = contentLengthMatch.groupValues[1].toInt()
            Log.d(TAG, "������Content-Length: $contentLength")
            
            if (contentLength == htmlBytes.size) {
                Log.d(TAG, "? Content-Length��ȷ")
            } else {
                Log.e(TAG, "? Content-Length����: ����${htmlBytes.size}, ʵ��$contentLength")
            }
        } else {
            Log.e(TAG, "? δ�ҵ�Content-Lengthͷ��")
        }
        
        // ��֤��Ӧ��ʽ
        validateResponseFormat(response, "HTML")
    }
    
    private fun testJsonResponseFormat() {
        Log.d(TAG, "--- ����JSON��Ӧ��ʽ ---")
        
        val jsonContent = """{"status":"success","message":"test"}"""
        val jsonBytes = jsonContent.toByteArray(StandardCharsets.UTF_8)
        val response = """HTTP/1.1 200 OK
Content-Type: application/json; charset=utf-8
Content-Length: ${jsonBytes.size}
Connection: close
Access-Control-Allow-Origin: *
Access-Control-Allow-Methods: GET, POST, OPTIONS
Access-Control-Allow-Headers: Content-Type

$jsonContent"""
        
        Log.d(TAG, "JSON��Ӧ�ܳ���: ${response.length}")
        Log.d(TAG, "JSON���ݳ���: ${jsonContent.length}")
        Log.d(TAG, "JSON�����ֽ���: ${jsonBytes.size}")
        Log.d(TAG, "Content-Lengthͷ��ֵ: ${jsonBytes.size}")
        
        // ��֤Content-Length�Ƿ���ȷ
        val contentLengthMatch = Regex("Content-Length: (\\d+)").find(response)
        if (contentLengthMatch != null) {
            val contentLength = contentLengthMatch.groupValues[1].toInt()
            Log.d(TAG, "������Content-Length: $contentLength")
            
            if (contentLength == jsonBytes.size) {
                Log.d(TAG, "? Content-Length��ȷ")
            } else {
                Log.e(TAG, "? Content-Length����: ����${jsonBytes.size}, ʵ��$contentLength")
            }
        } else {
            Log.e(TAG, "? δ�ҵ�Content-Lengthͷ��")
        }
        
        // ��֤��Ӧ��ʽ
        validateResponseFormat(response, "JSON")
    }
    
    private fun testErrorResponseFormat() {
        Log.d(TAG, "--- ���Դ�����Ӧ��ʽ ---")
        
        val errorMessage = "Not Found"
        val messageBytes = errorMessage.toByteArray(StandardCharsets.UTF_8)
        val response = """HTTP/1.1 404 Not Found
Content-Type: text/plain; charset=utf-8
Content-Length: ${messageBytes.size}
Access-Control-Allow-Origin: *

$errorMessage"""
        
        Log.d(TAG, "������Ӧ�ܳ���: ${response.length}")
        Log.d(TAG, "������Ϣ����: ${errorMessage.length}")
        Log.d(TAG, "������Ϣ�ֽ���: ${messageBytes.size}")
        Log.d(TAG, "Content-Lengthͷ��ֵ: ${messageBytes.size}")
        
        // ��֤Content-Length�Ƿ���ȷ
        val contentLengthMatch = Regex("Content-Length: (\\d+)").find(response)
        if (contentLengthMatch != null) {
            val contentLength = contentLengthMatch.groupValues[1].toInt()
            Log.d(TAG, "������Content-Length: $contentLength")
            
            if (contentLength == messageBytes.size) {
                Log.d(TAG, "? Content-Length��ȷ")
            } else {
                Log.e(TAG, "? Content-Length����: ����${messageBytes.size}, ʵ��$contentLength")
            }
        } else {
            Log.e(TAG, "? δ�ҵ�Content-Lengthͷ��")
        }
        
        // ��֤��Ӧ��ʽ
        validateResponseFormat(response, "Error")
    }
    
    private fun validateResponseFormat(response: String, type: String) {
        Log.d(TAG, "--- ��֤${type}��Ӧ��ʽ ---")
        
        // ���HTTP״̬��
        if (response.startsWith("HTTP/1.1")) {
            Log.d(TAG, "? HTTP״̬�и�ʽ��ȷ")
        } else {
            Log.e(TAG, "? HTTP״̬�и�ʽ����")
        }
        
        // ���ͷ�������ķָ���
        if (response.contains("\r\n\r\n")) {
            Log.d(TAG, "? ͷ�������ķָ�����ȷ")
        } else {
            Log.e(TAG, "? ͷ�������ķָ�������")
        }
        
        // ���Content-Typeͷ��
        if (response.contains("Content-Type:")) {
            Log.d(TAG, "? Content-Typeͷ������")
        } else {
            Log.e(TAG, "? Content-Typeͷ��ȱʧ")
        }
        
        // ���Content-Lengthͷ��
        if (response.contains("Content-Length:")) {
            Log.d(TAG, "? Content-Lengthͷ������")
        } else {
            Log.e(TAG, "? Content-Lengthͷ��ȱʧ")
        }
        
        // ���Connectionͷ��
        if (response.contains("Connection:")) {
            Log.d(TAG, "? Connectionͷ������")
        } else {
            Log.e(TAG, "? Connectionͷ��ȱʧ")
        }
        
        // ���CORSͷ��
        if (response.contains("Access-Control-Allow-Origin:")) {
            Log.d(TAG, "? CORSͷ������")
        } else {
            Log.e(TAG, "? CORSͷ��ȱʧ")
        }
    }
    
    /**
     * �������в���
     */
    fun runAllTests() {
        Log.d(TAG, "��ʼ����HTTP��Ӧ��ʽ����...")
        testHttpResponseFormat()
        Log.d(TAG, "HTTP��Ӧ��ʽ�������")
    }
}

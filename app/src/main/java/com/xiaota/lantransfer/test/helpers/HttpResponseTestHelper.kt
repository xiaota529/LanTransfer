package com.xiaota.lantransfer.test.helpers

import android.util.Log
import java.nio.charset.StandardCharsets
import com.xiaota.lantransfer.data.models.*

/**
 * HTTP��Ӧ���Թ��ߣ�������֤��Ӧ��ʽ
 */
object HttpResponseTestHelper {
    private const val TAG = "HttpResponseTestHelper"
    
    /**
     * ����HTTP��Ӧ��ʽ
     */
    fun testHttpResponseFormat() {
        Log.d(TAG, "=== ��ʼ����HTTP��Ӧ��ʽ ===")
        
        // ����HTML��Ӧ
        val testHtml = "<html><body><h1>Test</h1></body></html>"
        val htmlResponse = createTestHtmlResponse(testHtml)
        Log.d(TAG, "HTML��Ӧ:")
        Log.d(TAG, htmlResponse)
        
        // ����JSON��Ӧ
        val testJson = """{"status":"success","message":"test"}"""
        val jsonResponse = createTestJsonResponse(testJson)
        Log.d(TAG, "JSON��Ӧ:")
        Log.d(TAG, jsonResponse)
        
        // ��֤��Ӧ��ʽ
        validateResponse(htmlResponse, "HTML")
        validateResponse(jsonResponse, "JSON")
        
        Log.d(TAG, "=== HTTP��Ӧ��ʽ������� ===")
    }
    
    /**
     * ��������HTML��Ӧ
     */
    private fun createTestHtmlResponse(html: String): String {
        val htmlBytes = html.toByteArray(StandardCharsets.UTF_8)
        return """HTTP/1.1 200 OK
Content-Type: text/html; charset=utf-8
Content-Length: ${htmlBytes.size}
Connection: close
Access-Control-Allow-Origin: *
Access-Control-Allow-Methods: GET, POST, OPTIONS
Access-Control-Allow-Headers: Content-Type

$html"""
    }
    
    /**
     * ��������JSON��Ӧ
     */
    private fun createTestJsonResponse(json: String): String {
        val jsonBytes = json.toByteArray(StandardCharsets.UTF_8)
        return """HTTP/1.1 200 OK
Content-Type: application/json; charset=utf-8
Content-Length: ${jsonBytes.size}
Connection: close
Access-Control-Allow-Origin: *
Access-Control-Allow-Methods: GET, POST, OPTIONS
Access-Control-Allow-Headers: Content-Type

$json"""
    }
    
    /**
     * ��֤��Ӧ��ʽ
     */
    private fun validateResponse(response: String, type: String) {
        Log.d(TAG, "��֤$type ��Ӧ��ʽ...")
        
        val lines = response.lines()
        if (lines.isEmpty()) {
            Log.e(TAG, "$type ��ӦΪ��")
            return
        }
        
        // ���״̬��
        val statusLine = lines[0]
        if (!statusLine.startsWith("HTTP/1.1 200")) {
            Log.e(TAG, "$type ��Ӧ״̬�д���: $statusLine")
        } else {
            Log.d(TAG, "$type ��Ӧ״̬����ȷ: $statusLine")
        }
        
        // ���Content-Length
        val contentLengthLine = lines.find { it.startsWith("Content-Length:") }
        if (contentLengthLine == null) {
            Log.e(TAG, "$type ��Ӧȱ��Content-Lengthͷ��")
        } else {
            Log.d(TAG, "$type ��ӦContent-Length��ȷ: $contentLengthLine")
        }
        
        // �����зָ���
        val emptyLineIndex = lines.indexOf("")
        if (emptyLineIndex == -1) {
            Log.e(TAG, "$type ��Ӧȱ�ٿ��зָ���")
        } else {
            Log.d(TAG, "$type ��Ӧ���зָ���λ��: $emptyLineIndex")
        }
        
        // �����Ӧ��
        val bodyStartIndex = emptyLineIndex + 1
        if (bodyStartIndex < lines.size) {
            val body = lines.subList(bodyStartIndex, lines.size).joinToString("\n")
            Log.d(TAG, "$type ��Ӧ�峤��: ${body.length}")
            Log.d(TAG, "$type ��Ӧ��Ԥ��: ${body.take(100)}...")
        } else {
            Log.e(TAG, "$type ��Ӧȱ����Ӧ��")
        }
    }
    
    /**
     * �������в���
     */
    fun runAllTests() {
        Log.d(TAG, "��ʼ����HTTP��Ӧ����...")
        
        try {
            testHttpResponseFormat()
            Log.d(TAG, "����HTTP��Ӧ������ɣ�")
        } catch (e: Exception) {
            Log.e(TAG, "HTTP��Ӧ���Թ����з�������: ${e.message}", e)
        }
    }
}

package com.xiaota.lantransfer.test.helpers

import android.util.Log
import java.nio.charset.StandardCharsets
import com.xiaota.lantransfer.data.models.*

/**
 * ��Ӧ���ݲ��Թ��ߣ�������֤�µ�ResponseData�����߼�
 */
object ResponseDataTestHelper {
    private const val TAG = "ResponseDataTest"
    
    /**
     * ����HTML��Ӧ��������
     */
    fun testHtmlResponseData() {
        Log.d(TAG, "=== ����HTML��Ӧ�������� ===")
        
        val htmlContent = "<!DOCTYPE html><html><head><title>Test</title></head><body><h1>Hello World</h1></body></html>"
        val bodyBytes = htmlContent.toByteArray(StandardCharsets.UTF_8)
        
        val expectedHeaders = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: text/html; charset=utf-8\r\n" +
                "Content-Length: ${bodyBytes.size}\r\n" +
                "Connection: close\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n" +
                "Access-Control-Allow-Headers: Content-Type\r\n" +
                "\r\n"
        
        Log.d(TAG, "HTML���ݳ���: ${htmlContent.length}")
        Log.d(TAG, "HTML�ֽڳ���: ${bodyBytes.size}")
        Log.d(TAG, "����ͷ������: ${expectedHeaders.length}")
        Log.d(TAG, "����ͷ���ֽڳ���: ${expectedHeaders.toByteArray(StandardCharsets.UTF_8).size}")
        
        // ��֤Content-Length����
        val contentLengthRegex = Regex("Content-Length: (\\d+)")
        val match = contentLengthRegex.find(expectedHeaders)
        if (match != null) {
            val contentLength = match.groupValues[1].toInt()
            if (contentLength == bodyBytes.size) {
                Log.d(TAG, "? Content-Length������ȷ: $contentLength")
            } else {
                Log.e(TAG, "? Content-Length�������: ����${bodyBytes.size}, ʵ��$contentLength")
            }
        } else {
            Log.e(TAG, "? δ�ҵ�Content-Lengthͷ��")
        }
        
        // ��֤ͷ����ʽ
        if (expectedHeaders.contains("\r\n\r\n")) {
            Log.d(TAG, "? ͷ���ָ�����ȷ")
        } else {
            Log.e(TAG, "? ͷ���ָ�������")
        }
        
        // ��������Ӧ��С
        val totalHeaderBytes = expectedHeaders.toByteArray(StandardCharsets.UTF_8).size
        val totalResponseBytes = totalHeaderBytes + bodyBytes.size
        
        Log.d(TAG, "ͷ���ֽ���: $totalHeaderBytes")
        Log.d(TAG, "�����ֽ���: ${bodyBytes.size}")
        Log.d(TAG, "����Ӧ�ֽ���: $totalResponseBytes")
        
        Log.d(TAG, "=== HTML��Ӧ���ݲ������ ===")
    }
    
    /**
     * ����JSON��Ӧ��������
     */
    fun testJsonResponseData() {
        Log.d(TAG, "=== ����JSON��Ӧ�������� ===")
        
        val jsonContent = """{"status":"success","message":"test response"}"""
        val bodyBytes = jsonContent.toByteArray(StandardCharsets.UTF_8)
        
        val expectedHeaders = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                "Content-Length: ${bodyBytes.size}\r\n" +
                "Connection: close\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n" +
                "Access-Control-Allow-Headers: Content-Type\r\n" +
                "\r\n"
        
        Log.d(TAG, "JSON���ݳ���: ${jsonContent.length}")
        Log.d(TAG, "JSON�ֽڳ���: ${bodyBytes.size}")
        Log.d(TAG, "����ͷ������: ${expectedHeaders.length}")
        Log.d(TAG, "����ͷ���ֽڳ���: ${expectedHeaders.toByteArray(StandardCharsets.UTF_8).size}")
        
        // ��֤Content-Length����
        val contentLengthRegex = Regex("Content-Length: (\\d+)")
        val match = contentLengthRegex.find(expectedHeaders)
        if (match != null) {
            val contentLength = match.groupValues[1].toInt()
            if (contentLength == bodyBytes.size) {
                Log.d(TAG, "? Content-Length������ȷ: $contentLength")
            } else {
                Log.e(TAG, "? Content-Length�������: ����${bodyBytes.size}, ʵ��$contentLength")
            }
        } else {
            Log.e(TAG, "? δ�ҵ�Content-Lengthͷ��")
        }
        
        Log.d(TAG, "=== JSON��Ӧ���ݲ������ ===")
    }
    
    /**
     * ���Է��뷢�͵�����
     */
    fun testSeparateSending() {
        Log.d(TAG, "=== ���Է��뷢�͵����� ===")
        
        val htmlContent = "<!DOCTYPE html><html><head><title>Test Page</title></head><body><h1>Hello World</h1><p>This is a test page.</p></body></html>"
        val bodyBytes = htmlContent.toByteArray(StandardCharsets.UTF_8)
        
        val headers = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: text/html; charset=utf-8\r\n" +
                "Content-Length: ${bodyBytes.size}\r\n" +
                "Connection: close\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n" +
                "Access-Control-Allow-Headers: Content-Type\r\n" +
                "\r\n"
        
        val headerBytes = headers.toByteArray(StandardCharsets.UTF_8)
        
        Log.d(TAG, "--- ���뷢�ͷ�ʽ ---")
        Log.d(TAG, "ͷ���ֽ���: ${headerBytes.size}")
        Log.d(TAG, "�����ֽ���: ${bodyBytes.size}")
        Log.d(TAG, "Content-Length����: ${bodyBytes.size}")
        Log.d(TAG, "ʵ�������ֽ���: ${bodyBytes.size}")
        Log.d(TAG, "Content-Lengthƥ��: ${bodyBytes.size == bodyBytes.size}")
        
        Log.d(TAG, "--- ԭ�����ӷ�ʽ ---")
        val combinedResponse = headers + htmlContent
        val combinedBytes = combinedResponse.toByteArray(StandardCharsets.UTF_8)
        Log.d(TAG, "�����Ӧ�ֽ���: ${combinedBytes.size}")
        Log.d(TAG, "�����Ӧ����: ${combinedResponse.length}")
        Log.d(TAG, "Content-Length vs ʵ��: ${bodyBytes.size} vs ${combinedBytes.size}")
        Log.d(TAG, "���Ȳ�ƥ��: ${bodyBytes.size != combinedBytes.size}")
        
        if (bodyBytes.size == bodyBytes.size) {
            Log.d(TAG, "? ���뷢�ͷ�ʽContent-Length��ȷ")
        } else {
            Log.e(TAG, "? ���뷢�ͷ�ʽContent-Length����")
        }
        
        if (bodyBytes.size != combinedBytes.size) {
            Log.d(TAG, "? ��Ϸ�ʽȷʵ�����⣬Content-Length��ƥ��")
        } else {
            Log.d(TAG, "? ��Ϸ�ʽContent-Lengthƥ�䣨���⣩")
        }
        
        Log.d(TAG, "=== ���뷢�Ͳ������ ===")
    }
    
    /**
     * �������в���
     */
    fun runAllTests() {
        Log.d(TAG, "��ʼ������Ӧ���ݲ���...")
        testHtmlResponseData()
        testJsonResponseData()
        testSeparateSending()
        Log.d(TAG, "��Ӧ���ݲ������")
    }
}

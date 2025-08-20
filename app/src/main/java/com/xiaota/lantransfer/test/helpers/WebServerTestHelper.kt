package com.xiaota.lantransfer.test.helpers

import android.util.Log
import kotlinx.coroutines.*
import java.io.*
import java.net.Socket
import java.nio.charset.StandardCharsets
import com.xiaota.lantransfer.network.services.WebServerService

/**
 * Web���������Թ��ߣ�������֤�������Ƿ���������
 */
object WebServerTestHelper {
    private const val TAG = "WebServerTestHelper"
    
    /**
     * ����Web����������
     */
    fun testWebServerConnection(host: String, port: Int) {
        Log.d(TAG, "=== ��ʼ����Web���������� ===")
        Log.d(TAG, "���Ե�ַ: $host:$port")
        
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d(TAG, "����Socket����...")
                val socket = Socket(host, port)
                Log.d(TAG, "Socket���ӳɹ�")
                
                val output = socket.getOutputStream()
                val input = socket.getInputStream()
                
                // ����HTTP GET����
                val request = """GET / HTTP/1.1
Host: $host:$port
Connection: close
User-Agent: WebServerTestHelper

"""
                
                Log.d(TAG, "����HTTP����...")
                Log.d(TAG, "��������:")
                Log.d(TAG, request)
                
                output.write(request.toByteArray(StandardCharsets.UTF_8))
                output.flush()
                
                Log.d(TAG, "�ȴ���������Ӧ...")
                
                // ��ȡ��Ӧ
                val response = input.readAllBytes()
                val responseString = String(response, StandardCharsets.UTF_8)
                
                Log.d(TAG, "�յ���������Ӧ:")
                Log.d(TAG, "��Ӧ����: ${response.size} �ֽ�")
                Log.d(TAG, "��Ӧ����:")
                Log.d(TAG, responseString.take(1000))
                
                socket.close()
                Log.d(TAG, "Socket�����ѹر�")
                
                // ��֤��Ӧ
                validateResponse(responseString)
                
            } catch (e: Exception) {
                Log.e(TAG, "����Web����������ʱ��������: ${e.message}", e)
            }
        }
    }
    
    /**
     * ��֤��������Ӧ
     */
    private fun validateResponse(response: String) {
        Log.d(TAG, "=== ��֤��������Ӧ ===")
        
        val lines = response.lines()
        if (lines.isEmpty()) {
            Log.e(TAG, "��ӦΪ��")
            return
        }
        
        // ���״̬��
        val statusLine = lines[0]
        Log.d(TAG, "״̬��: $statusLine")
        
        if (statusLine.startsWith("HTTP/1.1 200")) {
            Log.d(TAG, "? ״̬����ȷ (200 OK)")
        } else {
            Log.e(TAG, "? ״̬�����: $statusLine")
        }
        
        // ���Content-Type
        val contentTypeLine = lines.find { it.startsWith("Content-Type:") }
        if (contentTypeLine != null) {
            Log.d(TAG, "? Content-Type: $contentTypeLine")
        } else {
            Log.e(TAG, "? ȱ��Content-Typeͷ��")
        }
        
        // ���Content-Length
        val contentLengthLine = lines.find { it.startsWith("Content-Length:") }
        if (contentLengthLine != null) {
            Log.d(TAG, "? Content-Length: $contentLengthLine")
        } else {
            Log.e(TAG, "? ȱ��Content-Lengthͷ��")
        }
        
        // �����Ӧ��
        val emptyLineIndex = lines.indexOf("")
        if (emptyLineIndex != -1 && emptyLineIndex + 1 < lines.size) {
            val body = lines.subList(emptyLineIndex + 1, lines.size).joinToString("\n")
            Log.d(TAG, "? ��Ӧ����ڣ�����: ${body.length}")
            if (body.contains("<html>") || body.contains("<!DOCTYPE html>")) {
                Log.d(TAG, "? ��Ӧ�����HTML����")
            } else {
                Log.w(TAG, "? ��Ӧ�岻����HTML����")
            }
        } else {
            Log.e(TAG, "? ��Ӧ��Ϊ�ջ��ʽ����")
        }
        
        Log.d(TAG, "=== ��Ӧ��֤��� ===")
    }
    
    /**
     * �������в���
     */
    fun runAllTests() {
        Log.d(TAG, "��ʼ����Web����������...")
        
        try {
            // ���Ա�������
            testWebServerConnection("127.0.0.1", 8083)
            
            // �ӳٺ���Ա��ö˿�
            CoroutineScope(Dispatchers.IO).launch {
                delay(2000)
                testWebServerConnection("127.0.0.1", 8084)
            }
            
            Log.d(TAG, "����Web����������������")
        } catch (e: Exception) {
            Log.e(TAG, "Web���������Թ����з�������: ${e.message}", e)
        }
    }
}

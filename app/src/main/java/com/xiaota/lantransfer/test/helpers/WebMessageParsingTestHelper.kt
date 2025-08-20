package com.xiaota.lantransfer.test.helpers

import android.util.Log
import com.xiaota.lantransfer.data.models.*

/**
 * Web��Ϣ�������Թ��ߣ�������֤Web������Ϣ��JSON����
 */
object WebMessageParsingTestHelper {
    private const val TAG = "WebMessageParsingTest"
    
    /**
     * ���Ա�׼Web������Ϣ����
     */
    fun testStandardWebRequestParsing() {
        Log.d(TAG, "=== ���Ա�׼Web������Ϣ���� ===")
        
        val testMessage = "Hello from web!"
        val testJson = """{"message":"$testMessage","timestamp":${System.currentTimeMillis()},"sender":"web","message_type":"TEXT"}"""
        
        Log.d(TAG, "����JSON: $testJson")
        
        try {
            val webRequest = WebRequestMessage.fromJson(testJson)
            if (webRequest != null) {
                Log.d(TAG, "? JSON�����ɹ�")
                Log.d(TAG, "��Ϣ����: '${webRequest.message}'")
                Log.d(TAG, "������: '${webRequest.sender}'")
                Log.d(TAG, "��Ϣ����: '${webRequest.messageType}'")
                Log.d(TAG, "ʱ���: ${webRequest.timestamp}")
                
                if (webRequest.message == testMessage) {
                    Log.d(TAG, "? ��Ϣ������ȷ")
                } else {
                    Log.e(TAG, "? ��Ϣ���ݴ���: ����'$testMessage', ʵ��'${webRequest.message}'")
                }
            } else {
                Log.e(TAG, "? JSON��������null")
            }
        } catch (e: Exception) {
            Log.e(TAG, "? JSON�����쳣: ${e.message}")
            e.printStackTrace()
        }
        
        Log.d(TAG, "=== ��׼Web������Ϣ����������� ===")
    }
    
    /**
     * ���԰��������ַ�����Ϣ����
     */
    fun testSpecialCharacterParsing() {
        Log.d(TAG, "=== ���������ַ���Ϣ���� ===")
        
        val testMessage = "Hello \"world\"! �������Ĳ��� & special chars: @#$%"
        val testJson = """{"message":"$testMessage","timestamp":${System.currentTimeMillis()},"sender":"web","message_type":"TEXT"}"""
        
        Log.d(TAG, "���������ַ�JSON: $testJson")
        
        try {
            val webRequest = WebRequestMessage.fromJson(testJson)
            if (webRequest != null) {
                Log.d(TAG, "? �����ַ�JSON�����ɹ�")
                Log.d(TAG, "��Ϣ����: '${webRequest.message}'")
                
                if (webRequest.message == testMessage) {
                    Log.d(TAG, "? �����ַ���Ϣ������ȷ")
                } else {
                    Log.e(TAG, "? �����ַ���Ϣ���ݴ���")
                }
            } else {
                Log.e(TAG, "? �����ַ�JSON��������null")
            }
        } catch (e: Exception) {
            Log.e(TAG, "? �����ַ�JSON�����쳣: ${e.message}")
            e.printStackTrace()
        }
        
        Log.d(TAG, "=== �����ַ���Ϣ����������� ===")
    }
    
    /**
     * ���Դ����JSON��ʽ
     */
    fun testInvalidJsonParsing() {
        Log.d(TAG, "=== ������ЧJSON���� ===")
        
        val invalidJsons = listOf(
            """{"message":"test","timestamp":invalid,"sender":"web"}""", // ��Чtimestamp
            """{"message":"test","sender":"web"}""", // ȱ��timestamp
            """{"msg":"test","timestamp":123456,"sender":"web"}""", // ������ֶ���
            """{"message":123,"timestamp":123456,"sender":"web"}""", // ������ֶ�����
            """invalid json string""", // ��ȫ��Ч��JSON
            """""", // ���ַ���
            """{}""" // �ն���
        )
        
        invalidJsons.forEachIndexed { index, json ->
            Log.d(TAG, "������ЧJSON $index: $json")
            
            try {
                val webRequest = WebRequestMessage.fromJson(json)
                if (webRequest != null) {
                    Log.w(TAG, "?? ����ؽ����ɹ���: ${webRequest.message}")
                } else {
                    Log.d(TAG, "? ��ȷ�ط���null")
                }
            } catch (e: Exception) {
                Log.d(TAG, "? ��ȷ���׳��쳣: ${e.message}")
            }
        }
        
        Log.d(TAG, "=== ��ЧJSON����������� ===")
    }
    
    /**
     * ����������HTTP���������
     */
    fun testHttpRequestBodyParsing() {
        Log.d(TAG, "=== ����HTTP��������� ===")
        
        val testMessage = "Hello from HTTP request!"
        val requestBody = """{"message":"$testMessage","timestamp":${System.currentTimeMillis()},"sender":"web","message_type":"TEXT"}"""
        
        val httpRequest = """POST /api/send-message HTTP/1.1
Host: 10.10.122.7:8083
Content-Type: application/json
Content-Length: ${requestBody.toByteArray().size}
Connection: keep-alive

$requestBody"""
        
        Log.d(TAG, "ģ��HTTP����:")
        Log.d(TAG, httpRequest)
        
        // ģ���������
        val bodyStart = httpRequest.indexOf("\r\n\r\n")
        if (bodyStart != -1 && bodyStart + 4 < httpRequest.length) {
            val extractedBody = httpRequest.substring(bodyStart + 4).trim()
            Log.d(TAG, "��ȡ��������: '$extractedBody'")
            
            try {
                val webRequest = WebRequestMessage.fromJson(extractedBody)
                if (webRequest != null) {
                    Log.d(TAG, "? HTTP����������ɹ�")
                    Log.d(TAG, "��Ϣ����: '${webRequest.message}'")
                    
                    if (webRequest.message == testMessage) {
                        Log.d(TAG, "? HTTP��Ϣ������ȷ")
                    } else {
                        Log.e(TAG, "? HTTP��Ϣ���ݴ���")
                    }
                } else {
                    Log.e(TAG, "? HTTP�������������null")
                }
            } catch (e: Exception) {
                Log.e(TAG, "? HTTP����������쳣: ${e.message}")
                e.printStackTrace()
            }
        } else {
            Log.e(TAG, "? �޷��ҵ�HTTP������")
        }
        
        Log.d(TAG, "=== HTTP���������������� ===")
    }
    
    /**
     * �������в���
     */
    fun runAllTests() {
        Log.d(TAG, "��ʼ����Web��Ϣ��������...")
        testStandardWebRequestParsing()
        testSpecialCharacterParsing()
        testInvalidJsonParsing()
        testHttpRequestBodyParsing()
        Log.d(TAG, "Web��Ϣ�����������")
    }
}

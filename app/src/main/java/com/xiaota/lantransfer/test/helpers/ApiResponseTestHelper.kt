package com.xiaota.lantransfer.test.helpers

import android.util.Log
import com.google.gson.Gson
import com.xiaota.lantransfer.data.models.*

/**
 * API��Ӧ���Թ��ߣ�������֤API�˵㷵����ȷ��JSON��ʽ
 */
object ApiResponseTestHelper {
    private const val TAG = "ApiResponseTest"
    
    /**
     * ����״̬API��Ӧ��ʽ
     */
    fun testStatusApiResponse() {
        Log.d(TAG, "=== ����״̬API��Ӧ��ʽ ===")
        
        // ģ�ⴴ��״̬��Ӧ
        val status = WebResponseMessage(
            status = "running",
            message = "Server is running",
            data = mapOf(
                "port" to 8083,
                "server_info" to mapOf(
                    "name" to "Web���������",
                    "version" to "1.0.0",
                    "uptime" to System.currentTimeMillis()
                )
            )
        )
        
        val statusJson = WebResponseMessage.toJson(status)
        Log.d(TAG, "״̬API JSON��Ӧ:")
        Log.d(TAG, statusJson)
        
        // ��֤JSON��ʽ
        try {
            val gson = Gson()
            val parsedResponse = gson.fromJson(statusJson, WebResponseMessage::class.java)
            
            if (parsedResponse.status == "running") {
                Log.d(TAG, "? ״̬�ֶ���ȷ")
            } else {
                Log.e(TAG, "? ״̬�ֶδ���: ${parsedResponse.status}")
            }
            
            if (parsedResponse.message == "Server is running") {
                Log.d(TAG, "? ��Ϣ�ֶ���ȷ")
            } else {
                Log.e(TAG, "? ��Ϣ�ֶδ���: ${parsedResponse.message}")
            }
            
            if (parsedResponse.data != null) {
                Log.d(TAG, "? �����ֶδ���")
                Log.d(TAG, "��������: ${parsedResponse.data}")
            } else {
                Log.e(TAG, "? �����ֶ�ȱʧ")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "? JSON����ʧ��: ${e.message}")
        }
        
        Log.d(TAG, "=== ״̬API��Ӧ��ʽ������� ===")
    }
    
    /**
     * ���Է�����ϢAPI��Ӧ��ʽ
     */
    fun testSendMessageApiResponse() {
        Log.d(TAG, "=== ���Է�����ϢAPI��Ӧ��ʽ ===")
        
        // ģ��ɹ���Ӧ
        val successResponse = WebResponseMessage("success", "Message sent")
        val successJson = WebResponseMessage.toJson(successResponse)
        Log.d(TAG, "�ɹ���ӦJSON:")
        Log.d(TAG, successJson)
        
        // ģ�������Ӧ
        val errorResponse = WebResponseMessage("error", "Empty message")
        val errorJson = WebResponseMessage.toJson(errorResponse)
        Log.d(TAG, "������ӦJSON:")
        Log.d(TAG, errorJson)
        
        // ��֤�ɹ���Ӧ��ʽ
        try {
            val gson = Gson()
            val parsedSuccess = gson.fromJson(successJson, WebResponseMessage::class.java)
            
            if (parsedSuccess.status == "success" && parsedSuccess.message == "Message sent") {
                Log.d(TAG, "? �ɹ���Ӧ��ʽ��ȷ")
            } else {
                Log.e(TAG, "? �ɹ���Ӧ��ʽ����")
            }
            
            val parsedError = gson.fromJson(errorJson, WebResponseMessage::class.java)
            
            if (parsedError.status == "error" && parsedError.message == "Empty message") {
                Log.d(TAG, "? ������Ӧ��ʽ��ȷ")
            } else {
                Log.e(TAG, "? ������Ӧ��ʽ����")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "? ��ӦJSON����ʧ��: ${e.message}")
        }
        
        Log.d(TAG, "=== ������ϢAPI��Ӧ��ʽ������� ===")
    }
    
    /**
     * ����JavaScript��������Ӧ��ʽ
     */
    fun testJavaScriptExpectedFormat() {
        Log.d(TAG, "=== ����JavaScript��������Ӧ��ʽ ===")
        
        // JavaScript������״̬��Ӧ��ʽ
        val expectedStatusFormat = """
        {
            "status": "running",
            "message": "Server is running",
            "data": {
                "port": 8083,
                "server_info": {
                    "name": "Web���������",
                    "version": "1.0.0",
                    "uptime": 1234567890
                }
            }
        }
        """.trimIndent()
        
        Log.d(TAG, "JavaScript������״̬��Ӧ��ʽ:")
        Log.d(TAG, expectedStatusFormat)
        
        // ��֤���ǵ���Ӧ�Ƿ��������
        val ourStatus = WebResponseMessage(
            status = "running",
            message = "Server is running",
            data = mapOf(
                "port" to 8083,
                "server_info" to mapOf(
                    "name" to "Web���������",
                    "version" to "1.0.0",
                    "uptime" to 1234567890L
                )
            )
        )
        
        val ourStatusJson = WebResponseMessage.toJson(ourStatus)
        Log.d(TAG, "���ǵ�״̬��Ӧ��ʽ:")
        Log.d(TAG, ourStatusJson)
        
        // ���ؼ��ֶ�
        if (ourStatusJson.contains("\"status\"") && ourStatusJson.contains("\"data\"") && ourStatusJson.contains("\"port\"")) {
            Log.d(TAG, "? ��Ӧ��ʽ����JavaScript�����Ĺؼ��ֶ�")
        } else {
            Log.e(TAG, "? ��Ӧ��ʽȱ��JavaScript�����Ĺؼ��ֶ�")
        }
        
        Log.d(TAG, "=== JavaScript������ʽ������� ===")
    }
    
    /**
     * �������в���
     */
    fun runAllTests() {
        Log.d(TAG, "��ʼ����API��Ӧ����...")
        testStatusApiResponse()
        testSendMessageApiResponse()
        testJavaScriptExpectedFormat()
        Log.d(TAG, "API��Ӧ�������")
    }
}

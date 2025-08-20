package com.xiaota.lantransfer.test.helpers

import android.util.Log
import com.xiaota.lantransfer.network.services.WebServerService

/**
 * ·�ɲ��Թ��ߣ�������֤·��ƥ���߼�
 */
object RouteTestHelper {
    private const val TAG = "RouteTestHelper"
    
    /**
     * ����·��ƥ���߼�
     */
    fun testRouteMatching() {
        Log.d(TAG, "=== ��ʼ����·��ƥ���߼� ===")
        
        // ����GET����·��
        testGetRoute("GET / HTTP/1.1", "��·������")
        testGetRoute("GET /index.html HTTP/1.1", "index.html����")
        testGetRoute("GET /api/status HTTP/1.1", "API״̬����")
        testGetRoute("GET /api/send-message HTTP/1.1", "API������Ϣ����")
        testGetRoute("GET /favicon.ico HTTP/1.1", "favicon����")
        
        // ����POST����·��
        testPostRoute("POST /api/send-message HTTP/1.1", "POST������Ϣ����")
        testPostRoute("POST /api/status HTTP/1.1", "POST״̬����")
        
        Log.d(TAG, "=== ·��ƥ���߼�������� ===")
    }
    
    /**
     * ����GET·��ƥ��
     */
    private fun testGetRoute(requestLine: String, description: String) {
        Log.d(TAG, "����GET·��: $description")
        Log.d(TAG, "������: '$requestLine'")
        
        val startsWithGetSpace = requestLine.startsWith("GET / ")
        val startsWithGet = requestLine.startsWith("GET /")
        val startsWithGetApi = requestLine.startsWith("GET /api/")
        
        Log.d(TAG, "  startsWith 'GET / ': $startsWithGetSpace")
        Log.d(TAG, "  startsWith 'GET /': $startsWithGet")
        Log.d(TAG, "  startsWith 'GET /api/': $startsWithGetApi")
        
        val shouldServeHtml = startsWithGetSpace || (startsWithGet && !startsWithGetApi)
        val shouldServeStatus = requestLine.startsWith("GET /api/status")
        
        Log.d(TAG, "  Ӧ�÷���HTML: $shouldServeHtml")
        Log.d(TAG, "  Ӧ�÷���״̬: $shouldServeStatus")
        
        when {
            shouldServeHtml -> Log.d(TAG, "  ? ƥ��HTMLҳ��·��")
            shouldServeStatus -> Log.d(TAG, "  ? ƥ��״̬API·��")
            else -> Log.d(TAG, "  ? ��ƥ���κ�·��")
        }
        
        Log.d(TAG, "")
    }
    
    /**
     * ����POST·��ƥ��
     */
    private fun testPostRoute(requestLine: String, description: String) {
        Log.d(TAG, "����POST·��: $description")
        Log.d(TAG, "������: '$requestLine'")
        
        val startsWithPostApiSendMessage = requestLine.startsWith("POST /api/send-message")
        
        Log.d(TAG, "  startsWith 'POST /api/send-message': $startsWithPostApiSendMessage")
        
        if (startsWithPostApiSendMessage) {
            Log.d(TAG, "  ? ƥ�䷢����ϢAPI·��")
        } else {
            Log.d(TAG, "  ? ��ƥ���κ�POST·��")
        }
        
        Log.d(TAG, "")
    }
    
    /**
     * �������в���
     */
    fun runAllTests() {
        Log.d(TAG, "��ʼ����·�ɲ���...")
        
        try {
            testRouteMatching()
            Log.d(TAG, "����·�ɲ�����ɣ�")
        } catch (e: Exception) {
            Log.e(TAG, "·�ɲ��Թ����з�������: ${e.message}", e)
        }
    }
}

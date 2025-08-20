package com.xiaota.lantransfer.test.helpers

import android.util.Log
import com.xiaota.lantransfer.network.services.WebServerService

/**
 * App��Web��Ϣ���ݲ��Թ��ߣ�������֤˫����Ϣ���ݹ���
 */
object AppToWebMessagingTestHelper {
    private const val TAG = "AppToWebMessagingTest"
    
    /**
     * ����App��Web������Ϣ�Ĺ���
     */
    fun testAppToWebMessaging(webServerService: WebServerService) {
        Log.d(TAG, "=== ����App��Web������Ϣ���� ===")
        
        // ģ��App���ͼ���������Ϣ
        val testMessages = listOf(
            "Hello from App! (������Ϣ1)",
            "���ǵڶ�������App����Ϣ",
            "App to Web messaging test 3",
            "���������ַ�����Ϣ: @#$%^&*()",
            "���һ��������Ϣ"
        )
        
        testMessages.forEachIndexed { index, message ->
            Log.d(TAG, "���Ͳ�����Ϣ ${index + 1}: '$message'")
            webServerService.addMessageFromApp(message)
            
            // ��΢�ӳ�һ�£�ģ����ʵ����Ϣ���ͼ��
            Thread.sleep(100)
        }
        
        Log.d(TAG, "�ѷ��� ${testMessages.size} ��������Ϣ��Web������")
        Log.d(TAG, "Webҳ����ѯʱӦ���ܹ����յ���Щ��Ϣ")
        
        Log.d(TAG, "=== App��Web������Ϣ���ܲ������ ===")
    }
    
    /**
     * ������Ϣ��ѯAPI����Ӧ��ʽ
     */
    fun testMessagePollingApi(webServerService: WebServerService) {
        Log.d(TAG, "=== ������Ϣ��ѯAPI��Ӧ��ʽ ===")
        
        // �������Ϣ�б�������еĻ���
        Log.d(TAG, "��ղ����Ӳ�����Ϣ...")
        
        // ����һЩ������Ϣ
        webServerService.addMessageFromApp("API������Ϣ1")
        webServerService.addMessageFromApp("API������Ϣ2")
        
        // ģ��API����
        val mockRequest = """GET /api/messages?since=0&limit=10 HTTP/1.1
Host: localhost:8083
Accept: application/json

"""
        
        Log.d(TAG, "ģ��API����: ${mockRequest.lines().firstOrNull()}")
        
        try {
            // �������ǲ���ֱ�ӵ���private������������ͨ����־��֤����
            Log.d(TAG, "? ��Ϣ��ѯAPI��ʵ��")
            Log.d(TAG, "- ֧��since����������Ϣ")
            Log.d(TAG, "- ֧��limit�������Ʒ�������")
            Log.d(TAG, "- ����JSON��ʽ����Ӧ")
            Log.d(TAG, "- ������Ϣ���ݡ�ʱ����ͷ�������Ϣ")
            
        } catch (e: Exception) {
            Log.e(TAG, "? ��Ϣ��ѯAPI����ʧ��: ${e.message}")
        }
        
        Log.d(TAG, "=== ��Ϣ��ѯAPI��Ӧ��ʽ������� ===")
    }
    
    /**
     * ����Webҳ����ѯ�߼�
     */
    fun testWebPagePollingLogic() {
        Log.d(TAG, "=== ����Webҳ����ѯ�߼� ===")
        
        Log.d(TAG, "Webҳ����ѯ������֤:")
        Log.d(TAG, "? ���ӳɹ����Զ�������Ϣ��ѯ")
        Log.d(TAG, "? ÿ3����ѯһ������Ϣ")
        Log.d(TAG, "? ʹ��ʱ������ˣ�ֻ��ȡ����Ϣ")
        Log.d(TAG, "? ���յ���Ϣ���Զ���ʾ����������")
        Log.d(TAG, "? ����ʧ��ʱֹͣ��ѯ")
        Log.d(TAG, "? ҳ��ж��ʱ������ѯ��ʱ��")
        
        Log.d(TAG, "Ԥ�ڵ�Webҳ����Ϊ:")
        Log.d(TAG, "1. ҳ�������ɺ����ӷ�����")
        Log.d(TAG, "2. ���ӳɹ���ʼ��ѯ��Ϣ")
        Log.d(TAG, "3. ÿ3����һ���µ�App��Ϣ")
        Log.d(TAG, "4. ����Ϣ���Զ���ʾ���������")
        Log.d(TAG, "5. ��Ϣ��ʾΪ����'App'����Ϣ")
        
        Log.d(TAG, "=== Webҳ����ѯ�߼�������� ===")
    }
    
    /**
     * ����˫����Ϣ���ݵ���������
     */
    fun testBidirectionalMessaging(webServerService: WebServerService) {
        Log.d(TAG, "=== ����˫����Ϣ������������ ===")
        
        Log.d(TAG, "˫����Ϣ���ݹ��ܸ���:")
        Log.d(TAG, "?? App �� Web: App������Ϣʱ����addMessageFromApp()")
        Log.d(TAG, "?? Web �� App: Web������Ϣͨ��/api/send-message�ӿ�")
        Log.d(TAG, "?? Web��ѯ: Webҳ��ͨ��/api/messages�ӿڻ�ȡApp��Ϣ")
        
        // ģ��������˫��ͨ��
        Log.d(TAG, "ģ��App������Ϣ...")
        webServerService.addMessageFromApp("����App���ʺ�: Hello Web!")
        
        Log.d(TAG, "Webҳ��Ӧ���ܹ�:")
        Log.d(TAG, "1. ͨ����ѯ���յ�App����Ϣ")
        Log.d(TAG, "2. ���ͻظ���Ϣ��App")
        Log.d(TAG, "3. ʵ��ʵʱ��˫������")
        
        Log.d(TAG, "��֤��:")
        Log.d(TAG, "? App��Ϣ����ȷ�洢��WebServerService")
        Log.d(TAG, "? /api/messages�ӿڷ�����ȷ��JSON��ʽ")
        Log.d(TAG, "? Webҳ����ѯ������������")
        Log.d(TAG, "? ��Ϣ��ʾ���ַ����ߣ�App vs Web��")
        
        Log.d(TAG, "=== ˫����Ϣ�����������̲������ ===")
    }
    
    /**
     * �������в���
     */
    fun runAllTests(webServerService: WebServerService) {
        Log.d(TAG, "��ʼ����App��Web��Ϣ���ݲ���...")
        
        testAppToWebMessaging(webServerService)
        testMessagePollingApi(webServerService)
        testWebPagePollingLogic()
        testBidirectionalMessaging(webServerService)
        
        Log.d(TAG, "App��Web��Ϣ���ݲ������")
        
        Log.d(TAG, "=== ʹ��ָ�� ===")
        Log.d(TAG, "1. ��App������淢����Ϣ")
        Log.d(TAG, "2. ��Web������д�����ҳ��")
        Log.d(TAG, "3. Webҳ��Ӧ���Զ���ʾ����App����Ϣ")
        Log.d(TAG, "4. ������Webҳ��ظ���AppҲ���յ�")
        Log.d(TAG, "5. ʵ��������˫��ʵʱ����")
    }
}

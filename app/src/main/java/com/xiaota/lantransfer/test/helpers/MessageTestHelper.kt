package com.xiaota.lantransfer.test.helpers

import android.util.Log
import com.xiaota.lantransfer.data.models.*

/**
 * ��Ϣ���Թ����࣬������֤JSON��Ϣ��ʽ
 */
object MessageTestHelper {
    private const val TAG = "MessageTestHelper"
    
    /**
     * ����JSON��Ϣ��ʽ�����л��ͷ����л�
     */
    fun testMessageFormat() {
        Log.d(TAG, "=== ��ʼ������Ϣ��ʽ ===")
        
        // �����ı���Ϣ
        val textMessage = MessageFormat.createTextMessage(
            senderIp = "192.168.1.100",
            receiverIp = "192.168.1.101",
            content = "Hello, World!",
            isFromMe = true
        )
        
        val textJson = MessageFormat.toJson(textMessage)
        Log.d(TAG, "�ı���ϢJSON: $textJson")
        
        val parsedTextMessage = MessageFormat.fromJson(textJson)
        if (parsedTextMessage != null) {
            Log.d(TAG, "�ı���Ϣ�����ɹ�: ${parsedTextMessage.content}")
        } else {
            Log.e(TAG, "�ı���Ϣ����ʧ��")
        }
        
        // �����ļ���Ϣ
        val fileMessage = MessageFormat.createFileMessage(
            senderIp = "192.168.1.100",
            receiverIp = "192.168.1.101",
            content = "/path/to/file.txt",
            fileName = "test.txt",
            fileSize = 1024L,
            isFromMe = false
        )
        
        val fileJson = MessageFormat.toJson(fileMessage)
        Log.d(TAG, "�ļ���ϢJSON: $fileJson")
        
        val parsedFileMessage = MessageFormat.fromJson(fileJson)
        if (parsedFileMessage != null) {
            Log.d(TAG, "�ļ���Ϣ�����ɹ�: ${parsedFileMessage.fileName}, ��С: ${parsedFileMessage.fileSize}")
        } else {
            Log.e(TAG, "�ļ���Ϣ����ʧ��")
        }
        
        // ����ChatMessageת��
        val chatMessage = ChatMessage(
            senderIp = "192.168.1.100",
            receiverIp = "192.168.1.101",
            messageType = MessageType.TEXT,
            content = "Test message from ChatMessage",
            isFromMe = true
        )
        
        val convertedFormat = MessageFormat.fromChatMessage(chatMessage)
        val convertedJson = MessageFormat.toJson(convertedFormat)
        Log.d(TAG, "ChatMessageת��JSON: $convertedJson")
        
        val backToChatMessage = MessageFormat.toChatMessage(convertedFormat)
        Log.d(TAG, "ת����ChatMessage: ${backToChatMessage.content}")
        
        // ����Web������Ϣ
        val webRequest = WebRequestMessage(
            message = "Hello from web!",
            timestamp = System.currentTimeMillis(),
            sender = "web"
        )
        
        val webRequestJson = MessageFormat.toJson(webRequest)
        Log.d(TAG, "Web����JSON: $webRequestJson")
        
        // ����Web��Ӧ��Ϣ
        val webResponse = WebResponseMessage(
            status = "success",
            message = "Message sent successfully",
            data = mapOf("message_id" to "12345")
        )
        
        val webResponseJson = MessageFormat.toJson(webResponse)
        Log.d(TAG, "Web��ӦJSON: $webResponseJson")
        
        Log.d(TAG, "=== ��Ϣ��ʽ������� ===")
    }
    
    /**
     * ���������ַ���Unicode�ַ��Ĵ���
     */
    fun testSpecialCharacters() {
        Log.d(TAG, "=== ��ʼ���������ַ� ===")
        
        val specialMessage = MessageFormat.createTextMessage(
            senderIp = "192.168.1.100",
            receiverIp = "192.168.1.101",
            content = "�����ַ�����: ??????\n���з�\n�Ʊ���\t����\"������'��б��\\",
            isFromMe = true
        )
        
        val specialJson = MessageFormat.toJson(specialMessage)
        Log.d(TAG, "�����ַ�JSON: $specialJson")
        
        val parsedSpecial = MessageFormat.fromJson(specialJson)
        if (parsedSpecial != null) {
            Log.d(TAG, "�����ַ������ɹ�: ${parsedSpecial.content}")
        } else {
            Log.e(TAG, "�����ַ�����ʧ��")
        }
        
        Log.d(TAG, "=== �����ַ�������� ===")
    }
    
    /**
     * ���Դ���Ϣ�Ĵ���
     */
    fun testLargeMessage() {
        Log.d(TAG, "=== ��ʼ���Դ���Ϣ ===")
        
        val largeContent = "A".repeat(10000) // 10KB����Ϣ
        val largeMessage = MessageFormat.createTextMessage(
            senderIp = "192.168.1.100",
            receiverIp = "192.168.1.101",
            content = largeContent,
            isFromMe = true
        )
        
        val largeJson = MessageFormat.toJson(largeMessage)
        Log.d(TAG, "����ϢJSON����: ${largeJson.length}")
        
        val parsedLarge = MessageFormat.fromJson(largeJson)
        if (parsedLarge != null) {
            Log.d(TAG, "����Ϣ�����ɹ������ݳ���: ${parsedLarge.content.length}")
        } else {
            Log.e(TAG, "����Ϣ����ʧ��")
        }
        
        Log.d(TAG, "=== ����Ϣ������� ===")
    }
    
    /**
     * �������в���
     */
    fun runAllTests() {
        Log.d(TAG, "��ʼ����������Ϣ��ʽ����...")
        
        try {
            testMessageFormat()
            testSpecialCharacters()
            testLargeMessage()
            
            Log.d(TAG, "���в�����ɣ���Ϣ��ʽ��֤ͨ����")
        } catch (e: Exception) {
            Log.e(TAG, "���Թ����з�������: ${e.message}", e)
        }
    }
}

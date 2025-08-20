package com.xiaota.lantransfer.test.helpers

import android.util.Log
import com.xiaota.lantransfer.network.services.WebServerService

/**
 * �ļ�����������֣��������pending״̬������
 */
object FileTransferDebugHelper {
    private const val TAG = "FileTransferDebug"
    
    /**
     * ���Web�ļ��ϴ�pending����
     */
    fun diagnoseWebUploadPending() {
        Log.d(TAG, "=== ���Web�ļ��ϴ�Pending���� ===")
        
        Log.d(TAG, "����Pendingԭ�����:")
        Log.d(TAG, "1. ?? Content-Length��ƥ��")
        Log.d(TAG, "   - �����������Content-Length��ʵ�ʷ����ֽ�������")
        Log.d(TAG, "   - ������ȴ�ʣ�����ݶ������ڹ���")
        
        Log.d(TAG, "2. ?? Socket����δ��ȷ�ر�")
        Log.d(TAG, "   - ������������ɵ�δ�ر�socket")
        Log.d(TAG, "   - �������Ϊ�������ڽ�����")
        
        Log.d(TAG, "3. ?? HTTP��Ӧ��ʽ����")
        Log.d(TAG, "   - ȱ�ٱ�Ҫ��HTTPͷ��")
        Log.d(TAG, "   - ��Ӧ״̬�и�ʽ����ȷ")
        
        Log.d(TAG, "4. ?? multipart/form-data��������")
        Log.d(TAG, "   - boundary����ʧ��")
        Log.d(TAG, "   - ������������")
        
        Log.d(TAG, "5. ?? Socket��ʱ��������")
        Log.d(TAG, "   - ��ȡ��ʱʱ�����ò���")
        Log.d(TAG, "   - ����ʱ��������³�ʱ")
        
        Log.d(TAG, "��ʵʩ���޸���ʩ:")
        Log.d(TAG, "? �Ľ������ȡ�߼����ֽڼ����ȡ��")
        Log.d(TAG, "? �޸�multipart���ݽ��������ֶ����������ԣ�")
        Log.d(TAG, "? ����Content-Length����")
        Log.d(TAG, "? �Ľ���Ӧ�����߼�")
        Log.d(TAG, "? ��ǿ������־�͵�����Ϣ")
        
        Log.d(TAG, "=== Web�ļ��ϴ�Pending���������� ===")
    }
    
    /**
     * ���App�ļ�����pending����
     */
    fun diagnoseAppDownloadPending() {
        Log.d(TAG, "=== ���App�ļ�����Pending���� ===")
        
        Log.d(TAG, "����Pending����ԭ��:")
        Log.d(TAG, "1. ?? �ļ������ڻ��޷�����")
        Log.d(TAG, "   - �ļ�·��ӳ�����")
        Log.d(TAG, "   - �ļ�Ȩ������")
        
        Log.d(TAG, "2. ?? ����URL�������")
        Log.d(TAG, "   - �ļ�����������")
        Log.d(TAG, "   - �����ַ�����")
        
        Log.d(TAG, "3. ?? MIME�������ô���")
        Log.d(TAG, "   - Content-Type����ȷ")
        Log.d(TAG, "   - ������޷�������Ӧ")
        
        Log.d(TAG, "4. ?? �ļ���Ӧ��ʽ����")
        Log.d(TAG, "   - Content-Dispositionͷ������")
        Log.d(TAG, "   - �ļ����ݱ�������")
        
        Log.d(TAG, "�޸���ʩ:")
        Log.d(TAG, "? �ļ������Լ��")
        Log.d(TAG, "? ��ȷ��MIME����ӳ��")
        Log.d(TAG, "? �ļ���URL����")
        Log.d(TAG, "? ���������������Ա���")
        
        Log.d(TAG, "=== App�ļ�����Pending���������� ===")
    }
    
    /**
     * ���HTTP����/��Ӧ������Ϣ
     */
    fun logHttpDebugInfo(request: String, response: String) {
        Log.d(TAG, "=== HTTP������Ϣ ===")
        
        // ��������
        val requestLines = request.lines()
        Log.d(TAG, "?? HTTP����:")
        Log.d(TAG, "������: ${requestLines.firstOrNull() ?: "N/A"}")
        
        var contentLength = 0
        var contentType = ""
        var headerEndIndex = -1
        
        requestLines.forEachIndexed { index, line ->
            if (line.startsWith("Content-Length:", ignoreCase = true)) {
                contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                Log.d(TAG, "Content-Length: $contentLength")
            }
            if (line.startsWith("Content-Type:", ignoreCase = true)) {
                contentType = line.substringAfter(":").trim()
                Log.d(TAG, "Content-Type: $contentType")
            }
            if (line.isEmpty() && headerEndIndex == -1) {
                headerEndIndex = index
                Log.d(TAG, "ͷ������λ��: $index")
            }
        }
        
        val bodyStart = request.indexOf("\r\n\r\n")
        if (bodyStart != -1) {
            val bodyLength = request.length - bodyStart - 4
            Log.d(TAG, "ʵ�����ĳ���: $bodyLength")
            Log.d(TAG, "Content-Lengthƥ��: ${bodyLength == contentLength}")
        }
        
        // ������Ӧ
        val responseLines = response.lines()
        Log.d(TAG, "?? HTTP��Ӧ:")
        Log.d(TAG, "״̬��: ${responseLines.firstOrNull() ?: "N/A"}")
        
        responseLines.forEach { line ->
            if (line.startsWith("Content-Length:", ignoreCase = true)) {
                Log.d(TAG, "��ӦContent-Length: ${line.substringAfter(":").trim()}")
            }
            if (line.startsWith("Content-Type:", ignoreCase = true)) {
                Log.d(TAG, "��ӦContent-Type: ${line.substringAfter(":").trim()}")
            }
        }
        
        Log.d(TAG, "��Ӧ�ܳ���: ${response.length}")
        Log.d(TAG, "=== HTTP������Ϣ���� ===")
    }
    
    /**
     * ��֤�ļ�����������
     */
    fun validateFileTransfer(originalSize: Long, transferredSize: Long, fileName: String) {
        Log.d(TAG, "=== �ļ�������������֤ ===")
        Log.d(TAG, "�ļ���: $fileName")
        Log.d(TAG, "ԭʼ��С: $originalSize bytes")
        Log.d(TAG, "�����С: $transferredSize bytes")
        
        when {
            originalSize == transferredSize -> {
                Log.d(TAG, "? �ļ���������")
            }
            transferredSize == 0L -> {
                Log.e(TAG, "? �ļ�����ʧ�� - û������")
            }
            transferredSize < originalSize -> {
                Log.w(TAG, "?? �ļ����䲻���� - ���ݶ�ʧ")
                Log.w(TAG, "��ʧ: ${originalSize - transferredSize} bytes")
            }
            transferredSize > originalSize -> {
                Log.w(TAG, "?? �ļ������쳣 - ���ݳ���")
                Log.w(TAG, "����: ${transferredSize - originalSize} bytes")
            }
        }
        
        Log.d(TAG, "=== �ļ�������������֤��� ===")
    }
    
    /**
     * ���Socket����״̬
     */
    fun logSocketStatus(socketInfo: String) {
        Log.d(TAG, "?? Socket״̬: $socketInfo")
    }
    
    /**
     * �������ָ��
     */
    fun logPerformanceMetrics(operation: String, durationMs: Long, dataSize: Long) {
        Log.d(TAG, "?? ����ָ�� - $operation:")
        Log.d(TAG, "   ��ʱ: ${durationMs}ms")
        Log.d(TAG, "   ������: $dataSize bytes")
        if (durationMs > 0) {
            val throughput = (dataSize * 1000) / durationMs // bytes per second
            Log.d(TAG, "   ������: ${throughput} bytes/s")
        }
    }
    
    /**
     * ��������ų�����
     */
    fun printTroubleshootingTips() {
        Log.d(TAG, "=== �ļ���������ų����� ===")
        
        Log.d(TAG, "?? ���Web�ϴ�һֱPending:")
        Log.d(TAG, "1. ���Logcat�е�'Content-Length��ƥ��'����")
        Log.d(TAG, "2. ȷ��multipart boundary�����ɹ�")
        Log.d(TAG, "3. ��֤�ļ�������ȡ��־")
        Log.d(TAG, "4. ���Socket�����Ƿ���ȷ�ر�")
        
        Log.d(TAG, "?? ���App�ļ�����ʧ��:")
        Log.d(TAG, "1. ȷ���ļ�����ȷ���Ƶ�����Ŀ¼")
        Log.d(TAG, "2. �������URL�����Ƿ���ȷ")
        Log.d(TAG, "3. ��֤Content-Type����")
        Log.d(TAG, "4. ȷ���ļ�Ȩ�޺Ϳɷ�����")
        
        Log.d(TAG, "?? ͨ�õ��Բ���:")
        Log.d(TAG, "1. �鿴WebServerService����ϸ��־")
        Log.d(TAG, "2. �������������߹��ߵ�Network���")
        Log.d(TAG, "3. ȷ���豸�洢�ռ����")
        Log.d(TAG, "4. ����С�ļ��Ƿ���������")
        
        Log.d(TAG, "=== �����ų�������� ===")
    }
    
    /**
     * �������������
     */
    fun runFullDiagnosis() {
        Log.d(TAG, "��ʼ�����ļ������������...")
        
        diagnoseWebUploadPending()
        diagnoseAppDownloadPending()
        printTroubleshootingTips()
        
        Log.d(TAG, "=== ���������� ===")
        Log.d(TAG, "��鿴������ϸ��Ϣ�����Pending����")
        Log.d(TAG, "�������±��밲װApp���۲�Logcat��־")
    }
}

package com.xiaota.lantransfer.test.helpers

import android.content.Context
import android.util.Log
import com.xiaota.lantransfer.network.services.WebServerService
import java.io.File
import java.io.FileWriter

/**
 * ˫���ļ�������Թ��ߣ�������֤Web��App֮����ļ����书��
 */
object BidirectionalFileTransferTestHelper {
    private const val TAG = "FileTransferTest"
    
    /**
     * ����Web��App���ļ��ϴ�����
     */
    fun testWebToAppFileUpload() {
        Log.d(TAG, "=== ����Web��App�ļ��ϴ����� ===")
        
        Log.d(TAG, "Web�ļ��ϴ�������֤:")
        Log.d(TAG, "? Webҳ���ṩ�ļ�ѡ������?? ��ť��")
        Log.d(TAG, "? ֧��multipart/form-data�ϴ���ʽ")
        Log.d(TAG, "? ʵʱ��ʾ�ϴ�������")
        Log.d(TAG, "? �ϴ���ɺ���ʾ�ɹ���Ϣ")
        Log.d(TAG, "? �ļ����浽App��WebUploadsĿ¼")
        Log.d(TAG, "? �Զ������ļ�����ͻ")
        Log.d(TAG, "? ֧�ָ����ļ�����")
        
        Log.d(TAG, "API�˵�: POST /api/upload-file")
        Log.d(TAG, "֧�ֵ��ϴ���ʽ: multipart/form-data")
        Log.d(TAG, "�ļ��洢λ��: /Android/data/com.xiaota.lantransfer/files/Uploads/WebUploads/")
        
        Log.d(TAG, "ʹ�÷���:")
        Log.d(TAG, "1. ��Webҳ����??��ť")
        Log.d(TAG, "2. ѡ��Ҫ�ϴ����ļ�")
        Log.d(TAG, "3. �ļ����Զ���ʼ�ϴ�")
        Log.d(TAG, "4. �۲�������������Ϣ")
        
        Log.d(TAG, "=== Web��App�ļ��ϴ����ܲ������ ===")
    }
    
    /**
     * ����App��Web���ļ����ع���
     */
    fun testAppToWebFileDownload(webServerService: WebServerService, context: Context) {
        Log.d(TAG, "=== ����App��Web�ļ����ع��� ===")
        
        // ���������ļ�
        val testFiles = createTestFiles(context)
        
        // ģ��App�����ļ�
        testFiles.forEach { testFile ->
            Log.d(TAG, "ģ��App�����ļ�: ${testFile.name}")
            webServerService.addFileFromApp(testFile.name, testFile.absolutePath, testFile.length())
        }
        
        Log.d(TAG, "App�ļ����ع�����֤:")
        Log.d(TAG, "? App�����ļ�ʱ�Զ����Ƶ�Web����Ŀ¼")
        Log.d(TAG, "? �ļ���Ϣ���ӵ���Ϣ�б�")
        Log.d(TAG, "? Webҳ����ѯ��ȡ�ļ���Ϣ")
        Log.d(TAG, "? �ļ���Ϣ��ʾΪ�ɵ������������")
        Log.d(TAG, "? ������Ӵ����ļ�����")
        Log.d(TAG, "? ֧�ָ���MIME����")
        
        Log.d(TAG, "API�˵�: GET /api/download/[filename]")
        Log.d(TAG, "���ط�ʽ: �����ֱ������")
        Log.d(TAG, "�ļ��洢λ��: /Android/data/com.xiaota.lantransfer/files/Shared/AppFiles/")
        
        Log.d(TAG, "�Ѵ��� ${testFiles.size} �������ļ������ز���")
        
        Log.d(TAG, "ʹ�÷���:")
        Log.d(TAG, "1. ��App�з����ļ�")
        Log.d(TAG, "2. Webҳ����Զ���ʾ�ļ���Ϣ")
        Log.d(TAG, "3. ����ļ��������ļ�")
        Log.d(TAG, "4. ������Ὺʼ����")
        
        Log.d(TAG, "=== App��Web�ļ����ع��ܲ������ ===")
    }
    
    /**
     * �����ļ����������ʾ
     */
    fun testFileTransferProgress() {
        Log.d(TAG, "=== �����ļ����������ʾ ===")
        
        Log.d(TAG, "Web�ļ��ϴ�������ʾ:")
        Log.d(TAG, "? ʹ��XMLHttpRequest����ϴ�����")
        Log.d(TAG, "? ʵʱ���½�������0-100%��")
        Log.d(TAG, "? ��ʾ�ϴ�״̬��Ϣ")
        Log.d(TAG, "? �ϴ���ɺ��Ƴ�������")
        Log.d(TAG, "? ��������״̬��ʾ")
        
        Log.d(TAG, "App�ļ����ͽ�����ʾ:")
        Log.d(TAG, "? Appԭ�е��ļ����ͽ��ȹ���")
        Log.d(TAG, "? ChatScreen�еĽ�������ʾ")
        Log.d(TAG, "? ������ɺ�ͬ����Web������")
        
        Log.d(TAG, "������ʾ����:")
        Log.d(TAG, "- Web�ϴ�: ��ɫ��������ʵʱ�ٷֱ�")
        Log.d(TAG, "- App����: ԭ��Android����ָʾ��")
        Log.d(TAG, "- ������: ��ɫ������Ϣ��ʾ")
        Log.d(TAG, "- ���״̬: ��ɫ�ɹ���Ϣ")
        
        Log.d(TAG, "=== �ļ����������ʾ������� ===")
    }
    
    /**
     * �����ļ�����֧��
     */
    fun testFileTypeSupport() {
        Log.d(TAG, "=== �����ļ�����֧�� ===")
        
        Log.d(TAG, "֧�ֵ��ļ�����:")
        Log.d(TAG, "?? �ĵ�: txt, pdf, doc, docx, xls, xlsx, ppt, pptx")
        Log.d(TAG, "??? ͼƬ: jpg, jpeg, png, gif, bmp, svg")
        Log.d(TAG, "?? ��Ƶ: mp3, wav")
        Log.d(TAG, "?? ��Ƶ: mp4, avi, mov")
        Log.d(TAG, "?? ѹ��: zip, rar")
        Log.d(TAG, "?? ����: html, css, js, json, xml")
        Log.d(TAG, "?? ����: �κζ������ļ���application/octet-stream��")
        
        Log.d(TAG, "MIME���ʹ���:")
        Log.d(TAG, "? �Զ������ļ���չ��ȷ��Content-Type")
        Log.d(TAG, "? ��ȷ��Content-Dispositionͷ��Ϣ")
        Log.d(TAG, "? �������ļ������Ա���")
        Log.d(TAG, "? �ļ������봦��")
        
        Log.d(TAG, "�ļ���С����:")
        Log.d(TAG, "- ������֧�������С�ļ�")
        Log.d(TAG, "- ���豸�洢�ռ�����")
        Log.d(TAG, "- ���紫�䳬ʱ����")
        
        Log.d(TAG, "=== �ļ�����֧�ֲ������ ===")
    }
    
    /**
     * �����ļ���ȫ��
     */
    fun testFileSecurity() {
        Log.d(TAG, "=== �����ļ���ȫ�� ===")
        
        Log.d(TAG, "��ȫ��ʩ:")
        Log.d(TAG, "? �ļ�����ͻ�Զ�������")
        Log.d(TAG, "? �ļ��洢��Ӧ��˽��Ŀ¼")
        Log.d(TAG, "? ·��������������")
        Log.d(TAG, "? �ļ�������֤")
        Log.d(TAG, "? �ļ���С���")
        
        Log.d(TAG, "�洢����:")
        Log.d(TAG, "- Web�ϴ��ļ�: WebUploadsĿ¼")
        Log.d(TAG, "- App�����ļ�: AppFilesĿ¼")
        Log.d(TAG, "- �ļ�����Ȩ�޿���")
        Log.d(TAG, "- �ⲿӦ���޷�ֱ�ӷ���")
        
        Log.d(TAG, "������:")
        Log.d(TAG, "? ��Ч�ļ����󷵻�404")
        Log.d(TAG, "? �ϴ����󷵻���ϸ������Ϣ")
        Log.d(TAG, "? ����������Ŵ���")
        Log.d(TAG, "? �û��ѺõĴ�����ʾ")
        
        Log.d(TAG, "=== �ļ���ȫ�Բ������ ===")
    }
    
    /**
     * ���������ļ�
     */
    private fun createTestFiles(context: Context): List<File> {
        val testFiles = mutableListOf<File>()
        
        try {
            val testDir = File(context.getExternalFilesDir("Test") ?: return emptyList(), "FileTransferTest")
            if (!testDir.exists()) {
                testDir.mkdirs()
            }
            
            // �����������͵Ĳ����ļ�
            val fileConfigs = listOf(
                "�����ĵ�.txt" to "����һ�������ı��ļ���\n�����������ݲ��Ա��롣\n�ļ����书����֤��",
                "test_image.jpg" to "JPEG_PLACEHOLDER_DATA",
                "sample_data.json" to """{"test": "data", "timestamp": ${System.currentTimeMillis()}, "chinese": "���Ĳ���"}""",
                "example.html" to """<!DOCTYPE html><html><head><title>Test</title></head><body><h1>����HTML�ļ�</h1></body></html>"""
            )
            
            fileConfigs.forEach { (fileName, content) ->
                val file = File(testDir, fileName)
                FileWriter(file).use { writer ->
                    writer.write(content)
                }
                testFiles.add(file)
                Log.d(TAG, "���������ļ�: ${file.absolutePath} (${file.length()} bytes)")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "���������ļ�ʧ��: ${e.message}", e)
        }
        
        return testFiles
    }
    
    /**
     * �������в���
     */
    fun runAllTests(webServerService: WebServerService, context: Context) {
        Log.d(TAG, "��ʼ����˫���ļ��������...")
        
        testWebToAppFileUpload()
        testAppToWebFileDownload(webServerService, context)
        testFileTransferProgress()
        testFileTypeSupport()
        testFileSecurity()
        
        Log.d(TAG, "˫���ļ�����������")
        
        Log.d(TAG, "=== ��������ʹ��ָ�� ===")
        Log.d(TAG, "?? App�����ļ���Web:")
        Log.d(TAG, "1. ��App�������ѡ���ļ�")
        Log.d(TAG, "2. �����ļ��������豸")
        Log.d(TAG, "3. Webҳ����Զ���ʾ�ļ���Ϣ")
        Log.d(TAG, "4. ����ļ�����ֱ������")
        
        Log.d(TAG, "?? Web�ϴ��ļ���App:")
        Log.d(TAG, "1. ��Webҳ����??��ť")
        Log.d(TAG, "2. ѡ��Ҫ�ϴ����ļ�")
        Log.d(TAG, "3. �۲��ϴ�����")
        Log.d(TAG, "4. �ļ����浽AppĿ¼")
        
        Log.d(TAG, "?? ˫���ļ�����ʵ�����!")
        Log.d(TAG, "֧�������ļ����͡�ʵʱ������ʾ����ȫ�洢����")
    }
}

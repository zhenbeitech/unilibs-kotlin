package tech.zhenbei.unilibs.common.util.file

import org.springframework.web.multipart.MultipartFile
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * MultipartFileToFileUtils - Spring MultipartFile转换工具类
 * 
 * 提供MultipartFile与File之间的转换功能
 * 
 * 迁移标识的问题：
 * 1. 原代码中的异常处理不够完善，直接printStackTrace()不够专业
 * 2. 资源管理可以使用Kotlin的use函数优化
 * 3. 缓冲区大小硬编码，建议可配置
 * 4. 临时文件创建可能存在安全问题，建议使用系统临时目录
 * 5. 方法名delteTempFile有拼写错误
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object MultipartFileToFileUtils {

    private const val DEFAULT_BUFFER_SIZE = 8192

    /**
     * MultipartFile转换为File
     * 
     * 问题：原代码直接使用原文件名创建File，可能存在安全风险
     */
    @JvmStatic
    @Throws(Exception::class)
    fun multipartFileToFile(file: MultipartFile): File? {
        if (file.isEmpty || file.size <= 0) {
            return null
        }

        val originalFilename = file.originalFilename
        if (originalFilename.isNullOrBlank()) {
            throw IllegalArgumentException("文件名不能为空")
        }

        return try {
            // 使用系统临时目录创建临时文件，更安全
            val tempFile = File.createTempFile("upload_", "_${originalFilename}")

            file.inputStream.use { inputStream ->
                inputStreamToFile(inputStream, tempFile)
            }

            tempFile
        } catch (e: IOException) {
            throw Exception("MultipartFile转换失败: ${e.message}", e)
        }
    }

    /**
     * MultipartFile转换为指定路径的File
     */
    @JvmStatic
    @Throws(Exception::class)
    fun multipartFileToFile(file: MultipartFile, targetPath: String): File? {
        if (file.isEmpty || file.size <= 0) {
            return null
        }

        val targetFile = File(targetPath)

        // 确保父目录存在
        val parentDir = targetFile.parentFile
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs()
        }

        return try {
            file.inputStream.use { inputStream ->
                inputStreamToFile(inputStream, targetFile)
            }
            targetFile
        } catch (e: IOException) {
            throw Exception("MultipartFile转换失败: ${e.message}", e)
        }
    }

    /**
     * 将输入流写入文件
     */
    private fun inputStreamToFile(inputStream: InputStream, file: File) {
        try {
            FileOutputStream(file).use { outputStream ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var bytesRead: Int

                while (inputStream.read(buffer, 0, DEFAULT_BUFFER_SIZE).also { bytesRead = it } != -1) {
                    outputStream.write(buffer, 0, bytesRead)
                }

                outputStream.flush()
            }
        } catch (e: IOException) {
            throw RuntimeException("写入文件失败: ${e.message}", e)
        }
    }

    /**
     * 删除临时文件（修正拼写错误）
     */
    @JvmStatic
    fun deleteTempFile(file: File?) {
        if (file?.exists() == true) {
            try {
                if (!file.delete()) {
                    println("警告：无法删除临时文件 ${file.absolutePath}")
                    // 标记为在JVM退出时删除
                    file.deleteOnExit()
                }
            } catch (e: SecurityException) {
                println("删除临时文件失败: ${e.message}")
            }
        }
    }

    /**
     * 保持向后兼容的方法名（已过时）
     */
    @JvmStatic
    @Deprecated("方法名拼写错误，请使用deleteTempFile", ReplaceWith("deleteTempFile(file)"))
    fun delteTempFile(file: File?) {
        deleteTempFile(file)
    }

    /**
     * 获取MultipartFile的扩展名
     */
    @JvmStatic
    fun getFileExtension(file: MultipartFile): String? {
        val originalFilename = file.originalFilename
        return if (originalFilename.isNullOrBlank()) {
            null
        } else {
            val lastDotIndex = originalFilename.lastIndexOf(".")
            if (lastDotIndex > 0 && lastDotIndex < originalFilename.length - 1) {
                originalFilename.substring(lastDotIndex + 1).lowercase()
            } else {
                null
            }
        }
    }

    /**
     * 验证文件类型
     */
    @JvmStatic
    fun isValidFileType(file: MultipartFile, allowedExtensions: Set<String>): Boolean {
        val extension = getFileExtension(file)
        return extension != null && allowedExtensions.contains(extension.lowercase())
    }

    /**
     * 验证文件大小
     */
    @JvmStatic
    fun isValidFileSize(file: MultipartFile, maxSizeInBytes: Long): Boolean {
        return file.size <= maxSizeInBytes
    }

    /**
     * 生成安全的文件名
     */
    @JvmStatic
    fun generateSafeFileName(originalFilename: String?): String {
        if (originalFilename.isNullOrBlank()) {
            return "file_${System.currentTimeMillis()}"
        }

        // 移除或替换不安全的字符
        val safeName = originalFilename
            .replace("[^a-zA-Z0-9._-]".toRegex(), "_")
            .replace("_{2,}".toRegex(), "_")
            .trim('_')

        return if (safeName.isBlank()) {
            "file_${System.currentTimeMillis()}"
        } else {
            "${System.currentTimeMillis()}_$safeName"
        }
    }
}

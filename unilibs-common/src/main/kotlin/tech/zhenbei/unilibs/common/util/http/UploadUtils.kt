package tech.zhenbei.unilibs.common.util.http

import org.springframework.web.multipart.MultipartFile
import org.springframework.web.multipart.MultipartHttpServletRequest
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.util.*

/**
 * 文件上传工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码依赖FileUtils和StringUtils，形成循环依赖
 * 2. ❌ 异常处理不够优雅
 * 3. ❌ 缺乏文件类型和大小验证
 * 4. ❌ 缺乏文件名安全处理
 * 5. ✅ 改进：使用Java NIO替代外部依赖
 * 6. ✅ 改进：添加文件验证功能
 * 7. ✅ 改进：使用Kotlin异常处理
 * 8. ✅ 改进：提供更安全的文件处理
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object UploadUtils {

    /**
     * 默认允许的文件扩展名
     */
    val DEFAULT_ALLOWED_EXTENSIONS = setOf(
        "jpg", "jpeg", "png", "gif", "bmp", "webp", // 图片
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", // 文档
        "txt", "csv", "xml", "json", "log" // 文本
    )

    /**
     * 默认最大文件大小（10MB）
     */
    const val DEFAULT_MAX_SIZE = 10 * 1024 * 1024L

    // ================================ 多文件上传 ================================

    /**
     * 上传多个文件并返回相对路径
     */
    @JvmStatic
    @Throws(IOException::class)
    fun uploadFilesAndReturnFileRelativePaths(
        multipartRequest: MultipartHttpServletRequest,
        realParentRoot: String,
        relativeParentDir: String,
        filePrefix: String = ""
    ): Array<String> {
        val fileList =
            uploadFiles(multipartRequest, realParentRoot + ensureEndsWith(relativeParentDir, "/"), filePrefix)
        val relativeDir = ensureEndsWith(relativeParentDir, "/")

        return fileList.map { file ->
            relativeDir + file.name
        }.toTypedArray()
    }

    /**
     * 上传多个文件
     */
    @JvmStatic
    @Throws(IOException::class)
    fun uploadFiles(
        multipartRequest: MultipartHttpServletRequest,
        parentDir: String,
        filePrefix: String = ""
    ): List<File> {
        val fileList = mutableListOf<File>()

        multipartRequest.fileNames.forEach { fileName ->
            val multipartFileList = multipartRequest.getFiles(fileName)
            multipartFileList.forEach { multipartFile ->
                if (!multipartFile.isEmpty) {
                    fileList.add(uploadFile(multipartFile, parentDir, filePrefix))
                }
            }
        }

        return fileList
    }

    // ================================ 单文件上传 ================================

    /**
     * 上传单个文件
     */
    @JvmStatic
    @Throws(IOException::class)
    fun uploadFile(
        multipartFile: MultipartFile,
        parentDir: String,
        filePrefix: String = ""
    ): File {
        return uploadFile(multipartFile, parentDir, filePrefix, DEFAULT_ALLOWED_EXTENSIONS, DEFAULT_MAX_SIZE)
    }

    /**
     * 上传单个文件（带验证）
     */
    @JvmStatic
    @Throws(IOException::class)
    fun uploadFile(
        multipartFile: MultipartFile,
        parentDir: String,
        filePrefix: String = "",
        allowedExtensions: Set<String> = DEFAULT_ALLOWED_EXTENSIONS,
        maxSize: Long = DEFAULT_MAX_SIZE
    ): File {
        // 验证文件
        validateFile(multipartFile, allowedExtensions, maxSize)

        // 确保目录存在
        val targetDir = ensureEndsWith(parentDir, "/")
        Files.createDirectories(Paths.get(targetDir))

        // 生成安全的文件名
        val safeFileName = generateSafeFileName(multipartFile.originalFilename, filePrefix)
        val targetPath = Paths.get(targetDir, safeFileName)

        // 保存文件
        multipartFile.inputStream.use { inputStream ->
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING)
        }

        return targetPath.toFile()
    }

    /**
     * 上传文件到指定路径
     */
    @JvmStatic
    @Throws(IOException::class)
    fun uploadFileToPath(
        multipartFile: MultipartFile,
        targetPath: Path,
        allowedExtensions: Set<String> = DEFAULT_ALLOWED_EXTENSIONS,
        maxSize: Long = DEFAULT_MAX_SIZE
    ): File {
        // 验证文件
        validateFile(multipartFile, allowedExtensions, maxSize)

        // 确保父目录存在
        Files.createDirectories(targetPath.parent)

        // 保存文件
        multipartFile.inputStream.use { inputStream ->
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING)
        }

        return targetPath.toFile()
    }

    // ================================ 文件验证 ================================

    /**
     * 验证上传文件
     */
    @JvmStatic
    @Throws(IllegalArgumentException::class)
    fun validateFile(
        multipartFile: MultipartFile,
        allowedExtensions: Set<String> = DEFAULT_ALLOWED_EXTENSIONS,
        maxSize: Long = DEFAULT_MAX_SIZE
    ) {
        // 检查文件是否为空
        if (multipartFile.isEmpty) {
            throw IllegalArgumentException("上传文件不能为空")
        }

        // 检查文件大小
        if (multipartFile.size > maxSize) {
            throw IllegalArgumentException("文件大小超过限制: ${multipartFile.size} bytes > $maxSize bytes")
        }

        // 检查文件扩展名
        val extension = getFileExtension(multipartFile.originalFilename)
        if (extension.isNotBlank() && allowedExtensions.isNotEmpty() && !allowedExtensions.contains(extension.lowercase())) {
            throw IllegalArgumentException("不支持的文件类型: .$extension")
        }

        // 检查文件名
        val originalFilename = multipartFile.originalFilename
        if (originalFilename.isNullOrBlank()) {
            throw IllegalArgumentException("文件名不能为空")
        }

        // 检查危险字符
        if (containsDangerousChars(originalFilename)) {
            throw IllegalArgumentException("文件名包含非法字符")
        }
    }

    /**
     * 检查是否包含危险字符
     */
    @JvmStatic
    fun containsDangerousChars(filename: String): Boolean {
        val dangerousChars = setOf('/', '\\', ':', '*', '?', '"', '<', '>', '|', '\u0000')
        return filename.any { it in dangerousChars }
    }

    /**
     * 检查是否为允许的文件类型
     */
    @JvmStatic
    fun isAllowedFileType(filename: String?, allowedExtensions: Set<String>): Boolean {
        if (filename.isNullOrBlank()) return false
        val extension = getFileExtension(filename)
        return allowedExtensions.contains(extension.lowercase())
    }

    // ================================ 文件名处理 ================================

    /**
     * 生成安全的文件名
     */
    @JvmStatic
    fun generateSafeFileName(originalFilename: String?, prefix: String = ""): String {
        if (originalFilename.isNullOrBlank()) {
            return "${prefix}${UUID.randomUUID()}"
        }

        // 移除危险字符
        val safeName = originalFilename.replace(Regex("[/\\\\:*?\"<>|\\u0000]"), "_")

        // 获取扩展名
        val extension = getFileExtension(safeName)
        val nameWithoutExt = safeName.substringBeforeLast(".")

        // 生成唯一文件名
        val timestamp = System.currentTimeMillis()
        val uniqueName = if (prefix.isNotBlank()) {
            "${prefix}_${nameWithoutExt}_${timestamp}"
        } else {
            "${nameWithoutExt}_${timestamp}"
        }

        return if (extension.isNotBlank()) "$uniqueName.$extension" else uniqueName
    }

    /**
     * 获取文件扩展名
     */
    @JvmStatic
    fun getFileExtension(filename: String?): String {
        if (filename.isNullOrBlank()) return ""
        val lastDotIndex = filename.lastIndexOf('.')
        return if (lastDotIndex != -1 && lastDotIndex < filename.length - 1) {
            filename.substring(lastDotIndex + 1)
        } else {
            ""
        }
    }

    /**
     * 获取不带扩展名的文件名
     */
    @JvmStatic
    fun getFileNameWithoutExtension(filename: String?): String {
        if (filename.isNullOrBlank()) return ""
        val lastDotIndex = filename.lastIndexOf('.')
        return if (lastDotIndex != -1) {
            filename.substring(0, lastDotIndex)
        } else {
            filename
        }
    }

    // ================================ 批量上传 ================================

    /**
     * 批量上传文件结果
     */
    data class BatchUploadResult(
        val successFiles: List<File>,
        val failedFiles: List<Pair<String, String>>, // 文件名 -> 错误信息
        val totalCount: Int
    ) {
        val successCount: Int get() = successFiles.size
        val failedCount: Int get() = failedFiles.size
        val isAllSuccess: Boolean get() = failedCount == 0
        val isPartialSuccess: Boolean get() = successCount > 0 && failedCount > 0
    }

    /**
     * 批量上传文件（容错处理）
     */
    @JvmStatic
    fun batchUploadFiles(
        files: List<MultipartFile>,
        parentDir: String,
        filePrefix: String = "",
        allowedExtensions: Set<String> = DEFAULT_ALLOWED_EXTENSIONS,
        maxSize: Long = DEFAULT_MAX_SIZE
    ): BatchUploadResult {
        val successFiles = mutableListOf<File>()
        val failedFiles = mutableListOf<Pair<String, String>>()

        files.forEach { multipartFile ->
            try {
                if (!multipartFile.isEmpty) {
                    val uploadedFile = uploadFile(multipartFile, parentDir, filePrefix, allowedExtensions, maxSize)
                    successFiles.add(uploadedFile)
                }
            } catch (e: Exception) {
                val filename = multipartFile.originalFilename ?: "未知文件"
                failedFiles.add(filename to (e.message ?: "上传失败"))
            }
        }

        return BatchUploadResult(successFiles, failedFiles, files.size)
    }

    // ================================ 辅助方法 ================================

    /**
     * 确保字符串以指定后缀结尾
     */
    private fun ensureEndsWith(str: String, suffix: String): String {
        return if (str.endsWith(suffix)) str else str + suffix
    }

    /**
     * 获取文件的MIME类型
     */
    @JvmStatic
    fun getContentType(filename: String): String {
        val extension = getFileExtension(filename).lowercase()
        return when (extension) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "pdf" -> "application/pdf"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "txt" -> "text/plain"
            "csv" -> "text/csv"
            "json" -> "application/json"
            "xml" -> "application/xml"
            else -> "application/octet-stream"
        }
    }

    /**
     * 格式化文件大小
     */
    @JvmStatic
    fun formatFileSize(size: Long): String {
        return when {
            size < 1024 -> "${size}B"
            size < 1024 * 1024 -> "${size / 1024}KB"
            size < 1024 * 1024 * 1024 -> "${size / (1024 * 1024)}MB"
            else -> "${size / (1024 * 1024 * 1024)}GB"
        }
    }
}

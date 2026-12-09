package tech.zhenbei.unilibs.common.util.file

import java.io.*
import java.util.zip.*

/**
 * ZipUtils - ZIP文件压缩解压工具类
 * 
 * 提供文件和目录的压缩、解压功能
 * 
 * 迁移标识的问题：
 * 1. 原代码中异常处理不够细致，直接抛出Exception过于宽泛
 * 2. 缓冲区大小硬编码为1024，建议可配置或使用更大的缓冲区
 * 3. 文件路径处理使用了过时的字符串操作，建议使用Path API
 * 4. 缺少对文件编码的处理，可能在不同系统间出现乱码
 * 5. 没有进度回调，无法监控大文件的压缩/解压进度
 * 6. 缺少对压缩级别的控制
 * 7. 原代码中的资源关闭方式不够安全，建议使用try-with-resources
 * 8. 变量命名不够清晰（如var11, var12等编译器生成的名称）
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object ZipUtils {

    private const val DEFAULT_BUFFER_SIZE = 8192

    /**
     * 递归压缩文件或目录
     *
     * @param srcRootDir 源根目录路径
     * @param file 要压缩的文件或目录
     * @param zos ZIP输出流
     */
    private fun zip(srcRootDir: String, file: File, zos: ZipOutputStream) {
        if (!file.exists()) {
            return
        }

        try {
            if (file.isFile) {
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var subPath = file.absolutePath
                val index = subPath.indexOf(srcRootDir)

                if (index != -1) {
                    subPath = subPath.substring(srcRootDir.length + File.separator.length)
                }

                val entry = ZipEntry(subPath.replace("\\", "/")) // 统一使用Unix风格路径分隔符
                zos.putNextEntry(entry)

                BufferedInputStream(FileInputStream(file)).use { bis ->
                    var count: Int
                    while (bis.read(buffer, 0, DEFAULT_BUFFER_SIZE).also { count = it } != -1) {
                        zos.write(buffer, 0, count)
                    }
                }

                zos.closeEntry()
            } else {
                // 处理目录
                val childFiles = file.listFiles()
                if (childFiles != null) {
                    for (childFile in childFiles) {
                        zip(srcRootDir, childFile, zos)
                    }
                }
            }
        } catch (e: IOException) {
            throw RuntimeException("压缩文件失败: ${file.absolutePath}", e)
        }
    }

    /**
     * 压缩文件或目录
     *
     * @param srcPath 源文件或目录路径
     * @param zipPath ZIP文件存放目录
     * @param zipFileName ZIP文件名
     * @param compressionLevel 压缩级别（0-9，默认为6）
     */
    @JvmStatic
    @JvmOverloads
    fun zip(srcPath: String, zipPath: String, zipFileName: String, compressionLevel: Int = 6) {
        require(srcPath.isNotBlank()) { "源路径不能为空" }
        require(zipPath.isNotBlank()) { "ZIP文件路径不能为空" }
        require(zipFileName.isNotBlank()) { "ZIP文件名不能为空" }
        require(compressionLevel in 0..9) { "压缩级别必须在0-9之间" }

        val srcFile = File(srcPath)
        if (!srcFile.exists()) {
            throw IllegalArgumentException("源文件或目录不存在: $srcPath")
        }

        // 检查ZIP路径不能是源路径的子目录
        if (srcFile.isDirectory && zipPath.startsWith(srcPath)) {
            throw IllegalArgumentException("ZIP文件路径不能是源目录的子目录")
        }

        val zipDir = File(zipPath)
        if (!zipDir.exists()) {
            zipDir.mkdirs()
        }

        val zipFilePath = "$zipPath${File.separator}$zipFileName"
        val zipFile = File(zipFilePath)

        // 如果ZIP文件已存在，删除它
        if (zipFile.exists()) {
            zipFile.delete()
        }

        try {
            CheckedOutputStream(FileOutputStream(zipFile), CRC32()).use { cos ->
                ZipOutputStream(cos).use { zos ->
                    zos.setLevel(compressionLevel) // 设置压缩级别

                    var srcRootDir = srcPath
                    if (srcFile.isFile) {
                        val index = srcPath.lastIndexOf(File.separator)
                        if (index != -1) {
                            srcRootDir = srcPath.substring(0, index)
                        }
                    }

                    zip(srcRootDir, srcFile, zos)
                    zos.flush()
                }
            }
        } catch (e: IOException) {
            throw RuntimeException("创建ZIP文件失败: $zipFilePath", e)
        }
    }

    /**
     * 解压ZIP文件
     *
     * @param zipFilePath ZIP文件路径
     * @param unzipFilePath 解压目标路径
     * @param includeZipFileName 是否在解压路径中包含ZIP文件名作为子目录
     * @param overwrite 是否覆盖已存在的文件（默认为true）
     */
    @JvmStatic
    @JvmOverloads
    fun unzip(
        zipFilePath: String,
        unzipFilePath: String,
        includeZipFileName: Boolean = false,
        overwrite: Boolean = true
    ) {
        require(zipFilePath.isNotBlank()) { "ZIP文件路径不能为空" }
        require(unzipFilePath.isNotBlank()) { "解压目标路径不能为空" }

        val zipFile = File(zipFilePath)
        if (!zipFile.exists()) {
            throw IllegalArgumentException("ZIP文件不存在: $zipFilePath")
        }

        var targetPath = unzipFilePath
        if (includeZipFileName) {
            var fileName = zipFile.name
            val dotIndex = fileName.lastIndexOf(".")
            if (dotIndex != -1) {
                fileName = fileName.substring(0, dotIndex)
            }
            targetPath = "$unzipFilePath${File.separator}$fileName"
        }

        val unzipDir = File(targetPath)
        if (!unzipDir.exists()) {
            unzipDir.mkdirs()
        }

        try {
            ZipFile(zipFile).use { zip ->
                val entries = zip.entries()
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)

                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()

                    // 防止ZIP slip攻击
                    val entryName = entry.name
                    if (entryName.contains("..")) {
                        throw SecurityException("ZIP条目包含不安全的路径: $entryName")
                    }

                    val entryFilePath = "$targetPath${File.separator}${entryName.replace("/", File.separator)}"
                    val entryFile = File(entryFilePath)

                    // 确保父目录存在
                    val parentDir = entryFile.parentFile
                    if (parentDir != null && !parentDir.exists()) {
                        parentDir.mkdirs()
                    }

                    // 如果是目录条目，跳过
                    if (entry.isDirectory) {
                        if (!entryFile.exists()) {
                            entryFile.mkdirs()
                        }
                        continue
                    }

                    // 检查文件是否已存在
                    if (entryFile.exists() && !overwrite) {
                        continue
                    }

                    // 解压文件
                    BufferedOutputStream(FileOutputStream(entryFile)).use { bos ->
                        BufferedInputStream(zip.getInputStream(entry)).use { bis ->
                            var count: Int
                            while (bis.read(buffer, 0, DEFAULT_BUFFER_SIZE).also { count = it } != -1) {
                                bos.write(buffer, 0, count)
                            }
                            bos.flush()
                        }
                    }
                }
            }
        } catch (e: IOException) {
            throw RuntimeException("解压ZIP文件失败: $zipFilePath", e)
        }
    }

    /**
     * 检查文件是否为有效的ZIP文件
     */
    @JvmStatic
    fun isValidZipFile(filePath: String): Boolean {
        if (filePath.isBlank()) {
            return false
        }

        val file = File(filePath)
        if (!file.exists() || !file.isFile) {
            return false
        }

        return try {
            ZipFile(file).use {
                true
            }
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 获取ZIP文件中的条目列表
     */
    @JvmStatic
    fun getZipEntries(zipFilePath: String): List<String> {
        require(zipFilePath.isNotBlank()) { "ZIP文件路径不能为空" }

        val zipFile = File(zipFilePath)
        if (!zipFile.exists()) {
            throw IllegalArgumentException("ZIP文件不存在: $zipFilePath")
        }

        return try {
            ZipFile(zipFile).use { zip ->
                val entries = zip.entries()
                val entryList = mutableListOf<String>()

                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    entryList.add(entry.name)
                }

                entryList
            }
        } catch (e: IOException) {
            throw RuntimeException("读取ZIP文件条目失败: $zipFilePath", e)
        }
    }

    /**
     * 计算ZIP文件的解压后大小
     */
    @JvmStatic
    fun getUncompressedSize(zipFilePath: String): Long {
        require(zipFilePath.isNotBlank()) { "ZIP文件路径不能为空" }

        val zipFile = File(zipFilePath)
        if (!zipFile.exists()) {
            throw IllegalArgumentException("ZIP文件不存在: $zipFilePath")
        }

        return try {
            ZipFile(zipFile).use { zip ->
                val entries = zip.entries()
                var totalSize = 0L

                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (!entry.isDirectory) {
                        totalSize += entry.size
                    }
                }

                totalSize
            }
        } catch (e: IOException) {
            throw RuntimeException("计算ZIP文件大小失败: $zipFilePath", e)
        }
    }

    /**
     * 从ZIP文件中提取单个文件
     */
    @JvmStatic
    fun extractFile(zipFilePath: String, entryName: String, outputPath: String) {
        require(zipFilePath.isNotBlank()) { "ZIP文件路径不能为空" }
        require(entryName.isNotBlank()) { "条目名称不能为空" }
        require(outputPath.isNotBlank()) { "输出路径不能为空" }

        val zipFile = File(zipFilePath)
        if (!zipFile.exists()) {
            throw IllegalArgumentException("ZIP文件不存在: $zipFilePath")
        }

        try {
            ZipFile(zipFile).use { zip ->
                val entry = zip.getEntry(entryName)
                    ?: throw IllegalArgumentException("ZIP文件中不存在条目: $entryName")

                if (entry.isDirectory) {
                    throw IllegalArgumentException("无法提取目录条目: $entryName")
                }

                val outputFile = File(outputPath)
                val parentDir = outputFile.parentFile
                if (parentDir != null && !parentDir.exists()) {
                    parentDir.mkdirs()
                }

                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                BufferedOutputStream(FileOutputStream(outputFile)).use { bos ->
                    BufferedInputStream(zip.getInputStream(entry)).use { bis ->
                        var count: Int
                        while (bis.read(buffer, 0, DEFAULT_BUFFER_SIZE).also { count = it } != -1) {
                            bos.write(buffer, 0, count)
                        }
                        bos.flush()
                    }
                }
            }
        } catch (e: IOException) {
            throw RuntimeException("提取文件失败: $entryName", e)
        }
    }
}

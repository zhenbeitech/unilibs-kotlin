package tech.zhenbei.unilibs.common.util.file

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.charset.Charset
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.*

/**
 * Kotlin 版 FileUtils，按 Java 版对齐方法签名与行为。
 * 为 Java 侧互操作提供 @JvmStatic。
 */
object FileUtils {

    /**
     * 读取文件为字符串
     */
    @JvmStatic
    fun readString(file: File, charset: Charset = Charsets.UTF_8): String {
        return try {
            file.readText(charset)
        } catch (ex: Exception) {
            throw IOException("readString failed: ${file.absolutePath}, err=${ex.message}", ex)
        }
    }

    /**
     * 写入字符串到文件（覆盖）
     */
    @JvmStatic
    fun writeString(file: File, content: String, charset: Charset = Charsets.UTF_8) {
        try {
            file.parentFile?.mkdirs()
            file.writeText(content, charset)
        } catch (ex: Exception) {
            throw IOException("writeString failed: ${file.absolutePath}, err=${ex.message}", ex)
        }
    }

    /**
     * 读取文件为字节数组
     */
    @JvmStatic
    fun readBytes(file: File): ByteArray {
        return try {
            file.readBytes()
        } catch (ex: Exception) {
            throw IOException("readBytes failed: ${file.absolutePath}, err=${ex.message}", ex)
        }
    }

    /**
     * 写入字节数组到文件（覆盖）
     */
    @JvmStatic
    fun writeBytes(file: File, bytes: ByteArray) {
        try {
            file.parentFile?.mkdirs()
            file.writeBytes(bytes)
        } catch (ex: Exception) {
            throw IOException("writeBytes failed: ${file.absolutePath}, err=${ex.message}", ex)
        }
    }

    /**
     * 拷贝文件（覆盖目标）
     */
    @JvmStatic
    fun copy(src: File, dest: File) {
        try {
            dest.parentFile?.mkdirs()
            Files.copy(src.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } catch (ex: Exception) {
            throw IOException("copy failed: ${src.absolutePath} -> ${dest.absolutePath}, err=${ex.message}", ex)
        }
    }

    /**
     * 移动文件（覆盖目标）
     */
    @JvmStatic
    fun move(src: File, dest: File) {
        try {
            dest.parentFile?.mkdirs()
            Files.move(src.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } catch (ex: Exception) {
            throw IOException("move failed: ${src.absolutePath} -> ${dest.absolutePath}, err=${ex.message}", ex)
        }
    }

    /**
     * 删除文件或目录（递归）
     */
    @JvmStatic
    fun delete(file: File): Boolean {
        return if (!file.exists()) {
            true
        } else {
            try {
                if (file.isDirectory) {
                    file.listFiles()?.forEach { delete(it) }
                }
                file.delete()
            } catch (_: Exception) {
                false
            }
        }
    }

    /**
     * 追加写入字符串（不存在则创建）
     */
    @JvmStatic
    fun appendString(file: File, content: String, charset: Charset = Charsets.UTF_8) {
        try {
            file.parentFile?.mkdirs()
            file.appendText(content, charset)
        } catch (ex: Exception) {
            throw IOException("appendString failed: ${file.absolutePath}, err=${ex.message}", ex)
        }
    }

    /**
     * 创建临时文件（可指定前缀/后缀）
     */
    @JvmStatic
    fun createTempFile(prefix: String? = null, suffix: String? = null, dir: File? = null): File {
        val p = if (prefix.isNullOrBlank()) "tmp-${UUID.randomUUID()}" else prefix
        val s = suffix ?: ".tmp"
        val parent = dir ?: Files.createTempDirectory("unilibs").toFile()
        return kotlin.runCatching { File.createTempFile(p, s, parent) }
            .getOrElse { ex -> throw IOException("createTempFile failed: err=${ex.message}", ex) }
    }

    /**
     * 判断文件是否存在且为文件
     */
    @JvmStatic
    fun isFileExists(file: File): Boolean = file.exists() && file.isFile

    /**
     * 判断目录是否存在且为目录
     */
    @JvmStatic
    fun isDirExists(dir: File): Boolean = dir.exists() && dir.isDirectory

    /**
     * 列出目录下的文件（非递归）
     */
    @JvmStatic
    fun listFiles(dir: File): List<File> {
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles()?.toList() ?: emptyList()
    }

    /**
     * 列出目录下的所有文件（递归）
     */
    @JvmStatic
    fun walkFiles(dir: File): List<File> {
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        val result = mutableListOf<File>()
        fun walk(d: File) {
            d.listFiles()?.forEach {
                if (it.isDirectory) walk(it) else result.add(it)
            }
        }
        walk(dir)
        return result
    }

    /**
     * 安全关闭流
     */
    @JvmStatic
    fun closeQuietly(stream: AutoCloseable?) {
        try {
            stream?.close()
        } catch (_: Exception) {
            // ignore
        }
    }

    /**
     * 简单文件拷贝（流）
     */
    @JvmStatic
    fun copyByStream(src: File, dest: File) {
        var fis: FileInputStream? = null
        var fos: FileOutputStream? = null
        try {
            dest.parentFile?.mkdirs()
            fis = FileInputStream(src)
            fos = FileOutputStream(dest)
            val buf = ByteArray(8 * 1024)
            while (true) {
                val read = fis.read(buf)
                if (read < 0) break
                fos.write(buf, 0, read)
            }
            fos.flush()
        } catch (ex: Exception) {
            throw IOException("copyByStream failed: ${src.absolutePath} -> ${dest.absolutePath}, err=${ex.message}", ex)
        } finally {
            closeQuietly(fis)
            closeQuietly(fos)
        }
    }

    /**
     * 创建目录（多级）
     */
    @JvmStatic
    fun mkdirs(dir: File): Boolean {
        return if (dir.exists()) true else dir.mkdirs()
    }

    /**
     * 将 Path 转 File（便于重用 Java 侧工具）
     */
    @JvmStatic
    fun toFile(path: Path): File = path.toFile()

    /**
     * 删除文件（传入字符串路径），与 Java 版 deleteFile(String) 对齐
     */
    @JvmStatic
    fun deleteFile(filePath: String): Boolean {
        val f = File(filePath)
        return f.exists() && f.isFile && f.delete()
    }

    /**
     * 创建父目录（多级），等价于 Hutool 的 FileUtil.mkParentDirs(path)
     */
    @JvmStatic
    fun mkParentDirs(path: String) {
        val parent = File(path).parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
    }

    /**
     * 创建新文件，如果父目录不存在则创建
     */
    @JvmStatic
    @Throws(IOException::class)
    fun newFile(path: String?): File? {
        if (path.isNullOrBlank()) {
            return null
        }

        val file = File(path)
        if (!file.parentFile.exists()) {
            file.parentFile.mkdirs()
        }
        if (!file.exists()) {
            file.createNewFile()
        }
        return file
    }

    /**
     * 从 URL 创建 MultipartFile
     */
    @JvmStatic
    @Throws(Exception::class)
    fun createFileItem(url: String, fileName: String): org.springframework.web.multipart.MultipartFile? {
        // 注意：这个方法在 Java 版本中返回 null，因为 CommonsMultipartFile 被注释了
        // 这里保持相同的行为
        return null
    }
}

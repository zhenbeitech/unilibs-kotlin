package tech.zhenbei.unilibs.resource.service.qiniu

import org.slf4j.LoggerFactory
import org.springframework.web.multipart.MultipartFile
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.util.*

/**
 * 七牛云服务类（接口存根版本）
 * 
 * 注意：这是一个简化的接口存根实现，需要在具体项目中提供完整的七牛SDK集成
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
class QiniuService(
    val qiniuClient: QiniuClient
) {

    private val log = LoggerFactory.getLogger(QiniuService::class.java)

    /**
     * 获取域名
     */
    fun getDomain(): String {
        return qiniuClient.qiniuConfig.domain
    }

    /**
     * 网络资源转存七牛
     */
    fun webFileToQiniu(webUrl: String): String {
        log.warn("QiniuService.webFileToQiniu() - 接口存根实现，请在具体项目中集成七牛SDK")
        log.info("网络图片地址: $webUrl")

        val uuid = UUID.randomUUID().toString().replace("-", "")
        val newUrl = "${qiniuClient.qiniuConfig.domain}/$uuid"

        log.info("新图片地址: $newUrl")
        return newUrl
    }

    /**
     * 上传文件
     */
    fun uploadFile(multipartFile: MultipartFile, filePath: String? = null): String {
        log.warn("QiniuService.uploadFile() - 接口存根实现，请在具体项目中集成七牛SDK")

        return uploadInputStream(multipartFile.inputStream)
    }

    /**
     * 上传输入流
     */
    fun uploadInputStream(inputStream: InputStream): String {
        log.warn("QiniuService.uploadInputStream() - 接口存根实现，请在具体项目中集成七牛SDK")

        val uuid = UUID.randomUUID().toString().replace("-", "")
        val response = qiniuClient.uploadCustomKey(inputStream, uuid)
        val putRet = qiniuClient.resolveResponseToUniPutRet(response)

        return "${qiniuClient.qiniuConfig.domain}/${putRet.key}"
    }

    /**
     * 上传Base64文件
     */
    fun uploadBase64(base64: String, filePath: String? = null): String {
        log.warn("QiniuService.uploadBase64() - 接口存根实现，请在具体项目中集成七牛SDK")

        if (base64.isBlank()) {
            throw IllegalArgumentException("无效base64")
        }

        return try {
            // 简化的base64处理
            val actualBase64 = if (base64.contains(",")) {
                base64.substring(base64.indexOf(",") + 1)
            } else {
                base64
            }

            val decode = Base64.getDecoder().decode(actualBase64)
            val stream = ByteArrayInputStream(decode)

            uploadInputStream(stream)
        } catch (ex: Exception) {
            log.error("uploadBase64 error: ${ex.message}")
            throw RuntimeException("转化失败: ${ex.message}")
        }
    }

    /**
     * 上传文件
     */
    fun upload(file: File): String {
        log.warn("QiniuService.upload() - 接口存根实现，请在具体项目中集成七牛SDK")

        val response = qiniuClient.upload(file.absolutePath)
        val putRet = qiniuClient.resolveResponseToUniPutRet(response)

        // 注意：这里不删除文件，因为是存根实现
        // file.delete()

        return "${qiniuClient.qiniuConfig.domain}/${putRet.key}"
    }
}

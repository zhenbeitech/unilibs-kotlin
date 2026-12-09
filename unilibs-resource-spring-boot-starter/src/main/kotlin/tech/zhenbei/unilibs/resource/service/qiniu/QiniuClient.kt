package tech.zhenbei.unilibs.resource.service.qiniu

import org.slf4j.LoggerFactory
import tech.zhenbei.unilibs.resource.property.ResourceProperties
import tech.zhenbei.unilibs.resource.service.qiniu.domain.bo.QiniuTokenBO
import tech.zhenbei.unilibs.resource.service.qiniu.domain.entity.QiniuZone
import tech.zhenbei.unilibs.resource.service.qiniu.domain.entity.UniPutRet
import java.io.InputStream

/**
 * 七牛云客户端服务（接口存根版本）
 * 
 * 注意：这是一个简化的接口存根实现，需要在具体项目中提供完整的七牛SDK集成
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
class QiniuClient(
    val qiniuConfig: ResourceProperties.Qiniu
) {

    private val log = LoggerFactory.getLogger(QiniuClient::class.java)

    /**
     * 获取上传Token
     */
    fun getToken(): QiniuTokenBO {
        log.warn("QiniuClient.getToken() - 接口存根实现，请在具体项目中集成七牛SDK")

        return QiniuTokenBO(
            token = "stub_token",
            domainUrl = qiniuConfig.domain,
            qiniuZone = QiniuZone(qiniuConfig.urlList)
        )
    }

    /**
     * 上传文件
     */
    fun upload(localFilePath: String): MockResponse {
        log.warn("QiniuClient.upload() - 接口存根实现，请在具体项目中集成七牛SDK")

        return MockResponse("""{"key":"stub_key","hash":"stub_hash","fsize":1024}""")
    }

    /**
     * 上传文件流
     */
    fun uploadCustomKey(inputStream: InputStream, key: String): MockResponse {
        log.warn("QiniuClient.uploadCustomKey() - 接口存根实现，请在具体项目中集成七牛SDK")

        return MockResponse("""{"key":"$key","hash":"stub_hash","fsize":1024}""")
    }

    /**
     * 解析响应为UniPutRet
     */
    fun resolveResponseToUniPutRet(response: MockResponse): UniPutRet {
        log.warn("QiniuClient.resolveResponseToUniPutRet() - 接口存根实现")

        // 这里应该使用Jackson解析，暂时返回模拟数据
        return UniPutRet(
            key = "stub_key",
            hash = "stub_hash",
            fsize = 1024L,
            bucket = qiniuConfig.bucket,
            name = "stub_file"
        )
    }

    /**
     * 模拟响应类
     */
    data class MockResponse(val body: String) {
        fun bodyString(): String = body
    }
}

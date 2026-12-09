package tech.zhenbei.unilibs.resource.service.aliyun

import com.aliyuncs.auth.sts.AssumeRoleResponse
import org.slf4j.LoggerFactory
import tech.zhenbei.unilibs.resource.property.ResourceProperties
import tech.zhenbei.unilibs.resource.service.aliyun.domain.bo.AliyunOssTokenBO

/**
 * 阿里云OSS客户端（接口存根版本）
 * 
 * 注意：这是一个简化的接口存根实现，需要在具体项目中提供完整的阿里云SDK集成
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
class AliyunOssClient(
    val aliyunStsConfig: ResourceProperties.AliyunSts,
    val aliyunOssConfig: ResourceProperties.AliyunOss
) {

    private val log = LoggerFactory.getLogger(AliyunOssClient::class.java)

    /**
     * 获取STS Token
     */
    @Suppress("UNCHECKED_CAST")
    fun getStsToken(): AliyunOssTokenBO<AssumeRoleResponse> {
        log.warn("AliyunOssClient.getStsToken() - 接口存根实现，请在具体项目中集成阿里云SDK")

        // 创建一个模拟的 AssumeRoleResponse
        val mockResponse = createMockAssumeRoleResponse()

        return toTokenBO(mockResponse)
    }

    /**
     * 创建模拟的 AssumeRoleResponse 对象
     */
    private fun createMockAssumeRoleResponse(): AssumeRoleResponse {
        // 由于 AssumeRoleResponse 是阿里云SDK的类，我们需要通过反射或其他方式创建
        // 这里使用一个简化的方法，返回一个基础的实例
        return AssumeRoleResponse()
    }

    /**
     * 转换为TokenBO
     */
    fun <T> toTokenBO(response: T): AliyunOssTokenBO<T> {
        return AliyunOssTokenBO(
            region = aliyunOssConfig.region,
            bucket = aliyunOssConfig.bucket,
            domain = aliyunOssConfig.domain,
            token = response
        )
    }

    /**
     * 模拟阿里云STS响应
     */
    data class MockAssumeRoleResponse(
        val accessKeyId: String,
        val accessKeySecret: String,
        val securityToken: String,
        val expiration: String
    )
}

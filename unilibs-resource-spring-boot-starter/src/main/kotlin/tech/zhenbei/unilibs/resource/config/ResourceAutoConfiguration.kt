package tech.zhenbei.unilibs.resource.config

import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import tech.zhenbei.unilibs.resource.property.ResourceProperties
import tech.zhenbei.unilibs.resource.service.aliyun.AliyunOssClient
import tech.zhenbei.unilibs.resource.service.aws.AwsS3Client
import tech.zhenbei.unilibs.resource.service.qiniu.QiniuClient
import tech.zhenbei.unilibs.resource.service.qiniu.QiniuService
import tech.zhenbei.unilibs.resource.service.tencent.TencentCosClient

/**
 * 资源自动配置类
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
@AutoConfiguration
@EnableConfigurationProperties(ResourceProperties::class)
class ResourceAutoConfiguration(
    private val resourceProperties: ResourceProperties
) {

    /**
     * 七牛客户端
     */
    @Bean
    @ConditionalOnMissingBean
    fun qiniuClient(): QiniuClient {
        return QiniuClient(resourceProperties.qiniu)
    }

    /**
     * 七牛服务
     */
    @Bean
    @ConditionalOnMissingBean
    fun qiniuService(qiniuClient: QiniuClient): QiniuService {
        return QiniuService(qiniuClient)
    }

    /**
     * 阿里云OSS客户端
     */
    @Bean
    @ConditionalOnMissingBean
    fun aliyunOssClient(): AliyunOssClient {
        return AliyunOssClient(resourceProperties.aliyunSts, resourceProperties.aliyunOss)
    }

    /**
     * 腾讯云COS客户端
     */
    @Bean
    @ConditionalOnMissingBean
    fun tencentCosClient(): TencentCosClient {
        return TencentCosClient(resourceProperties.tencentCos)
    }

    /**
     * AWS S3 / S3 兼容对象存储客户端（RustFS、MinIO 等自建 S3 同用）
     */
    @Bean
    @ConditionalOnMissingBean
    fun awsS3Client(): AwsS3Client {
        return AwsS3Client(resourceProperties.awsS3)
    }
}

package tech.zhenbei.unilibs.resource.service.tencent

import com.qcloud.cos.COSClient
import com.qcloud.cos.ClientConfig
import com.qcloud.cos.auth.BasicCOSCredentials
import com.qcloud.cos.auth.COSCredentials
import com.qcloud.cos.exception.CosClientException
import com.qcloud.cos.http.HttpMethodName
import com.qcloud.cos.model.GeneratePresignedUrlRequest
import com.qcloud.cos.model.ObjectMetadata
import com.qcloud.cos.model.PutObjectResult
import com.qcloud.cos.region.Region
import org.springframework.context.annotation.Configuration
import tech.zhenbei.unilibs.resource.property.ResourceProperties
import java.io.InputStream
import java.net.URL
import java.util.*

/**
 * TencentCosClient
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Configuration
class TencentCosClient(
    val cosConfig: ResourceProperties.TencentCos
) {

    private val cosClient: COSClient

    init {
        val cred: COSCredentials = BasicCOSCredentials(cosConfig.accessKey, cosConfig.accessSecret)
        val region = Region(cosConfig.region)
        val clientConfig = ClientConfig(region)

        this.cosClient = COSClient(cred, clientConfig)
    }

    fun putObject(key: String, input: InputStream, metadata: ObjectMetadata): PutObjectResult {
        val bucketName = cosConfig.bucket
        return cosClient.putObject(bucketName, key, input, metadata)
    }

    @Throws(CosClientException::class)
    fun generatePresignedUrl(key: String, expiration: Date): URL {
        val bucketName = cosConfig.bucket
        return cosClient.generatePresignedUrl(bucketName, key, expiration, HttpMethodName.GET)
    }

    @Throws(CosClientException::class)
    fun generatePresignedUrl(req: GeneratePresignedUrlRequest): URL {
        return cosClient.generatePresignedUrl(req, true)
    }

    fun getBucketName(): String {
        return cosConfig.bucket
    }

    fun getBucketDomain(): String {
        return cosConfig.domain
    }
}

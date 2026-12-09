package tech.zhenbei.unilibs.resource

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import tech.zhenbei.unilibs.resource.config.ResourceAutoConfiguration
import tech.zhenbei.unilibs.resource.property.ResourceProperties
import tech.zhenbei.unilibs.resource.service.aliyun.AliyunOssClient
import tech.zhenbei.unilibs.resource.service.aws.AwsS3Client
import tech.zhenbei.unilibs.resource.service.qiniu.QiniuClient
import tech.zhenbei.unilibs.resource.service.qiniu.QiniuService
import tech.zhenbei.unilibs.resource.service.tencent.TencentCosClient
import java.time.Duration
import java.time.Instant
import java.util.*

/**
 * Resource 模块测试
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
class ResourceModuleTest {

    private val contextRunner = ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(ResourceAutoConfiguration::class.java))

    @Test
    fun `should create resource beans when configuration is available`() {
        contextRunner.run { context ->
            assertThat(context).hasSingleBean(ResourceProperties::class.java)
            assertThat(context).hasSingleBean(QiniuClient::class.java)
            assertThat(context).hasSingleBean(QiniuService::class.java)
            assertThat(context).hasSingleBean(AliyunOssClient::class.java)
            assertThat(context).hasSingleBean(TencentCosClient::class.java)
            assertThat(context).hasSingleBean(AwsS3Client::class.java)
        }
    }

    @Test
    fun `should configure default properties`() {
        contextRunner.run { context ->
            val properties = context.getBean(ResourceProperties::class.java)
            assertThat(properties.qiniu.domain).isEmpty()
            assertThat(properties.aliyunOss.region).isEmpty()
            assertThat(properties.tencentCos.region).isEmpty()
        }
    }

    @Test
    fun `should configure custom properties`() {
        contextRunner
            .withPropertyValues(
                "unilibs.resource.qiniu.domain=https://cdn.example.com",
                "unilibs.resource.qiniu.bucket=test-bucket",
                "unilibs.resource.aliyun-oss.region=oss-cn-hangzhou",
                "unilibs.resource.tencent-cos.region=ap-beijing"
            )
            .run { context ->
                val properties = context.getBean(ResourceProperties::class.java)
                assertThat(properties.qiniu.domain).isEqualTo("https://cdn.example.com")
                assertThat(properties.qiniu.bucket).isEqualTo("test-bucket")
                assertThat(properties.aliyunOss.region).isEqualTo("oss-cn-hangzhou")
                assertThat(properties.tencentCos.region).isEqualTo("ap-beijing")
            }
    }

    @Test
    fun `should qiniu service work with stub implementation`() {
        contextRunner
            .withPropertyValues(
                "unilibs.resource.qiniu.domain=https://cdn.example.com",
                "unilibs.resource.qiniu.bucket=test-bucket"
            )
            .run { context ->
                val qiniuService = context.getBean(QiniuService::class.java)

                // 测试获取域名
                assertThat(qiniuService.getDomain()).isEqualTo("https://cdn.example.com")

                // 测试网络资源转存（存根实现）
                val newUrl = qiniuService.webFileToQiniu("https://example.com/image.jpg")
                assertThat(newUrl).startsWith("https://cdn.example.com/")
            }
    }

    @Test
    fun `should aliyun oss client work with stub implementation`() {
        contextRunner.run { context ->
            val aliyunOssClient = context.getBean(AliyunOssClient::class.java)

            // 测试获取STS Token（存根实现）
            val tokenBO = aliyunOssClient.getStsToken()
            assertThat(tokenBO).isNotNull
            assertThat(tokenBO.token).isNotNull
        }
    }

    @Test
    fun `should tencent cos client work with stub implementation`() {
        contextRunner
            .withPropertyValues(
                "unilibs.resource.tencent-cos.bucket=test-bucket",
                "unilibs.resource.tencent-cos.domain=https://test-bucket.cos.ap-beijing.myqcloud.com"
            )
            .run { context ->
                val tencentCosClient = context.getBean(TencentCosClient::class.java)

                // 测试获取存储桶信息
                assertThat(tencentCosClient.getBucketName()).isEqualTo("test-bucket")
                assertThat(tencentCosClient.getBucketDomain()).isEqualTo("https://test-bucket.cos.ap-beijing.myqcloud.com")
            }
    }

    @Test
    fun `should aws s3 client be unconfigured by default`() {
        contextRunner.run { context ->
            val awsS3Client = context.getBean(AwsS3Client::class.java)

            // 空配置可正常装配（不抛异常），但 marked 不可用
            assertThat(awsS3Client.configured).isFalse()
        }
    }

    @Test
    fun `should aws s3 properties bind custom values`() {
        contextRunner
            .withPropertyValues(
                "unilibs.resource.aws-s3.endpoint=http://127.0.0.1:9000",
                "unilibs.resource.aws-s3.bucket=example-bucket",
                "unilibs.resource.aws-s3.access-key=example-access-key",
                "unilibs.resource.aws-s3.access-secret=example-secret",
                "unilibs.resource.aws-s3.public-read=false",
                "unilibs.resource.aws-s3.prefix=content/"
            )
            .run { context ->
                val properties = context.getBean(ResourceProperties::class.java)
                assertThat(properties.awsS3.endpoint).isEqualTo("http://127.0.0.1:9000")
                assertThat(properties.awsS3.bucket).isEqualTo("example-bucket")
                assertThat(properties.awsS3.publicRead).isFalse()
                assertThat(properties.awsS3.prefix).isEqualTo("content/")

                val awsS3Client = context.getBean(AwsS3Client::class.java)
                assertThat(awsS3Client.configured).isTrue()
                assertThat(awsS3Client.domainBase())
                    .isEqualTo("http://127.0.0.1:9000/example-bucket")
            }
    }

    @Test
    fun `aws s3 object key should sanitize unsafe original names`() {
        val id = UUID.fromString("00000000-0000-0000-0000-000000000001")

        assertThat(AwsS3Client.buildObjectKey("", "2026/08", id, "海报.PNG"))
            .isEqualTo("2026/08/00000000-0000-0000-0000-000000000001.png")
        assertThat(AwsS3Client.buildObjectKey("content", "2026/08", id, "../../evil.sh?x=1"))
            .isEqualTo("content/2026/08/00000000-0000-0000-0000-000000000001")
        assertThat(AwsS3Client.safeSuffix("a.工具")).isEmpty()
    }

    @Test
    fun `aws s3 public read policy should only grant object get`() {
        val policy = AwsS3Client.publicReadPolicy("example-bucket")

        assertThat(policy)
            .contains("arn:aws:s3:::example-bucket/*")
            .contains("s3:GetObject")
            .doesNotContain("s3:PutObject")
    }

    @Test
    fun `aws s3 public origin should be absolute scheme host without path or bucket`() {
        val withDomain = AwsS3Client(
            ResourceProperties.AwsS3(
                endpoint = "http://127.0.0.1:9000",
                bucket = "b",
                domain = "https://assets.example.com"
            )
        )
        // domain 显式 → 取其 origin;port 443 不冗余
        assertThat(withDomain.publicOrigin()).isEqualTo("https://assets.example.com")

        val withDomainPath = AwsS3Client(
            ResourceProperties.AwsS3(
                endpoint = "http://127.0.0.1:9000",
                bucket = "b",
                domain = "http://assets.example.com:9000/sub"
            )
        )
        // path 剥掉、显式端口保留
        assertThat(withDomainPath.publicOrigin()).isEqualTo("http://assets.example.com:9000")

        val endpointOnly = AwsS3Client(
            ResourceProperties.AwsS3(endpoint = "http://127.0.0.1:9000", bucket = "b")
        )
        // domain 缺省 → endpoint origin(绝不能带桶段,双桶段是已验证的坑)
        assertThat(endpointOnly.publicOrigin()).isEqualTo("http://127.0.0.1:9000")

        val awsDefault = AwsS3Client(ResourceProperties.AwsS3(bucket = "b", region = "us-east-1"))
        // 云上 AWS S3(无 endpoint/domain)→ null,presigner 走默认端点
        assertThat(awsDefault.publicOrigin()).isNull()
    }

    @Test
    fun `aws s3 presign upload should sign locally into path-style url`() {
        val client = AwsS3Client(
            ResourceProperties.AwsS3(
                endpoint = "http://127.0.0.1:9000",
                region = "us-east-1",
                bucket = "example-bucket",
                accessKey = "example-access-key",
                accessSecret = "example-secret",
                domain = "https://cdn.example.com"
            )
        )

        val presigned = client.presignUpload("海报.PNG", "image/png", Duration.ofMinutes(10))

        // key 由后端规则生成:yyyy/MM/<uuid>.png
        assertThat(presigned.key).matches("""\d{4}/\d{2}/[0-9a-f-]{36}\.png""")
        // 入库 url = domain/key,与 objectUrl 一致
        assertThat(presigned.url).isEqualTo("https://cdn.example.com/${presigned.key}")

        // PUT 地址:path-style、origin/bucket/key 单桶段、含签名与有效期
        assertThat(presigned.uploadUrl)
            .startsWith("https://cdn.example.com/example-bucket/${presigned.key}?")
            .contains("X-Amz-Signature=")
            .contains("X-Amz-Expires=600")
            .doesNotContain("example-bucket/example-bucket")
        assertThat(presigned.expireAt).isAfter(Instant.now().plus(Duration.ofMinutes(9)))

        // 无原始文件名/contentType 也可签
        val bare = client.presignUpload()
        assertThat(bare.uploadUrl).startsWith("https://cdn.example.com/example-bucket/")
    }

    @Test
    fun `aws s3 presign should reject non absolute domain`() {
        val client = AwsS3Client(
            ResourceProperties.AwsS3(
                endpoint = "http://127.0.0.1:9000", bucket = "b",
                accessKey = "k", accessSecret = "s", domain = "assets.example.com"
            )
        )
        assertThatThrownBy { client.presignUpload("a.png") }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("绝对地址")
    }

    @Test
    fun `aws s3 presign should reject blank credentials`() {
        val client = AwsS3Client(
            ResourceProperties.AwsS3(endpoint = "http://127.0.0.1:9000", bucket = "b")
        )
        assertThatThrownBy { client.presignUpload("a.png") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("access-key")
    }

    @Test
    fun `aws s3 key and url roundtrip should honor configured domain`() {
        val client = AwsS3Client(
            ResourceProperties.AwsS3(
                endpoint = "http://127.0.0.1:9000",
                bucket = "example-bucket",
                domain = "https://cdn.example.com"
            )
        )

        // 裸 key → 当前 domain 拼 URL；存库归一 → 剥回 key（幂等）
        assertThat(client.objectUrl("2026/08/a.png")).isEqualTo("https://cdn.example.com/2026/08/a.png")
        assertThat(client.toKey("https://cdn.example.com/2026/08/a.png")).isEqualTo("2026/08/a.png")
        assertThat(client.toKey("2026/08/a.png")).isEqualTo("2026/08/a.png")

        // 非当前 domain 的 URL（旧域名/外域）：读路径不猜，原样返回；
        // 域名迁移走一次性数据替换（UPDATE ... SET url = replace(url, 旧前缀, 新前缀)）
        assertThat(client.toKey("http://127.0.0.1:9000/example-bucket/2026/08/a.png"))
            .isEqualTo("http://127.0.0.1:9000/example-bucket/2026/08/a.png")
        assertThat(client.objectUrl("http://127.0.0.1:9000/example-bucket/2026/08/a.png"))
            .isEqualTo("http://127.0.0.1:9000/example-bucket/2026/08/a.png")

        // 外域 URL：双向原样保留（历史全量 URL 兼容）
        assertThat(client.toKey("https://other.com/x/y.png")).isEqualTo("https://other.com/x/y.png")
        assertThat(client.objectUrl("https://other.com/x/y.png")).isEqualTo("https://other.com/x/y.png")

        // data:/blob: 等内联资源：双向原样保留，绝不拼前缀
        val dataUrl = "data:image/svg+xml;utf8,%3Csvg%3E"
        assertThat(client.toKey(dataUrl)).isEqualTo(dataUrl)
        assertThat(client.objectUrl(dataUrl)).isEqualTo(dataUrl)
    }

    @Test
    fun `aws s3 ensure bucket is best effort and never throws`() {
        val client = AwsS3Client(
            ResourceProperties.AwsS3(
                endpoint = "http://127.0.0.1:59999", // 无服务端口:不可达
                region = "us-east-1", bucket = "provision-test", accessKey = "k", accessSecret = "s"
            )
        )
        // 不可达 → false(留待懒自愈),不抛异常——开仓流程不被存储状态阻断
        assertThat(client.ensureBucket()).isFalse()
    }
}

package tech.zhenbei.unilibs.resource.service.aws

import org.slf4j.LoggerFactory
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.core.sync.RequestBody
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.S3Configuration
import software.amazon.awssdk.services.s3.model.*
import software.amazon.awssdk.services.s3.presigner.S3Presigner
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest
import tech.zhenbei.unilibs.resource.property.ResourceProperties
import tech.zhenbei.unilibs.resource.service.aws.domain.bo.AwsS3ObjectBO
import tech.zhenbei.unilibs.resource.service.aws.domain.bo.AwsS3PresignedUploadBO
import java.io.InputStream
import java.net.URI
import java.time.Duration
import java.time.Instant
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.*

/**
 * AWS S3 / S3 兼容对象存储客户端
 *
 * 除云上 AWS S3 外，同一套配置兼容自建 S3 服务（RustFS、MinIO 等）：
 * 配置 endpoint 即走 path-style 访问 + 自建服务适配（无桶级虚拟域名）。
 *
 * [ResourceProperties.AwsS3.domain] 决定对外 URL：默认 `endpoint/bucket`，
 * 有 CDN/独立域名时显式配置。存库、给前端的都是该绝对 URL，浏览器直连对象存储。
 *
 * bucket 自愈：首次使用时缺失则创建；[ResourceProperties.AwsS3.publicRead]
 * 为 true 时挂匿名只读策略（允许免签名 GET，素材公开访问语义）。
 *
 * @author zhenbei.tech
 * @since 2026-08-29
 */
class AwsS3Client(
    val awsS3Config: ResourceProperties.AwsS3
) {

    private val log = LoggerFactory.getLogger(AwsS3Client::class.java)

    /** S3 同步客户端：懒构造 —— 空配置时也要能正常装配进 Spring 容器 */
    private val s3: S3Client by lazy { buildS3() }

    private var bucketEnsured = false

    /** 配置是否齐全（endpoint/bucket 均非空）；未配置时客户端可注入但不可用 */
    val configured: Boolean
        get() = awsS3Config.endpoint.isNotBlank() && awsS3Config.bucket.isNotBlank()

    init {
        if (!configured) {
            log.warn("AwsS3Client 未配置完整（endpoint/bucket 为空），客户端不可用 —— 需要时请补全 unilibs.resource.aws-s3.*")
        }
    }

    private fun buildS3(): S3Client {
        val builder = S3Client.builder()
            .region(Region.of(awsS3Config.region.ifBlank { DEFAULT_REGION }))
            .credentialsProvider(
                StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(awsS3Config.accessKey, awsS3Config.accessSecret)
                )
            )
            // SDK v2 同步客户端需要显式 HTTP 实现；url-connection 最轻量、不引入 netty
            .httpClient(UrlConnectionHttpClient.builder().build())

        if (awsS3Config.endpoint.isNotBlank()) {
            builder
                .endpointOverride(URI.create(awsS3Config.endpoint.trimEnd('/')))
                // 自建 S3 没有 bucket.<endpoint> 虚拟域名解析，必须 path-style
                .forcePathStyle(true)
        }
        return builder.build()
    }

    /** 首次真实操作前做一次 bucket 自愈；对象存储暂时不可达不阻断（失败留待下次/操作时抛出） */
    @Synchronized
    private fun ensureReady() {
        if (bucketEnsured) {
            return
        }
        try {
            ensureBucketAndPolicy()
            bucketEnsured = true
        } catch (e: Exception) {
            log.warn("S3 bucket 初始化检查失败（{}），下次操作重试", e.message)
        }
    }

    /**
     * 显式确保本客户端绑定的桶存在（缺失则创建 + publicRead 挂匿名只读策略）。
     * 面向"平台代企业开仓"等主动建桶场景；不可达时返回 false 不抛出（懒自愈兜底）。
     */
    fun ensureBucket(): Boolean {
        require(configured) { NOT_CONFIGURED_MSG }
        return try {
            ensureBucketAndPolicy()
            bucketEnsured = true
            true
        } catch (e: Exception) {
            log.warn("S3 bucket 创建检查失败（{}），留待首次操作自愈", e.message)
            false
        }
    }

    /**
     * 上传字节内容，key 自动生成为 [prefix/]yyyy/MM/<uuid><安全后缀>
     */
    fun upload(
        bytes: ByteArray,
        originalName: String? = null,
        contentType: String? = null
    ): AwsS3ObjectBO {
        require(configured) { NOT_CONFIGURED_MSG }
        ensureReady()
        val key = buildObjectKey(awsS3Config.prefix, monthDir(), UUID.randomUUID(), originalName)
        s3.putObject(
            PutObjectRequest.builder()
                .bucket(awsS3Config.bucket)
                .key(key)
                .contentType(contentType)
                .build(),
            RequestBody.fromBytes(bytes)
        )
        return AwsS3ObjectBO(
            key = key,
            url = objectUrl(key),
            originalName = originalName,
            contentType = contentType,
            size = bytes.size.toLong()
        )
    }

    /**
     * 上传流内容（MultipartFile#getInputStream 等）；流由调用方关闭
     */
    fun upload(
        input: InputStream,
        originalName: String? = null,
        contentType: String? = null
    ): AwsS3ObjectBO = upload(input.readBytes(), originalName, contentType)

    /**
     * 归一化出库 value：完整 URL / 对象 key → 对象 key（存库形态）。
     *
     * 本域 URL（匹配 [domainBase]）剥成 key，换 CDN/域名时存量数据不受影响；
     * 外域 URL、`data:` 等带 scheme 的内联资源与裸 key 原样返回（幂等，历史数据兼容）。
     */
    fun toKey(urlOrKey: String): String {
        val value = urlOrKey.trim()
        if (value.isBlank() || !hasScheme(value)) {
            return value.trimStart('/')
        }
        val base = domainBase()
        return if (value.startsWith("$base/")) value.substring(base.length + 1) else value
    }

    /**
     * 对象 key / 已入库 URL → 公共访问绝对 URL。
     *
     * 裸 key 用当前 [domainBase] 拼接；本域 URL 按当前 domain 重拼（域名迁移语义）；
     * 外域 URL / `data:` 等内联资源原样返回。
     */
    fun objectUrl(keyOrUrl: String): String {
        val value = keyOrUrl.trim()
        if (value.isBlank()) {
            return value
        }
        if (hasScheme(value)) {
            val key = toKey(value)
            return if (key != value) composeUrl(domainBase(), key) else value
        }
        return composeUrl(domainBase(), value.trimStart('/'))
    }

    /**
     * 删除对象；key 兼容对象 key 与已入库完整 URL 两种形态
     */
    fun delete(key: String) {
        require(configured) { NOT_CONFIGURED_MSG }
        if (key.isBlank()) {
            return
        }
        ensureReady()
        s3.deleteObject(DeleteObjectRequest.builder().bucket(awsS3Config.bucket).key(toKey(key)).build())
    }

    /** 公共访问域名基址（末尾不带 /）：显式 domain 优先，默认 endpoint/bucket */
    fun domainBase(): String {
        val domain = awsS3Config.domain.trim()
        return when {
            domain.isNotEmpty() -> domain.trimEnd('/')
            awsS3Config.endpoint.isNotBlank() -> awsS3Config.endpoint.trimEnd('/') + "/" + awsS3Config.bucket
            else -> awsS3Config.bucket
        }
    }

    /**
     * presigner 用的公网 origin（scheme://host[:port]，不含任何路径/桶段）。
     *
     * [domainBase] 在 domain 缺省时会拼上桶段，直接当 presigner endpoint 会产生
     * `origin/bucket/bucket/key` 双桶段 URL——桶段必须由 SDK 按 path-style 规则自己拼。
     * 显式 domain 优先（与 objectUrl 同源），否则退 endpoint origin；云上 AWS S3
     * 无 endpoint/domain 时返回 null（presigner 走 AWS 默认端点）。
     */
    fun publicOrigin(): String? {
        val base = when {
            awsS3Config.domain.isNotBlank() -> awsS3Config.domain.trim()
            awsS3Config.endpoint.isNotBlank() -> awsS3Config.endpoint.trim()
            else -> return null
        }
        val uri = URI.create(base)
        if (uri.host.isNullOrBlank()) {
            error("aws-s3 domain/endpoint 必须是 scheme://host 形式的绝对地址: $base")
        }
        val port = uri.port
        val hostPort = if (port in 1..65535 && port != defaultPortOf(uri.scheme)) {
            "${uri.host}:$port"
        } else {
            uri.host
        }
        return "${uri.scheme}://$hostPort"
    }

    /**
     * 签发 presigned PUT 直传凭据：本地签名，不打对象存储网络。
     *
     * key 由后端规则生成（[prefix/]yyyy/MM/<uuid><安全后缀>），命名权不交给前端；
     * 浏览器以 PUT + 原 Content-Type 直传 [AwsS3PresignedUploadBO.uploadUrl]，
     * 签名即凭据，请求不得再带 Authorization。
     */
    fun presignUpload(
        originalName: String? = null,
        contentType: String? = null,
        expiry: Duration = awsS3Config.presignExpiry
    ): AwsS3PresignedUploadBO {
        require(configured) { NOT_CONFIGURED_MSG }
        require(!awsS3Config.accessKey.isNullOrBlank() && !awsS3Config.accessSecret.isNullOrBlank()) {
            "aws-s3 access-key/access-secret 未配置,无法签发直传凭据"
        }
        val key = buildObjectKey(awsS3Config.prefix, monthDir(), UUID.randomUUID(), originalName)
        val put = PutObjectRequest.builder()
            .bucket(awsS3Config.bucket)
            .key(key)
            .contentType(contentType)
            .build()
        val builder = S3Presigner.builder()
            .region(Region.of(awsS3Config.region.ifBlank { DEFAULT_REGION }))
            .credentialsProvider(
                StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(awsS3Config.accessKey, awsS3Config.accessSecret)
                )
            )
        publicOrigin()?.let {
            builder.endpointOverride(URI.create(it))
                // 自建 S3 无桶级虚拟域名解析,签名 URL 同样必须 path-style(桶段由 SDK 拼)
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
        }
        val presigner = builder.build()
        try {
            val request = PutObjectPresignRequest.builder()
                .signatureDuration(expiry)
                .putObjectRequest(put)
                .build()
            val presigned: PresignedPutObjectRequest = presigner.presignPutObject(request)
            return AwsS3PresignedUploadBO(
                key = key,
                url = objectUrl(key),
                uploadUrl = presigned.url().toString(),
                expireAt = Instant.now().plus(expiry)
            )
        } finally {
            presigner.close()
        }
    }

    /** scheme 默认端口（显式端口与默认相同时不冗余展示） */
    private fun defaultPortOf(scheme: String?): Int = when (scheme?.lowercase(Locale.ROOT)) {
        "http" -> 80
        "https" -> 443
        else -> -1
    }

    /** key 拼公共访问 URL */
    private fun composeUrl(base: String, key: String): String = "$base/$key"

    /** 是否带 URL scheme（http/https/data/blob…）；对象 key 永不含 scheme */
    private fun hasScheme(value: String): Boolean = SCHEME_REGEX.containsMatchIn(value)

    /**
     * bucket 自愈：缺失则创建；publicRead 时挂匿名只读策略（RustFS/MinIO/S3 通用语义）
     */
    private fun ensureBucketAndPolicy() {
        val exists = try {
            s3.headBucket(HeadBucketRequest.builder().bucket(awsS3Config.bucket).build())
            true
        } catch (e: software.amazon.awssdk.services.s3.model.NoSuchBucketException) {
            false
        } catch (e: software.amazon.awssdk.services.s3.model.S3Exception) {
            e.statusCode() == 404
        }
        if (!exists) {
            try {
                s3.createBucket(CreateBucketRequest.builder().bucket(awsS3Config.bucket).build())
                log.info("S3 bucket 已创建: {}", awsS3Config.bucket)
            } catch (e: BucketAlreadyExistsException) {
                log.warn("S3 bucket 已被他人占用: {}", awsS3Config.bucket)
            } catch (e: BucketAlreadyOwnedByYouException) {
                // 并发/重复启动下的良性竞争
            }
        }
        if (awsS3Config.publicRead) {
            try {
                s3.putBucketPolicy(
                    PutBucketPolicyRequest.builder()
                        .bucket(awsS3Config.bucket)
                        .policy(publicReadPolicy(awsS3Config.bucket))
                        .build()
                )
            } catch (e: Exception) {
                log.warn("S3 bucket 匿名只读策略挂载失败（对象将不可免签名直读）: {}", e.message)
            }
        }
    }

    companion object {

        private const val DEFAULT_REGION = "us-east-1"

        /** scheme 形如 `xxx:` 或 `xxx://`（字母开头，后跟字母数字 + . -） */
        private val SCHEME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")

        private const val NOT_CONFIGURED_MSG =
            "unilibs.resource.aws-s3 未配置完整（endpoint/bucket 为空），无法操作对象存储"

        private val MONTH_DIR: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy/MM")

        fun monthDir(): String = YearMonth.now().format(MONTH_DIR)

        /**
         * 对象 key：[prefix/]yyyy/MM/<uuid><安全后缀>；后缀仅接受 .字母数字（≤10 位），
         * 原文件名的路径穿越/非法字符整体丢弃
         */
        fun buildObjectKey(prefix: String, monthDir: String, id: UUID, originalName: String?): String {
            val normalizedPrefix = when {
                prefix.isBlank() -> ""
                prefix.endsWith("/") -> prefix
                else -> "$prefix/"
            }
            return normalizedPrefix + monthDir + "/" + id + safeSuffix(originalName)
        }

        fun safeSuffix(originalName: String?): String {
            if (originalName == null) {
                return ""
            }
            val dot = originalName.lastIndexOf('.')
            if (dot < 0) {
                return ""
            }
            val suffix = originalName.substring(dot).lowercase(Locale.ROOT)
            return if (Regex("\\.[a-z0-9]{1,10}").matches(suffix)) suffix else ""
        }

        /** 匿名只读桶策略：允许任意主体 GET 桶内对象（不可列举） */
        fun publicReadPolicy(bucket: String): String = """
            {
              "Version": "2012-10-17",
              "Statement": [
                {
                  "Sid": "PublicRead",
                  "Effect": "Allow",
                  "Principal": "*",
                  "Action": ["s3:GetObject"],
                  "Resource": ["arn:aws:s3:::$bucket/*"]
                }
              ]
            }
        """.trimIndent()
    }
}

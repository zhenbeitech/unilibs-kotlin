# Unilibs Resource Spring Boot Starter

云存储资源管理模块，提供统一的文件上传、下载和管理接口，支持七牛云、阿里云OSS、腾讯云COS、AWS S3（含 RustFS / MinIO 等自建 S3
兼容存储）等主流对象存储服务。

## ⚠️ 重要说明

**七牛云 / 阿里云 / 腾讯云为接口存根实现版本**，提供了完整的接口定义和配置管理，但需要在具体项目中集成真实的云存储SDK；
**AWS S3（`AwsS3Client`）为真实实现**，可直接使用。

## 特性

- 🌥️ **多云支持**：统一接口支持七牛云、阿里云OSS、腾讯云COS、AWS S3（RustFS / MinIO 等自建 S3 兼容存储）
- 🔧 **配置驱动**：通过配置文件灵活切换不同云存储服务
- 🚀 **开箱即用**：Spring Boot 自动配置，零代码启动
- 📝 **接口统一**：标准化的文件操作接口，便于切换存储服务
- 🛡️ **安全认证**：支持STS临时凭证、签名URL等安全机制
- 📊 **类型安全**：完整的Kotlin类型定义和空安全支持

## 快速开始

### 1. 添加依赖

```kotlin
dependencies {
    implementation("tech.zhenbei:unilibs-resource-spring-boot-starter:2.7.2")
    
    // 根据使用的云服务添加对应的SDK依赖
    implementation("com.qiniu:qiniu-java-sdk:[版本号]")           // 七牛云
    implementation("com.aliyun.oss:aliyun-sdk-oss:[版本号]")      // 阿里云OSS
    implementation("com.qcloud:cos_api:[版本号]")                 // 腾讯云COS
}
```

### 2. 配置云存储

```yaml
unilibs:
  resource:
    # 七牛云配置
    qiniu:
      access-key: "your-access-key"
      secret-key: "your-secret-key"
      bucket: "your-bucket"
      domain: "https://your-domain.com"
      expires: 3600
      
    # 阿里云OSS配置
    aliyun-oss:
      region: "oss-cn-hangzhou"
      bucket: "your-bucket"
      domain: "https://your-bucket.oss-cn-hangzhou.aliyuncs.com"
      
    # 阿里云STS配置
    aliyun-sts:
      access-key: "your-access-key"
      access-secret: "your-access-secret"
      role-arn: "acs:ram::your-account:role/your-role"
      role-session-name: "your-session-name"
      duration-seconds: 3600
      
    # 腾讯云COS配置
    tencent-cos:
      access-key: "your-secret-id"
      access-secret: "your-secret-key"
      region: "ap-beijing"
      bucket: "your-bucket"
      domain: "https://your-bucket.cos.ap-beijing.myqcloud.com"

    # AWS S3 / S3 兼容对象存储（RustFS、MinIO 等自建 S3 同用此配置；AwsS3Client 为真实实现）
    aws-s3:
      endpoint: "http://127.0.0.1:9000"     # 自建 S3 API 地址；云上 AWS S3 留空
      region: "us-east-1"
      access-key: "your-access-key"
      access-secret: "your-access-secret"
      bucket: "your-bucket"
      # domain: "https://cdn.example.com"   # 公共访问域名基址，默认 endpoint/bucket
      # prefix: "content/"                  # 对象 key 前缀（多应用共用桶时隔离）
      public-read: true                     # 桶匿名只读策略（<img> 免签名直读）
```

### AWS S3 / RustFS 使用示例（真实实现）

```kotlin
@RestController
@RequestMapping("/api/files")
class FileController(private val awsS3Client: AwsS3Client) {

    /** multipart 上传，返回 { key, url }，url 可直接存库/给前端 <img> */
    @PostMapping("/upload")
    fun upload(@RequestParam("file") file: MultipartFile): AwsS3ObjectBO =
        awsS3Client.upload(file.inputStream, file.originalFilename, file.contentType)

    @DeleteMapping
    fun delete(@RequestParam key: String) = awsS3Client.delete(key)
}
```

行为说明：

- `endpoint` 配置即走 path-style + 自建 S3 适配（RustFS / MinIO 无桶级虚拟域名）；云上 AWS S3 留空 endpoint。
- 首次使用自愈：bucket 缺失自动创建；`public-read: true` 时挂匿名只读桶策略（免签名 GET）。
- 对象 key：`[prefix/]yyyy/MM/<uuid><安全后缀>`，原始文件名的路径穿越/非法后缀自动丢弃。
- 对象存储暂不可达不阻断应用启动（懒连接 + 桶自愈失败降级，首次操作时再暴露错误）。

### 3. 基本使用（需要集成真实SDK）

```kotlin
@RestController
@RequestMapping("/api/files")
class FileController {

    @Autowired
    private lateinit var qiniuService: QiniuService
    
    @Autowired
    private lateinit var aliyunOssClient: AliyunOssClient
    
    @Autowired
    private lateinit var tencentCosClient: TencentCosClient

    /**
     * 上传文件到七牛云
     */
    @PostMapping("/upload/qiniu")
    fun uploadToQiniu(@RequestParam("file") file: MultipartFile): ResponseEntity<String> {
        // 注意：当前为存根实现，需要集成真实的七牛SDK
        val fileUrl = qiniuService.uploadFile(file)
        return ResponseEntity.ok(fileUrl)
    }
    
    /**
     * 获取七牛云上传Token
     */
    @GetMapping("/qiniu/token")
    fun getQiniuToken(): ResponseEntity<Any> {
        val token = qiniuService.qiniuClient.getToken()
        return ResponseEntity.ok(token)
    }
    
    /**
     * 获取阿里云STS Token
     */
    @GetMapping("/aliyun/sts-token")
    fun getAliyunStsToken(): ResponseEntity<Any> {
        val tokenBO = aliyunOssClient.getStsToken()
        return ResponseEntity.ok(tokenBO)
    }
    
    /**
     * 上传Base64图片
     */
    @PostMapping("/upload/base64")
    fun uploadBase64(@RequestBody request: Base64UploadRequest): ResponseEntity<String> {
        val fileUrl = qiniuService.uploadBase64(request.base64Data)
        return ResponseEntity.ok(fileUrl)
    }
}

data class Base64UploadRequest(
    val base64Data: String,
    val fileName: String? = null
)
```

## API 说明

### QiniuService（七牛云服务）

| 方法                          | 描述           | 参数                   | 返回值            |
|-------------------------------|----------------|------------------------|-------------------|
| `getDomain()`                 | 获取CDN域名    | -                      | String            |
| `uploadFile(file, path?)`     | 上传文件       | MultipartFile, String? | String(文件URL)   |
| `uploadInputStream(stream)`   | 上传输入流     | InputStream            | String(文件URL)   |
| `uploadBase64(base64, path?)` | 上传Base64数据 | String, String?        | String(文件URL)   |
| `upload(file)`                | 上传本地文件   | File                   | String(文件URL)   |
| `webFileToQiniu(url)`         | 网络资源转存   | String                 | String(新文件URL) |

### QiniuClient（七牛云客户端）

| 方法                           | 描述              | 参数                | 返回值       |
|--------------------------------|-------------------|---------------------|--------------|
| `getToken()`                   | 获取上传Token     | -                   | QiniuTokenBO |
| `upload(localPath)`            | 上传本地文件      | String              | MockResponse |
| `uploadCustomKey(stream, key)` | 使用自定义key上传 | InputStream, String | MockResponse |

### AliyunOssClient（阿里云OSS客户端）

| 方法                  | 描述              | 参数 | 返回值              |
|-----------------------|-------------------|------|---------------------|
| `getStsToken()`       | 获取STS临时凭证   | -    | AliyunOssTokenBO    |
| `toTokenBO(response)` | 转换响应为TokenBO | T    | AliyunOssTokenBO<T> |

### TencentCosClient（腾讯云COS客户端）

| 方法                                    | 描述           | 参数                                     | 返回值              |
|-----------------------------------------|----------------|------------------------------------------|---------------------|
| `putObject(key, stream, metadata?)`     | 上传对象       | String, InputStream, MockObjectMetadata? | MockPutObjectResult |
| `generatePresignedUrl(key, expiration)` | 生成预签名URL  | String, Date                             | URL                 |
| `getBucketName()`                       | 获取存储桶名称 | -                                        | String              |
| `getBucketDomain()`                     | 获取存储桶域名 | -                                        | String              |

## 配置属性

### 七牛云配置 (`unilibs.resource.qiniu`)

| 属性          | 类型             | 默认值 | 描述                |
|---------------|------------------|--------|---------------------|
| `access-key`  | String           | ""     | 访问密钥            |
| `secret-key`  | String           | ""     | 密钥                |
| `bucket`      | String           | ""     | 存储空间名称        |
| `domain`      | String           | ""     | CDN域名             |
| `key`         | String           | ""     | 默认文件key         |
| `expires`     | Long             | 3600   | Token过期时间（秒） |
| `url-list`    | List<String>     | []     | 上传地址列表        |
| `return-body` | Map<String, Any> | {}     | 自定义返回内容      |

### 阿里云OSS配置 (`unilibs.resource.aliyun-oss`)

| 属性     | 类型   | 默认值 | 描述         |
|----------|--------|--------|--------------|
| `region` | String | ""     | 地域         |
| `bucket` | String | ""     | 存储空间名称 |
| `domain` | String | ""     | 访问域名     |

### 阿里云STS配置 (`unilibs.resource.aliyun-sts`)

| 属性                | 类型             | 默认值 | 描述             |
|---------------------|------------------|--------|------------------|
| `access-key`        | String           | ""     | 访问密钥ID       |
| `access-secret`     | String           | ""     | 访问密钥Secret   |
| `endpoint`          | String           | ""     | 服务端点         |
| `role-arn`          | String           | ""     | 角色ARN          |
| `role-session-name` | String           | ""     | 会话名称         |
| `duration-seconds`  | Long             | 3600   | 凭证有效期（秒） |
| `policy`            | Map<String, Any> | {}     | 权限策略         |

### 腾讯云COS配置 (`unilibs.resource.tencent-cos`)

| 属性            | 类型   | 默认值 | 描述       |
|-----------------|--------|--------|------------|
| `access-key`    | String | ""     | SecretId   |
| `access-secret` | String | ""     | SecretKey  |
| `region`        | String | ""     | 地域       |
| `bucket`        | String | ""     | 存储桶名称 |
| `domain`        | String | ""     | 访问域名   |

## 实现说明

### 当前实现

- ✅ **完整的接口定义**：提供了所有云存储服务的接口规范
- ✅ **配置管理**：完整的配置属性类和自动配置
- ✅ **类型安全**：Kotlin数据类和空安全检查
- ✅ **Spring Boot集成**：自动配置和依赖注入
- ⚠️ **存根实现**：目前为模拟实现，返回测试数据

### 生产环境集成

要在生产环境使用，需要：

1. **添加真实SDK依赖**
2. **替换存根实现**：用真实的SDK调用替换当前的模拟方法
3. **错误处理**：添加完善的异常处理机制
4. **日志记录**：完善的操作日志和监控

### 集成示例

```kotlin
// 替换QiniuClient中的存根方法
class QiniuClient(val qiniuConfig: ResourceProperties.Qiniu) {
    
    private val auth = Auth.create(qiniuConfig.accessKey, qiniuConfig.secretKey)
    
    fun upload(localFilePath: String): Response {
        val uploadManager = UploadManager(Configuration(Zone.autoZone()))
        val token = auth.uploadToken(qiniuConfig.bucket)
        return uploadManager.put(localFilePath, null, token)
    }
    
    // 其他方法的真实实现...
}
```

## 依赖

- Spring Boot 3.5.4+
- Jackson（JSON处理）
- OkHttp（HTTP客户端）
- Apache Tika（文件类型检测）
- 各云服务商SDK（需要手动添加）

## 版本兼容性

- Java 21+
- Kotlin 2.1.20+
- Spring Boot 3.5.4+
- Jakarta EE 9+

## 许可证

本项目采用 Apache License 2.0 许可证。

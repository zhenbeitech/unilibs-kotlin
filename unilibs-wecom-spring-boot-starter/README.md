# Unilibs WeCom Spring Boot Starter

企业微信集成模块，提供企业微信API的统一接口封装，支持用户管理、部门管理、消息发送、OAuth2认证等功能。

## ⚠️ 重要说明

**本模块为接口存根实现版本**，提供了完整的接口定义和Spring Boot自动配置，但需要在具体项目中集成真实的企业微信SDK。

## 特性

- 🏢 **企业管理**：统一接口支持用户管理、部门管理等企业功能
- 🔐 **OAuth2认证**：完整的企业微信OAuth2授权流程支持
- 📩 **消息推送**：支持文本、图片、文件等多种消息类型
- 🔧 **Spring Boot集成**：自动配置和依赖注入，开箱即用
- 📊 **类型安全**：完整的Kotlin类型定义和空安全支持
- 🚀 **扩展友好**：基于接口设计，便于扩展和自定义实现

## 快速开始

### 1. 添加依赖

```kotlin
dependencies {
    implementation("tech.zhenbei:unilibs-wecom-spring-boot-starter:2.7.2")
    
    // 根据需要添加企业微信SDK依赖
    implementation("com.github.binarywang:weixin-java-cp:[版本号]")
}
```

### 2. 配置企业微信

```yaml
unilibs:
  wecom:
    corp-id: "your-corp-id"
    corp-secret: "your-corp-secret"
    agent-id: 1000001
    token: "your-token"
    aes-key: "your-aes-key"
    oauth2redirect-uri: "http://your-domain.com/wecom/callback"
```

### 3. 基本使用（需要集成真实SDK）

```kotlin
@RestController
@RequestMapping("/api/wecom")
class WecomController {

    @Autowired
    private lateinit var wecomService: IUniWecomService
    
    @Autowired
    private lateinit var oauth2Service: IWecomSaasOAuth2Service

    /**
     * 获取访问Token
     */
    @GetMapping("/access-token")
    fun getAccessToken(): ResponseEntity<String> {
        // 注意：当前为存根实现，需要集成真实的企业微信SDK
        val accessToken = wecomService.getAccessToken()
        return ResponseEntity.ok(accessToken)
    }
    
    /**
     * 企业微信OAuth2授权
     */
    @GetMapping("/auth")
    fun authorize(@RequestParam redirectUri: String, @RequestParam state: String): ResponseEntity<String> {
        val authUrl = oauth2Service.buildAuthorizationUrl(redirectUri, state)
        return ResponseEntity.ok(authUrl)
    }
    
    /**
     * OAuth2回调处理
     */
    @GetMapping("/callback")
    fun callback(@RequestParam code: String): ResponseEntity<Any> {
        val userInfo = oauth2Service.getUserInfo(code)
        return ResponseEntity.ok(userInfo)
    }
    
    /**
     * 发送企业微信消息
     */
    @PostMapping("/send-message")
    fun sendMessage(@RequestBody request: MessageRequest): ResponseEntity<String> {
        val message = WecomMessage(
            touser = request.touser,
            msgtype = "text",
            agentid = request.agentid,
            content = request.content
        )
        val messageId = wecomService.sendMessage(message)
        return ResponseEntity.ok(messageId)
    }
    
    /**
     * 获取部门列表
     */
    @GetMapping("/departments")
    fun getDepartments(@RequestParam(required = false) id: Int?): ResponseEntity<List<WecomDepartment>> {
        val departments = wecomService.getDepartmentList(id)
        return ResponseEntity.ok(departments)
    }
    
    /**
     * 获取用户列表
     */
    @GetMapping("/users")
    fun getUsers(@RequestParam departmentId: Int, @RequestParam(defaultValue = "false") fetchChild: Boolean): ResponseEntity<List<WecomUser>> {
        val users = wecomService.getUserList(departmentId, fetchChild)
        return ResponseEntity.ok(users)
    }
    
    /**
     * 创建用户
     */
    @PostMapping("/users")
    fun createUser(@RequestBody user: WecomUser): ResponseEntity<String> {
        val result = wecomService.createUser(user)
        return ResponseEntity.ok(result)
    }
}

data class MessageRequest(
    val touser: String,
    val agentid: Int,
    val content: String
)
```

## API 说明

### IUniWecomService（企业微信服务）

| 方法                                    | 描述                 | 参数            | 返回值                |
|-----------------------------------------|----------------------|-----------------|-----------------------|
| `getAccessToken()`                      | 获取访问Token        | -               | String?               |
| `getUserInfo(code)`                     | 根据code获取用户信息 | String          | WecomUserInfo?        |
| `sendMessage(message)`                  | 发送消息             | WecomMessage    | String?               |
| `createDepartment(department)`          | 创建部门             | WecomDepartment | String?               |
| `getDepartmentList(departmentId?)`      | 获取部门列表         | Int?            | List<WecomDepartment> |
| `createUser(user)`                      | 创建用户             | WecomUser       | String?               |
| `getUserList(departmentId, fetchChild)` | 获取用户列表         | Int, Boolean    | List<WecomUser>       |

### IWecomSaasOAuth2Service（OAuth2服务）

| 方法                                               | 描述                     | 参数                   | 返回值           |
|----------------------------------------------------|--------------------------|------------------------|------------------|
| `buildAuthorizationUrl(state)`                     | 构造OAuth2授权URL        | String                 | String           |
| `buildAuthorizationUrl(redirectUri, state)`        | 构造OAuth2授权URL        | String, String         | String           |
| `buildAuthorizationUrl(redirectUri, state, scope)` | 构造OAuth2授权URL        | String, String, String | String           |
| `getUserInfo(code)`                                | 获取用户信息             | String                 | WecomUserInfo?   |
| `getUserInfo(agentId, code)`                       | 获取用户信息（指定应用） | Int, String            | WecomUserInfo?   |
| `getSchoolUserInfo(code)`                          | 获取家校用户信息         | String                 | WecomUserInfo?   |
| `getUserDetail(userTicket)`                        | 获取用户详情             | String                 | WecomUserDetail? |

## 数据模型

### WecomUserInfo（用户信息）

```kotlin
data class WecomUserInfo(
    var userId: String? = null,
    var deviceId: String? = null,
    var userTicket: String? = null,
    var expiresIn: Int? = null,
    var openId: String? = null
)
```

### WecomUser（用户）

```kotlin
data class WecomUser(
    var userid: String? = null,
    var name: String? = null,
    var alias: String? = null,
    var mobile: String? = null,
    var department: List<Int> = emptyList(),
    var position: String? = null,
    var gender: String? = null,
    var email: String? = null,
    var isLeaderInDept: List<Int> = emptyList(),
    var enable: Int = 1,
    var avatar: String? = null,
    var telephone: String? = null,
    var address: String? = null
)
```

### WecomDepartment（部门）

```kotlin
data class WecomDepartment(
    var id: Int? = null,
    var name: String? = null,
    var nameEn: String? = null,
    var parentid: Int = 1,
    var order: Int = 0
)
```

### WecomMessage（消息）

```kotlin
data class WecomMessage(
    var touser: String? = null,
    var toparty: String? = null,
    var totag: String? = null,
    var msgtype: String = "text",
    var agentid: Int = 0,
    var content: String? = null,
    var safe: Int = 0
)
```

## 配置属性

| 属性名                             | 类型   | 默认值 | 描述             |
|------------------------------------|--------|--------|------------------|
| `unilibs.wecom.corp-id`            | String | ""     | 企业ID           |
| `unilibs.wecom.corp-secret`        | String | ""     | 应用的Secret     |
| `unilibs.wecom.agent-id`           | Int    | 0      | 应用ID           |
| `unilibs.wecom.token`              | String | ""     | Token            |
| `unilibs.wecom.aes-key`            | String | ""     | EncodingAESKey   |
| `unilibs.wecom.oauth2redirect-uri` | String | ""     | OAuth2重定向地址 |

## 实现说明

### 当前实现

- ✅ **完整的接口定义**：提供了企业微信各服务的接口规范
- ✅ **配置管理**：完整的配置属性类和自动配置
- ✅ **Spring Boot集成**：自动配置和依赖注入
- ✅ **类型安全**：Kotlin数据类和空安全检查
- ⚠️ **存根实现**：目前为模拟实现，返回测试数据

### 生产环境集成

要在生产环境使用，需要：

1. **添加真实SDK依赖**
2. **配置企业微信应用信息**：企业ID、应用Secret、应用ID等
3. **替换存根实现**：用真实的SDK调用替换当前的模拟方法
4. **完善错误处理**：添加完善的异常处理机制
5. **消息加解密**：实现消息的加解密功能

### 集成示例

```kotlin
// 替换UniWecomServiceImpl中的存根方法
@Component
class UniWecomServiceImpl(
    private val wxCpService: WxCpService  // 注入真实的企业微信SDK服务
) : IUniWecomService {
    
    override fun getAccessToken(): String? {
        return wxCpService.accessToken
    }
    
    override fun getUserInfo(code: String): WecomUserInfo? {
        val oauth2UserInfo = wxCpService.oAuth2Service.getUserInfo(code)
        return WecomUserInfo(
            userId = oauth2UserInfo.userId,
            deviceId = oauth2UserInfo.deviceId,
            userTicket = oauth2UserInfo.userTicket,
            expiresIn = oauth2UserInfo.expiresIn,
            openId = oauth2UserInfo.openId
        )
    }
    
    // 其他方法的真实实现...
}
```

## 依赖

- Spring Boot 3.5.4+
- Jackson（JSON处理）
- OkHttp（HTTP客户端）
- 企业微信Java SDK（需要手动添加）

## 版本兼容性

- Java 21+
- Kotlin 2.1.20+
- Spring Boot 3.5.4+
- Jakarta EE 9+

## 许可证

本项目采用 Apache License 2.0 许可证。

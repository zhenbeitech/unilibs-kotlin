# Unilibs WeChat Spring Boot Starter

微信生态集成模块，提供微信公众号、小程序、支付等服务的统一接口封装。

## ⚠️ 重要说明

**本模块为接口存根实现版本**，提供了完整的接口定义和Spring Boot自动配置，但需要在具体项目中集成真实的微信SDK。

## 命名规范

微信家族词根命名规范：

- `wechat` 微信（家族统称）· `wecom` 企业微信 · `weapp` 微信小程序 · `wemp` 微信公众号 · `wechatpay` 微信支付（复合词连写，不驼峰——
  `Wechatpay` 而非 `WechatPay`）；
- 公众号服务号/订阅号不另造词根，统称 `wemp`，代码内以 `WempAccountTypeEnum`（`service` / `subscription`）判别；
- `WxMpService` / `WxMaService` / `WxPayService` 等为 WxJava 上游类型名，不在规范管辖内。

## 特性

- 📱 **多平台支持**：统一接口支持微信公众号、小程序、支付等服务
- 🔧 **Spring Boot集成**：自动配置和依赖注入，开箱即用
- 🛡️ **接口统一**：标准化的微信服务接口，便于切换和维护
- 📊 **类型安全**：完整的Kotlin类型定义和空安全支持
- 🚀 **扩展友好**：基于接口设计，便于扩展和自定义实现

## 快速开始

### 1. 添加依赖

```kotlin
dependencies {
    implementation("tech.zhenbei:unilibs-wechat-spring-boot-starter:[版本号]")
    
    // 根据使用的微信服务添加对应的SDK依赖
    implementation("com.github.binarywang:weixin-java-mp:[版本号]")        // 公众号
    implementation("com.github.binarywang:weixin-java-miniapp:[版本号]")    // 小程序
    implementation("com.github.binarywang:weixin-java-open:[版本号]")       // 开放平台
    implementation("com.github.binarywang:weixin-java-pay:[版本号]")        // 支付
}
```

### 2. 基本使用（需要集成真实SDK）

```kotlin
@RestController
@RequestMapping("/api/wechat")
class WechatController {

    @Autowired
    private lateinit var wempService: IUniWechatWempService
    
    @Autowired
    private lateinit var weappService: IUniWechatWeappService
    
    @Autowired
    private lateinit var wechatpayService: IUniWechatpayService

    /**
     * 获取公众号访问Token
     */
    @GetMapping("/mp/access-token")
    fun getMpAccessToken(): ResponseEntity<String> {
        // 注意：当前为存根实现，需要集成真实的微信SDK
        val accessToken = wempService.getAccessToken()
        return ResponseEntity.ok(accessToken)
    }
    
    /**
     * 发送公众号模板消息
     */
    @PostMapping("/mp/template-message")
    fun sendTemplateMessage(@RequestBody request: TemplateMessageRequest): ResponseEntity<String> {
        val messageId = wempService.sendTemplateMessage(
            request.openid, 
            request.templateId, 
            request.data
        )
        return ResponseEntity.ok(messageId)
    }
    
    /**
     * 小程序登录
     */
    @PostMapping("/miniapp/login")
    fun miniappLogin(@RequestBody request: MiniappLoginRequest): ResponseEntity<Any> {
        val sessionInfo = weappService.jsCode2SessionInfo(request.jsCode)
        return ResponseEntity.ok(sessionInfo)
    }
    
    /**
     * 获取小程序码
     */
    @GetMapping("/miniapp/wxacode")
    fun getWxacode(@RequestParam scene: String, @RequestParam page: String?): ResponseEntity<ByteArray> {
        val wxacode = weappService.getWxacodeUnlimit(scene, page)
        return ResponseEntity.ok()
            .header("Content-Type", "image/jpeg")
            .body(wxacode)
    }
    
    /**
     * 微信支付统一下单
     */
    @PostMapping("/pay/unifiedorder")
    fun unifiedOrder(@RequestBody orderInfo: Map<String, Any>): ResponseEntity<Any> {
        val result = wechatpayService.unifiedOrder(orderInfo)
        return ResponseEntity.ok(result)
    }
    
    /**
     * 查询支付订单
     */
    @GetMapping("/pay/query/{outTradeNo}")
    fun queryOrder(@PathVariable outTradeNo: String): ResponseEntity<Any> {
        val result = wechatpayService.queryOrder(outTradeNo)
        return ResponseEntity.ok(result)
    }
}

data class TemplateMessageRequest(
    val openid: String,
    val templateId: String,
    val data: Map<String, Any>
)

data class MiniappLoginRequest(
    val jsCode: String
)
```

## API 说明

### IUniWechatWempService（微信公众号服务）

| 方法                                            | 描述              | 参数                             | 返回值            |
|-------------------------------------------------|-------------------|----------------------------------|-------------------|
| `getAccessToken()`                              | 获取访问Token     | -                                | String?           |
| `getJsapiTicket()`                              | 获取JS API Ticket | -                                | String?           |
| `sendTemplateMessage(openid, templateId, data)` | 发送模板消息      | String, String, Map<String, Any> | String?           |
| `createMenu(menuJson)`                          | 创建菜单          | String                           | Boolean           |
| `getUserInfo(openid)`                           | 获取用户信息      | String                           | Map<String, Any>? |

### IUniWechatWeappService（微信小程序服务）

| 方法                                             | 描述               | 参数                             | 返回值            |
|--------------------------------------------------|--------------------|----------------------------------|-------------------|
| `getAccessToken()`                               | 获取访问Token      | -                                | String?           |
| `jsCode2SessionInfo(jsCode)`                     | 小程序登录凭证校验 | String                           | Map<String, Any>? |
| `getWxacodeUnlimit(scene, page?)`                | 获取小程序码       | String, String?                  | ByteArray?        |
| `sendSubscribeMessage(openid, templateId, data)` | 发送订阅消息       | String, String, Map<String, Any> | String?           |
| `getUserInfo(openid)`                            | 获取用户信息       | String                           | Map<String, Any>? |

### IUniWechatpayService（微信支付服务）

| 方法                       | 描述     | 参数             | 返回值            |
|----------------------------|----------|------------------|-------------------|
| `unifiedOrder(orderInfo)`  | 统一下单 | Map<String, Any> | Map<String, Any>? |
| `queryOrder(outTradeNo)`   | 查询订单 | String           | Map<String, Any>? |
| `refund(refundInfo)`       | 申请退款 | Map<String, Any> | Map<String, Any>? |
| `queryRefund(outRefundNo)` | 查询退款 | String           | Map<String, Any>? |
| `verifySignature(xmlData)` | 验证签名 | String           | Boolean           |

## 域对象

### RedirectUrlBO（重定向URL业务对象）

```kotlin
data class RedirectUrlBO(
    var url: String? = null
)
```

### WempAccountTypeEnum（公众号帐号类型判别）

`wemp` 统称公众号，服务号/订阅号由 `type` 字段判别（微信官方 accountType 原始码 0/1 均归订阅号、2 归服务号）：

```kotlin
enum class WempAccountTypeEnum(val value: String) {
    SUBSCRIPTION("subscription"),
    SERVICE("service")
}

// WempAuthBO / WempAuth2DTO 的 type 字段即该枚举类型
```

## 实现说明

### 当前实现

- ✅ **完整的接口定义**：提供了微信各服务的接口规范
- ✅ **Spring Boot集成**：自动配置和依赖注入
- ✅ **类型安全**：Kotlin数据类和空安全检查
- ⚠️ **存根实现**：目前为模拟实现，返回测试数据

### 生产环境集成

要在生产环境使用，需要：

1. **添加真实SDK依赖**
2. **配置微信应用信息**：AppID、AppSecret、商户号等
3. **替换存根实现**：用真实的SDK调用替换当前的模拟方法
4. **完善配置管理**：添加微信应用配置属性类
5. **错误处理**：添加完善的异常处理机制

### 集成示例

```kotlin
// 替换UniWechatWempServiceImpl中的存根方法
@Component
class UniWechatWempServiceImpl(
    private val wxMpService: WxMpService  // 注入真实的微信SDK服务
) : IUniWechatWempService {
    
    override fun getAccessToken(): String? {
        return wxMpService.accessToken
    }
    
    override fun sendTemplateMessage(openid: String, templateId: String, data: Map<String, Any>): String? {
        val templateMessage = WxMpTemplateMessage.builder()
            .toUser(openid)
            .templateId(templateId)
            .data(convertToWxMpTemplateData(data))
            .build()
        return wxMpService.templateMsgService.sendTemplateMsg(templateMessage)
    }
    
    // 其他方法的真实实现...
}
```

### 配置示例

```yaml
# 微信配置（需要添加配置属性类）
wechat:
  wemp:
    app-id: "your-wemp-appid"
    secret: "your-wemp-secret"
    token: "your-wemp-token"
    aes-key: "your-wemp-aes-key"
  weapp:
    app-id: "your-weapp-appid"
    secret: "your-weapp-secret"
  wechatpay:
    mch-id: "your-mch-id"
    mch-key: "your-mch-key"
    cert-path: "classpath:wechat/cert.p12"
```

## 依赖

- Spring Boot 3.5.4+
- Jackson（JSON处理）
- OkHttp（HTTP客户端）
- 微信Java SDK（需要手动添加）

## 版本兼容性

- Java 21+
- Kotlin 2.1.20+
- Spring Boot 3.5.4+
- Jakarta EE 9+

## 许可证

本项目采用 Apache License 2.0 许可证。

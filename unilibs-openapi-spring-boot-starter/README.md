# Unilibs OpenAPI Spring Boot Starter

基于 SpringDoc 的 OpenAPI 文档自动配置模块，为 Spring Boot 应用提供 API 文档功能。

## 特性

- 自动配置 OpenAPI 文档
- 支持 JWT Bearer Token 认证
- 可配置的 API 文档信息（标题、描述、版本等）
- 完全兼容 Jakarta EE（Spring Boot 4.x）

## 快速开始

### 1. 添加依赖

```kotlin
dependencies {
    implementation("tech.zhenbei:unilibs-openapi-spring-boot-starter:3.0.2")
}
```

### 2. 配置属性（可选）

```yaml
unilibs:
  openapi:
    title: "我的 API 文档"
    description: "RESTful API 接口文档"
    version: "1.0.0"
    author: "开发团队"
    email: "dev@example.com"
    terms-of-service-url: "https://example.com/terms"
    license: "Apache 2.0"
    license-url: "https://www.apache.org/licenses/LICENSE-2.0"
```

### 3. 访问文档

启动应用后，访问以下 URL：

- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`

### 4. 在 Controller 中使用

```kotlin
@RestController
@RequestMapping("/api/users")
@Tag(name = "用户管理", description = "用户相关操作")
class UserController {

    @GetMapping("/{id}")
    @Operation(summary = "获取用户信息", description = "根据用户ID获取用户详细信息")
    @Parameter(name = "id", description = "用户ID", required = true)
    fun getUserById(@PathVariable id: Long): ResponseEntity<User> {
        // 实现逻辑
    }
    
    @PostMapping
    @Operation(summary = "创建用户", description = "创建新用户")
    @ApiResponse(responseCode = "201", description = "用户创建成功")
    @ApiResponse(responseCode = "400", description = "请求参数错误")
    fun createUser(@RequestBody @Valid user: CreateUserRequest): ResponseEntity<User> {
        // 实现逻辑
    }
}
```

## 配置属性

| 属性名                                 | 类型   | 默认值                                        | 描述         |
|----------------------------------------|--------|-----------------------------------------------|--------------|
| `unilibs.openapi.title`                | String | "API Documentation"                           | API 文档标题 |
| `unilibs.openapi.description`          | String | "RESTful API 接口文档"                        | API 文档描述 |
| `unilibs.openapi.version`              | String | "1.0.0"                                       | API 版本     |
| `unilibs.openapi.author`               | String | "Unilibs Team"                                | 作者信息     |
| `unilibs.openapi.email`                | String | "support@zhenbei.tech"                        | 联系邮箱     |
| `unilibs.openapi.terms-of-service-url` | String | ""                                            | 服务条款URL  |
| `unilibs.openapi.license`              | String | "Apache 2.0"                                  | 许可证名称   |
| `unilibs.openapi.license-url`          | String | "https://www.apache.org/licenses/LICENSE-2.0" | 许可证URL    |

## 安全配置

模块自动配置了 JWT Bearer Token 认证方案，在 Swagger UI 中可以点击 "Authorize" 按钮输入 Token。

## 依赖

- Spring Boot 4.0+
- SpringDoc OpenAPI 2.8.0
- Jackson（用于 JSON 序列化）

## 版本兼容性

- Java 21+
- Kotlin 2.3.0+
- Spring Boot 4.0+
- Jakarta EE 10+

## 许可证

本项目采用 Apache License 2.0 许可证。

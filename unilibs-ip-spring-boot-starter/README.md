# Unilibs IP Spring Boot Starter

基于 ip2region 的 IP 地址解析模块，提供 IP 地址到地理位置的转换功能。

## 特性

- IP 地址解析为地理位置（国家、省份、城市、地区）
- 支持 IPv4 地址解析
- 内存缓存，高性能查询
- HTTP 请求真实 IP 获取
- 完整的区域层级关系
- 区域信息格式化输出

## 快速开始

### 1. 添加依赖

```kotlin
dependencies {
    implementation("tech.zhenbei:unilibs-ip-spring-boot-starter:2.7.2")
}
```

### 2. 基本使用

```kotlin
import tech.zhenbei.unilibs.ip.util.IPAreaUtils
import tech.zhenbei.unilibs.ip.util.AreaUtils

// 从 HTTP 请求获取客户端 IP
val clientIP = IPAreaUtils.getIPAddr(request)

// 解析 IP 对应的地区
val area = IPAreaUtils.getArea("202.108.22.5") // 百度的IP
println(area?.name) // 输出: 北京市

// 获取地区 ID
val areaId = IPAreaUtils.getAreaId("202.108.22.5")

// 根据地区 ID 获取完整地区信息
val fullArea = AreaUtils.getArea(areaId)

// 格式化地区信息
val formatted = AreaUtils.format(areaId) // 输出: "北京 北京市"
val customFormatted = AreaUtils.format(areaId, " - ") // 输出: "北京 - 北京市"
```

### 3. 在 Controller 中使用

```kotlin
@RestController
@RequestMapping("/api/location")
class LocationController {

    @GetMapping("/current")
    fun getCurrentLocation(request: HttpServletRequest): ResponseEntity<Map<String, Any?>> {
        val clientIP = IPAreaUtils.getIPAddr(request)
        val area = IPAreaUtils.getArea(clientIP)
        
        val result = mapOf(
            "ip" to clientIP,
            "area" to area?.name,
            "formatted" to AreaUtils.format(area?.id)
        )
        
        return ResponseEntity.ok(result)
    }

    @GetMapping("/query")
    fun queryLocation(@RequestParam ip: String): ResponseEntity<Map<String, Any?>> {
        val area = IPAreaUtils.getArea(ip)
        
        val result = mapOf(
            "ip" to ip,
            "areaId" to area?.id,
            "name" to area?.name,
            "type" to area?.type,
            "formatted" to AreaUtils.format(area?.id),
            "parent" to area?.parent?.name
        )
        
        return ResponseEntity.ok(result)
    }
}
```

## API 说明

### IPAreaUtils

| 方法                   | 描述                          | 参数               | 返回值 |
|------------------------|-------------------------------|--------------------|--------|
| `getIPAddr(request)`   | 获取 HTTP 请求的真实客户端 IP | HttpServletRequest | String |
| `getIPByHost(request)` | 根据 Host 头获取 IP           | HttpServletRequest | String |
| `getAreaId(ip)`        | 获取 IP 对应的地区 ID         | String (IP地址)    | Int?   |
| `getAreaId(ip)`        | 获取 IP 对应的地区 ID         | Long (IP时间戳)    | Int?   |
| `getArea(ip)`          | 获取 IP 对应的地区信息        | String (IP地址)    | Area?  |
| `getArea(ip)`          | 获取 IP 对应的地区信息        | Long (IP时间戳)    | Area?  |

### AreaUtils

| 方法                    | 描述                           | 参数         | 返回值  |
|-------------------------|--------------------------------|--------------|---------|
| `getArea(id)`           | 根据地区 ID 获取地区信息       | Int?         | Area?   |
| `format(id)`            | 格式化地区信息（空格分隔）     | Int?         | String? |
| `format(id, separator)` | 格式化地区信息（自定义分隔符） | Int?, String | String? |

### Area 实体类

```kotlin
data class Area(
    var id: Int? = null,          // 地区 ID
    var name: String? = null,     // 地区名称
    var type: Int? = null,        // 地区类型（1:国家 2:省份 3:城市 4:地区）
    var parent: Area? = null,     // 父级地区
    var children: MutableList<Area> = mutableListOf() // 子级地区
)
```

### AreaTypeEnum 枚举

| 枚举值   | type | displayName |
|----------|------|-------------|
| COUNTRY  | 1    | 国家        |
| PROVINCE | 2    | 省份        |
| CITY     | 3    | 城市        |
| DISTRICT | 4    | 地区        |

## 数据源

- 使用 [ip2region](https://gitee.com/zhijiantianya/ip2region) 项目的 xdb 数据库
- 需要在 `src/main/resources` 目录下放置以下文件：
    - `ip2region.xdb` - IP 数据库文件
    - `area.csv` - 区域数据文件

## 请求头支持

`getIPAddr` 方法支持以下 HTTP 请求头来获取真实客户端 IP：

- `X-Forwarded-For` (Squid 代理)
- `Proxy-Client-IP` (Apache 代理)
- `WL-Proxy-Client-IP` (WebLogic 代理)
- `HTTP_CLIENT_IP` (其他代理)
- `X-Real-IP` (Nginx 代理)
- `Remote-Addr` (直连)

## 常量

```kotlin
// 全球根节点 ID
Area.ID_GLOBAL = 0

// 中国节点 ID  
Area.ID_CHINA = 1
```

## 依赖

- Spring Boot 3.5.4+
- ip2region 2.7.0
- OkHttp 4.12.0
- Jackson（用于 JSON 序列化）

## 版本兼容性

- Java 21+
- Kotlin 2.1.20+
- Spring Boot 3.5.4+
- Jakarta EE 9+

## 许可证

本项目采用 Apache License 2.0 许可证。

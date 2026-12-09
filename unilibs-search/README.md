# Unilibs Search

供应商无关搜索契约与 Redis Search/JSON 适配器。业务继续维护自己的搜索接口、投影、授权和可靠同步。

| 模块         | 坐标                                | 依赖边界                                                                                               |
|--------------|-------------------------------------|--------------------------------------------------------------------------------------------------------|
| search-api   | `tech.zhenbei:unilibs-search-api`   | 生产代码仅依赖 JDK + Kotlin stdlib；文档、类型化条件树、排序分页、批量逐项结果                         |
| search-redis | `tech.zhenbei:unilibs-search-redis` | API + Spring Data Redis + Lettuce + 内部 Jackson 2；无 Redis starter、自动连接或全局 SearchEngine bean |

包名：`tech.zhenbei.unilibs.search.api`、`tech.zhenbei.unilibs.search.redis`。
两个模块位于 unilibs-kotlin 主仓的 unilibs-search/ 分组下，与其他技术组件共用根构建、version catalog/BOM 和发布流程。
分组目录只组织源码，不发布额外构件；子模块的 Maven artifactId 保持不变。
当前版本为 5.1.7，与家族组件统一发布到本地仓库。
JDK 25 编译，产物最低 Java 21。源码为全量 Kotlin（自 Java 逐字转写，
`@JvmRecord`/`@JvmStatic` 保住 Java 宿主调用形态）；Java 和 Kotlin 宿主均可使用。

## 宿主装配

```java
public interface CustomerSearchDefinition extends SearchEngine { }

public final class CustomerRedisSearch extends RedisSearchEngine
        implements CustomerSearchDefinition {
    public CustomerRedisSearch(Supplier<StringRedisTemplate> redis) {
        super(redis, "my-product:customer");
    }
}
```

宿主按业务接口装配与替换引擎，传入已有 StringRedisTemplate。Redis 实例需提供 Search 和 JSON。
每个业务独立 namespace，每次操作再以 tenant 隔离。库支持普通文档 ID；UUID 约束留给宿主。
生产原值、字段权限、拼音、HMAC 生成、事务待办、提交后推送、失败重试和业务重建流程均留宿主；库不依赖 metadata、IAM 或 customer。

库保持原有查询、文档键、数字／时间精度、协议、批量结果和超时行为。
文档 version 当前仅被保存；适配器尚不提供按版本条件写入、删除墓碑或 generation 切换。宿主不能据此推定具备防乱序写保证。

## 构建与发布

在 unilibs-kotlin 主仓根目录执行。构建与发布的本地仓路径一致：
`-Pmaven.repo.local` > `MAVEN_USER_HOME/repository` > JVM `maven.repo.local` > `~/.m2/repository`。
版本直接继承主仓 version catalog，不单独维护 settings、wrapper 或版本号。

```sh
./gradlew -Pmaven.repo.local="$HOME/.local/share/maven/repository" \
  :unilibs-search:unilibs-search-api:build :unilibs-search:unilibs-search-redis:build
./gradlew -Pmaven.repo.local="$HOME/.local/share/maven/repository" \
  :unilibs-search:unilibs-search-api:publishToMavenLocal :unilibs-search:unilibs-search-redis:publishToMavenLocal \
  :unilibs-dependencies:publishToMavenLocal :publishToMavenLocal
```

使用 BOM 管理版本的 Maven 消费方直接依赖上述坐标；Gradle 可使用家族目录的
`libs.unilibs.search.api`、`libs.unilibs.search.redis`。API 运行时仅依赖 Kotlin stdlib（家族既有底座）。

## 测试

普通 build/test 执行纯查询编码／边界测试。真实 Redis 测试默认跳过，需要显式开启：

```sh
./gradlew -Pmaven.repo.local="$HOME/.local/share/maven/repository" \
  -Dsearch.redis.it.enabled=true \
  -Dsearch.redis.it.host=127.0.0.1 -Dsearch.redis.it.port=6379 \
  :unilibs-search:unilibs-search-redis:test
```

密码通过 `SEARCH_REDIS_IT_PASSWORD` 环境变量传入，不写入命令或仓库。
测试只创建随机命名空间并清理自己生成的文档／索引，不清理业务数据或改变全局配置。
验收覆盖跨索引／租户、字面查询、派生词、不透明 token、精确数值与微秒时间、稳定分页、删除以及批量部分失败和重试。

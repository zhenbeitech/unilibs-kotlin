package tech.zhenbei.unilibs.redis.util

import org.slf4j.LoggerFactory
import org.springframework.data.redis.serializer.RedisSerializer

/**
 * Redis 序列化工具类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object RedisSerializerUtils {

    private val log = LoggerFactory.getLogger(RedisSerializerUtils::class.java)

    /**
     * 配置 Jackson JSON Redis 序列化
     * 
     * Spring Data Redis 4.0+: 使用 RedisSerializer.json() 代替已弃用的 GenericJackson2JsonRedisSerializer
     * Jackson 3.0: JSR-310 支持已默认启用，不需要额外注册模块
     * 
     * RedisSerializer.json() 默认创建一个带有 PolymorphicTypeValidator 的 ObjectMapper，
     * 支持安全的多态序列化，并自动处理 Java 8 日期时间类型
     * 
     * 参考: 
     * - https://github.com/FasterXML/jackson/wiki/Jackson-Release-3.0
     * - https://docs.spring.io/spring-data/redis/reference/redis/redis-serializers.html
     *
     * @return RedisSerializer for JSON
     */
    fun getJsonRedisSerializer(): RedisSerializer<Any> {
        // Spring Data Redis 4.0+: 使用推荐的 RedisSerializer.json()
        // 它会自动配置 Jackson ObjectMapper，包括：
        // 1. 默认启用 Java 8 日期时间支持（Jackson 3.0）
        // 2. 安全的 PolymorphicTypeValidator
        // 3. 类型信息存储以支持多态反序列化
        return RedisSerializer.json()
    }
}

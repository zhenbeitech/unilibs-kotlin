package tech.zhenbei.unilibs.redis.config

import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.cache.annotation.EnableCaching
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.data.redis.core.RedisOperations
import org.springframework.data.redis.core.RedisTemplate
import org.springframework.data.redis.core.StringRedisTemplate
import tech.zhenbei.unilibs.redis.util.RedisScanUtils
import tech.zhenbei.unilibs.redis.util.RedisTemplateUtils
import tech.zhenbei.unilibs.redis.util.StringRedisTemplateUtils

/**
 * RedisTemplate 自动配置
 * 
 * 在 Spring Boot 官方 Redis 自动配置之后执行
 * 提供额外的工具类和自定义配置
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@AutoConfiguration(
    afterName = ["org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration"]
)
@ConditionalOnClass(RedisOperations::class)
@ConditionalOnBean(RedisConnectionFactory::class)
@EnableCaching
@Import(RedisTemplateConfiguration::class)
class RedisTemplateAutoConfiguration {

    /**
     * RedisTemplate 工具类
     * 依赖于自定义的 soRedisTemplate
     */
    @Bean(name = ["redisTemplateUtils"])
    @ConditionalOnBean(name = ["soRedisTemplate"])
    fun redisTemplateUtils(soRedisTemplate: RedisTemplate<String, Any>): RedisTemplateUtils {
        return RedisTemplateUtils(soRedisTemplate)
    }

    /**
     * StringRedisTemplate 工具类
     * 可以使用 Spring Boot 自动配置的 stringRedisTemplate
     */
    @Bean(name = ["stringRedisTemplateUtils"])
    @ConditionalOnBean(StringRedisTemplate::class)
    fun stringRedisTemplateUtils(stringRedisTemplate: StringRedisTemplate): StringRedisTemplateUtils {
        return StringRedisTemplateUtils(stringRedisTemplate)
    }

    /**
     * Redis 扫描工具类
     */
    @Bean(name = ["redisScanUtils"])
    @ConditionalOnMissingBean
    @ConditionalOnBean(RedisTemplateUtils::class)
    fun redisScanUtils(redisTemplateUtils: RedisTemplateUtils): RedisScanUtils {
        return RedisScanUtils(redisTemplateUtils)
    }
}

package tech.zhenbei.unilibs.redis.config

import org.redisson.api.RedissonClient
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.data.redis.connection.RedisConnectionFactory
import tech.zhenbei.unilibs.redis.util.RedissonUtils

/**
 * Redisson 自动配置
 * 
 * 在 Spring Boot Redis 自动配置之后执行
 * 提供 Redisson 客户端及工具类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@AutoConfiguration(
    afterName = ["org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration"]
)
@ConditionalOnClass(RedissonClient::class)
@ConditionalOnBean(RedisConnectionFactory::class)
@Import(RedissonConfiguration::class)
class RedissonAutoConfiguration {

    /**
     * Redisson 工具类
     */
    @Bean
    @ConditionalOnBean(RedissonClient::class)
    @ConditionalOnMissingBean
    fun redissonUtils(redissonClient: RedissonClient): RedissonUtils {
        return RedissonUtils(redissonClient)
    }
}

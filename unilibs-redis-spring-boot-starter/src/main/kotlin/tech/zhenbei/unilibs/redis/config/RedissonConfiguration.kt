package tech.zhenbei.unilibs.redis.config

import org.redisson.Redisson
import org.redisson.api.RedissonClient
import org.redisson.client.codec.StringCodec
import org.redisson.config.Config
import org.redisson.spring.data.connection.RedissonConnectionFactory
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.data.redis.autoconfigure.DataRedisProperties
import org.springframework.context.annotation.Bean
import org.springframework.data.redis.connection.RedisConnectionFactory

/**
 * Redisson 配置
 * 
 * 复用 Spring Boot 官方的 DataRedisProperties
 * 提供 Redisson 特有的分布式特性
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@ConditionalOnBean(RedisConnectionFactory::class)
class RedissonConfiguration {

    companion object {
        private val log = LoggerFactory.getLogger(RedissonConfiguration::class.java)
    }

    /**
     * Redisson 客户端
     * 
     * 直接复用 Spring Boot 的 DataRedisProperties
     * 提供分布式锁、分布式对象等高级特性
     */
    @Bean(value = ["redissonClient"], destroyMethod = "shutdown")
    @ConditionalOnMissingBean(RedissonClient::class)
    fun redissonClient(redisProperties: DataRedisProperties): RedissonClient {
        val config = Config()

        // 单机模式配置
        val singleServerConfig = config.useSingleServer()
        val host = redisProperties.host
        val port = redisProperties.port
        val address = "redis://$host:$port"

        singleServerConfig.address = address

        // 设置密码（如果有）
        redisProperties.password?.let {
            if (it.isNotBlank()) {
                config.setPassword(it)
            }
        }

        // 设置数据库
        singleServerConfig.database = redisProperties.database

        // 设置超时时间（如果有）
        redisProperties.timeout?.let {
            singleServerConfig.timeout = it.toMillis().toInt()
        }

        // 使用 String 编解码器
        config.codec = StringCodec()

        log.info("Redisson 单机模式已配置:", address)

        return Redisson.create(config)
    }

    /**
     * 可选：提供 RedissonConnectionFactory
     * 允许 Spring Data Redis 使用 Redisson 作为底层客户端
     * 
     * 注意：只有在没有其他 RedisConnectionFactory 时才创建
     * 这样可以让用户选择使用 Lettuce 或 Redisson
     */
    @Bean
    @ConditionalOnMissingBean(RedisConnectionFactory::class)
    fun redissonConnectionFactory(redissonClient: RedissonClient): RedissonConnectionFactory {
        log.info("使用 Redisson 作为 RedisConnectionFactory")
        return RedissonConnectionFactory(redissonClient)
    }
}

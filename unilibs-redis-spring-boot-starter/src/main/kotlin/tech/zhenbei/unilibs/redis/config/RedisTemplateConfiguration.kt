package tech.zhenbei.unilibs.redis.config

import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.EnableMBeanExport
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.data.redis.core.RedisTemplate
import org.springframework.data.redis.serializer.StringRedisSerializer
import org.springframework.jmx.support.RegistrationPolicy
import tech.zhenbei.unilibs.redis.util.RedisSerializerUtils

/**
 * RedisTemplate 配置
 * 
 * 复用 Spring Boot 官方提供的 RedisConnectionFactory
 * 只定制序列化器和提供额外的 RedisTemplate Bean
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@EnableMBeanExport(registration = RegistrationPolicy.IGNORE_EXISTING)
@ConditionalOnBean(RedisConnectionFactory::class)
class RedisTemplateConfiguration {

    companion object {
        private val log = LoggerFactory.getLogger(RedisTemplateConfiguration::class.java)
    }

    /**
     * 自定义 RedisTemplate<String, Any>
     * 使用 Jackson JSON 序列化，Key 使用 String 序列化
     * 
     * 复用 Spring Boot 提供的 RedisConnectionFactory
     */
    @Bean(name = ["soRedisTemplate"])
    @ConditionalOnMissingBean(name = ["soRedisTemplate"])
    fun soRedisTemplate(redisConnectionFactory: RedisConnectionFactory): RedisTemplate<String, Any> {
        // 使用 Jackson2JsonRedisSerialize 替换默认序列化(默认采用的是 JDK 序列化)
        val jackson2JsonRedisSerializer = RedisSerializerUtils.getJsonRedisSerializer()
        // 自定义 String 序列化
        val stringSerializer = StringRedisSerializer()

        val redisTemplate = RedisTemplate<String, Any>()
        redisTemplate.connectionFactory = redisConnectionFactory
        redisTemplate.stringSerializer = stringSerializer
        redisTemplate.defaultSerializer = stringSerializer
        redisTemplate.keySerializer = stringSerializer
        redisTemplate.hashKeySerializer = stringSerializer
        redisTemplate.valueSerializer = jackson2JsonRedisSerializer
        redisTemplate.hashValueSerializer = jackson2JsonRedisSerializer
        redisTemplate.afterPropertiesSet()

        return redisTemplate
    }

    /**
     * 自定义 RedisTemplate<Any, Any>
     * 提供更通用的类型支持
     */
    @Bean(name = ["ooRedisTemplate"])
    @ConditionalOnMissingBean(name = ["ooRedisTemplate"])
    fun ooRedisTemplate(redisConnectionFactory: RedisConnectionFactory): RedisTemplate<Any, Any> {
        // 使用 Jackson2JsonRedisSerialize 替换默认序列化(默认采用的是 JDK 序列化)
        val jackson2JsonRedisSerializer = RedisSerializerUtils.getJsonRedisSerializer()
        // 自定义 String 序列化
        val stringSerializer = StringRedisSerializer()

        val redisTemplate = RedisTemplate<Any, Any>()
        redisTemplate.connectionFactory = redisConnectionFactory
        redisTemplate.stringSerializer = stringSerializer
        redisTemplate.defaultSerializer = stringSerializer
        redisTemplate.keySerializer = stringSerializer
        redisTemplate.hashKeySerializer = stringSerializer
        redisTemplate.valueSerializer = jackson2JsonRedisSerializer
        redisTemplate.hashValueSerializer = jackson2JsonRedisSerializer
        redisTemplate.afterPropertiesSet()

        return redisTemplate
    }

    /**
     * 注意：不再提供 @Primary 的 stringRedisTemplate
     * Spring Boot 已经自动配置了 StringRedisTemplate
     * 如果需要自定义序列化，可以通过 @ConditionalOnMissingBean 覆盖
     */
}

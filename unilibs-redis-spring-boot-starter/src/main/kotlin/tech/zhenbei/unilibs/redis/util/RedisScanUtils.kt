package tech.zhenbei.unilibs.redis.util

import org.slf4j.LoggerFactory
import org.springframework.data.redis.core.RedisCallback

/**
 * Redis 扫描工具类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class RedisScanUtils(private val redisTemplateUtils: RedisTemplateUtils) {

    companion object {
        private val log = LoggerFactory.getLogger(RedisScanUtils::class.java)
    }

    /**
     * 扫描匹配模式的键
     *
     * @param pattern 匹配模式
     * @return 匹配的键集合
     */
    fun scan(pattern: String): Set<String> {
        return redisTemplateUtils.redisTemplate.execute(RedisCallback<Set<String>> { connection ->
            val keysTmp = mutableSetOf<String>()

            // TODO: 实现 cursor scan 逻辑
            // 这里需要根据具体的 Redis 连接实现来完成 scan 操作
            // 当前返回空集合，避免编译错误

            keysTmp
        }) ?: emptySet()
    }
}

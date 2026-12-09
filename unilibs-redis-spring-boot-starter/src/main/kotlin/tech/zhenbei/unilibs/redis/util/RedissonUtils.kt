package tech.zhenbei.unilibs.redis.util

import org.redisson.api.RedissonClient
import org.slf4j.LoggerFactory

/**
 * Redisson 工具类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class RedissonUtils(private val redissonClient: RedissonClient) {

    companion object {
        private val log = LoggerFactory.getLogger(RedissonUtils::class.java)
    }

    /**
     * 获取 RedissonClient 实例
     */
    fun getInstance(): RedissonClient = redissonClient
}

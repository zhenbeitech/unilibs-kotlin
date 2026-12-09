package tech.zhenbei.unilibs.common.util.id

import java.time.Instant

/**
 * Snowflake ID 生成器（纯算法类，无 Spring 依赖）。
 *
 * 生成 64 位 long ID：时间戳增量（高位）+ workerId（中位）+ sequence（低位）。
 * 调用方负责装配 [workerId] 与 [epoch]（如通过 Spring `@Bean`）。
 *
 * @param workerId 机器 ID，范围 0..1023
 * @param epoch    起始纪元，时间戳增量相对此点计算
 * @author UIAM Team
 */
class SnowflakeIdGenerator(
    private val workerId: Long,
    private val epoch: Instant,
) {
    init {
        require(workerId in 0..MAX_WORKER_ID) {
            "workerId must be between 0 and $MAX_WORKER_ID, but was $workerId"
        }
    }

    companion object {
        private const val WORKER_ID_BITS = 10
        private const val SEQUENCE_BITS = 12
        private const val MAX_WORKER_ID = (1L shl WORKER_ID_BITS) - 1
        private const val MAX_SEQUENCE = (1L shl SEQUENCE_BITS) - 1
        private const val WORKER_ID_SHIFT = SEQUENCE_BITS
        private const val TIMESTAMP_SHIFT = WORKER_ID_BITS + SEQUENCE_BITS
    }

    private var sequence = 0L
    private var lastTimestamp = -1L

    @Synchronized
    fun nextId(): Long {
        var currentTimestamp = currentTimeMillis()
        val epochMillis = epoch.toEpochMilli()

        if (currentTimestamp < lastTimestamp) {
            currentTimestamp = waitUntil(lastTimestamp)
        }

        if (currentTimestamp == lastTimestamp) {
            sequence = (sequence + 1) and MAX_SEQUENCE
            if (sequence == 0L) {
                currentTimestamp = waitUntil(lastTimestamp)
            }
        } else {
            sequence = 0L
        }

        lastTimestamp = currentTimestamp
        val timestampDelta = currentTimestamp - epochMillis
        require(timestampDelta >= 0) {
            "current timestamp is earlier than configured epoch $epochMillis"
        }

        return (timestampDelta shl TIMESTAMP_SHIFT) or
                (workerId shl WORKER_ID_SHIFT) or
                sequence
    }

    private fun waitUntil(targetTimestamp: Long): Long {
        var timestamp = currentTimeMillis()

        while (timestamp <= targetTimestamp) {
            timestamp = currentTimeMillis()
        }

        return timestamp
    }

    private fun currentTimeMillis(): Long = System.currentTimeMillis()
}

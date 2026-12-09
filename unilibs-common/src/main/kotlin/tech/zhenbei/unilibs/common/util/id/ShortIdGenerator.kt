package tech.zhenbei.unilibs.common.util.id

import java.time.Instant

/**
 * Short ID 生成器：基于 Snowflake 位域，输出 12 位小写 base36 字符串。
 *
 * 总计 62 bits（36^12 ≈ 2^62），位域分配（方案 A，worker 位宽与 [SnowflakeIdGenerator] 对齐）：
 *
 * - 时间戳增量（ms，相对 [epoch]）：**41 bits** → 约 69.7 年
 * - workerId：**10 bits** → 0..1023（与 [SnowflakeIdGenerator] 一致）
 * - sequence：**11 bits** → 单节点每毫秒 0..2047
 *
 * 三段按位组合成无符号 62-bit 整数后，用 base36（`0-9a-z`）编码并左补零至 12 位。
 * 由于输出定长、base36 字符按值递增，**同 worker 生成的 short id 天然近似按时间递增**，
 * base36 字典序与数值序一致，可直接用于按时间排序的索引。
 *
 * 与 [SnowflakeIdGenerator] 的差异：
 * - [SnowflakeIdGenerator] 输出 64-bit `Long`（12 位 sequence，时间戳移位 22）；
 * - 本类输出 12 位 base36 字符串（11 位 sequence，时间戳移位 21），更短、更适合对外展示与 URL 场景。
 *
 * 同 [SnowflakeIdGenerator] 一样，本类是纯算法类（无 Spring 依赖），
 * 调用方负责装配 [workerId] 与 [epoch]（如通过 Spring `@Bean`）。
 *
 * @param workerId 机器 ID，范围 0..1023
 * @param epoch    起始纪元，时间戳增量相对此点计算
 * @author UIAM Team
 */
class ShortIdGenerator(
    private val workerId: Long,
    private val epoch: Instant,
) {
    init {
        require(workerId in 0..MAX_WORKER_ID) {
            "workerId must be between 0 and $MAX_WORKER_ID, but was $workerId"
        }
    }

    companion object {
        private const val TIMESTAMP_BITS = 41
        private const val WORKER_ID_BITS = 10
        private const val SEQUENCE_BITS = 11

        private const val MAX_WORKER_ID = (1L shl WORKER_ID_BITS) - 1
        private const val MAX_SEQUENCE = (1L shl SEQUENCE_BITS) - 1
        private const val MAX_TIMESTAMP = (1L shl TIMESTAMP_BITS) - 1

        private const val WORKER_ID_SHIFT = SEQUENCE_BITS
        private const val TIMESTAMP_SHIFT = WORKER_ID_BITS + SEQUENCE_BITS

        /** 12 位 base36 的总容量 36^12，用于校验组合值不越界。 */
        private const val MAX_VALUE = 4_738_381_338_321_616_896L // 36^12

        /** 固定输出长度。 */
        const val ID_LENGTH = 12

        /**
         * 解析 short id，还原出生成时的（时间戳、workerId、sequence）。
         *
         * 仅做位域拆解；若 [id] 不是合法 base36 字符串会抛出 [NumberFormatException]。
         *
         * @param id   12 位 base36 字符串
         * @param epoch 起始纪元，用于把时间戳增量换算为真实时间
         * @return 解析结果 [Decoded]
         */
        fun decode(id: String, epoch: Instant): Decoded {
            val value = id.toLong(36)
            val sequence = value and MAX_SEQUENCE
            val workerId = (value ushr WORKER_ID_SHIFT) and MAX_WORKER_ID
            val timestampDelta = value ushr TIMESTAMP_SHIFT
            return Decoded(
                timestamp = Instant.ofEpochMilli(epoch.toEpochMilli() + timestampDelta),
                workerId = workerId,
                sequence = sequence,
            )
        }
    }

    /** [decode] 的返回结构。 */
    data class Decoded(
        val timestamp: Instant,
        val workerId: Long,
        val sequence: Long,
    )

    private var sequence = 0L
    private var lastTimestamp = -1L

    /**
     * 生成下一个 12 位 base36 short id。
     *
     * 同毫秒内 sequence 自增；当毫秒内序列耗尽（达到 2048）时，忙等待至下一毫秒。
     * 时钟回拨时同样忙等待，直到时间追平上次记录的时间戳，逻辑与 [SnowflakeIdGenerator] 一致。
     */
    @Synchronized
    fun nextId(): String {
        var currentTimestamp = currentTimeMillis()
        val epochMillis = epoch.toEpochMilli()

        if (currentTimestamp < lastTimestamp) {
            currentTimestamp = waitUntil(lastTimestamp)
        }

        if (currentTimestamp == lastTimestamp) {
            sequence = (sequence + 1) and MAX_SEQUENCE
            if (sequence == 0L) {
                // 当前毫秒序列耗尽，等待下一毫秒
                currentTimestamp = waitUntil(lastTimestamp)
            }
        } else {
            sequence = 0L
        }

        lastTimestamp = currentTimestamp
        val timestampDelta = currentTimestamp - epochMillis
        require(timestampDelta in 0..MAX_TIMESTAMP) {
            "timestamp delta $timestampDelta is outside 41-bit range [0, $MAX_TIMESTAMP] (epoch too early or lifetime exceeded?)"
        }

        val value = (timestampDelta shl TIMESTAMP_SHIFT) or
                (workerId shl WORKER_ID_SHIFT) or
                sequence
        check(value < MAX_VALUE) { "generated value $value exceeds 12-char base36 capacity $MAX_VALUE" }

        return value.toString(36).padStart(ID_LENGTH, '0')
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

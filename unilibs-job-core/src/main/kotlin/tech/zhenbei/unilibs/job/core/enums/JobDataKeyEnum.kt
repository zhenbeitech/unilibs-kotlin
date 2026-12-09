package tech.zhenbei.unilibs.job.core.enums

/**
 * Quartz Job Data 的 key 枚举
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
enum class JobDataKeyEnum {
    JOB_ID,
    JOB_HANDLER_NAME,
    JOB_HANDLER_PARAM,
    JOB_RETRY_COUNT, // 最大重试次数
    JOB_RETRY_INTERVAL, // 每次重试间隔
    TRIGGER_SOURCE, // 触发来源：scheduled=定时调度 / manual=手动触发
    TRIGGERED_BY, // 手动触发人（定时调度为 null）
    REQUEST_UUID // 触发请求的唯一标识（定时调度为 null）
}
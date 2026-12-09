package tech.zhenbei.unilibs.job.core.service

import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.NotNull
import java.time.LocalDateTime

/**
 * Job 日志 Framework Service 接口
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
interface JobLogFrameworkService {

    /**
     * 创建 Job 日志
     *
     * @param jobId 任务编号
     * @param beginTime 开始时间
     * @param jobHandlerName Job 处理器的名字
     * @param jobHandlerParam Job 处理器的参数
     * @param executeIndex 第几次执行
     * @return Job 日志的编号
     */
    fun createJobLog(
        @NotNull(message = "任务编号不能为空") jobId: Long,
        @NotNull(message = "开始时间") beginTime: LocalDateTime,
        @NotEmpty(message = "Job 处理器的名字不能为空") jobHandlerName: String,
        jobHandlerParam: String?,
        @NotNull(message = "第几次执行不能为空") executeIndex: Int
    ): Long

    /**
     * 创建 Job 日志（携带触发来源信息）
     *
     * 默认实现忽略触发来源三参数、直接委托旧签名，
     * 既有实现零改动即可继续编译与运行；需要区分触发来源的实现自行覆写本方法
     *
     * @param jobId 任务编号
     * @param beginTime 开始时间
     * @param jobHandlerName Job 处理器的名字
     * @param jobHandlerParam Job 处理器的参数
     * @param executeIndex 第几次执行
     * @param triggerSource 触发来源：scheduled=定时调度 / manual=手动触发
     * @param triggeredBy 手动触发人（定时调度为 null）
     * @param requestUuid 触发请求的唯一标识（定时调度为 null）
     * @return Job 日志的编号
     */
    fun createJobLog(
        @NotNull(message = "任务编号不能为空") jobId: Long,
        @NotNull(message = "开始时间") beginTime: LocalDateTime,
        @NotEmpty(message = "Job 处理器的名字不能为空") jobHandlerName: String,
        jobHandlerParam: String?,
        @NotNull(message = "第几次执行不能为空") executeIndex: Int,
        @NotNull(message = "触发来源不能为空") triggerSource: String,
        triggeredBy: String?,
        requestUuid: String?
    ): Long {
        return createJobLog(jobId, beginTime, jobHandlerName, jobHandlerParam, executeIndex)
    }

    /**
     * 更新 Job 日志的执行结果
     *
     * @param logId 日志编号
     * @param endTime 结束时间。因为是异步，避免记录时间不准去
     * @param duration 运行时长，单位：毫秒
     * @param success 是否成功
     * @param result 成功数据
     */
    fun updateJobLogResultAsync(
        @NotNull(message = "日志编号不能为空") logId: Long,
        @NotNull(message = "结束时间不能为空") endTime: LocalDateTime,
        @NotNull(message = "运行时长不能为空") duration: Int,
        success: Boolean,
        result: String?
    )
}

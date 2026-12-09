package tech.zhenbei.unilibs.job.core.handler

/**
 * 任务处理器
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
interface JobHandler {

    /**
     * 执行任务
     *
     * @param param 参数
     * @return 结果
     * @throws Exception 异常
     */
    @Throws(Exception::class)
    fun execute(param: String?): String?
}
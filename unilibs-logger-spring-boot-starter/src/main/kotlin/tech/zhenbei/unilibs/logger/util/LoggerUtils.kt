package tech.zhenbei.unilibs.logger.util

import cn.hutool.v7.core.text.StrUtil

/**
 * LoggerUtils
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object LoggerUtils {

    /**
     * getErrorLog
     *
     * @param throwable 异常对象
     * @return 错误日志列表
     */
    fun getErrorLog(throwable: Throwable): List<String> {
        val result = mutableListOf<String>()
        val stackTrace = throwable.stackTrace

        for (stackTraceElement in stackTrace) {
            if (stackTraceElement.toString().contains("tech.zhenbei")) {
                result.add(StrUtil.removeAllLineBreaks(stackTraceElement.toString()))
            }
        }

        return result
    }
}
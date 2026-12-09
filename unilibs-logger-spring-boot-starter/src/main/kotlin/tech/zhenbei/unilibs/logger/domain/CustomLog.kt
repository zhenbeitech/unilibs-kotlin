package tech.zhenbei.unilibs.logger.domain

import cn.hutool.v7.core.date.DateUtil
import org.slf4j.LoggerFactory
import tech.zhenbei.unilibs.logger.enums.LogTypeEnum

/**
 * CustomLog
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class CustomLog(
    var stackTraceElement: StackTraceElement? = null,
    var desc: String? = null,
    var param: String? = null
) {

    companion object {
        private val log = LoggerFactory.getLogger(CustomLog::class.java)

        @JvmStatic
        fun log(stackTraceElement: StackTraceElement?, desc: String?, param: String?) {
            log.info(CustomLog(stackTraceElement, desc, param).toString())
        }

        @JvmStatic
        fun log(desc: String?, param: String?) {
            log.info(CustomLog(null, desc, param).toString())
        }
    }

    override fun toString(): String {
        return String.format(
            "日志类型:%s,当前时间:%s,线程:%s,方法名:%s,类名:%s,行号:%s,描述:%s,参数:%s",
            LogTypeEnum.LOG.getName(),
            DateUtil.now(),
            Thread.currentThread(),
            stackTraceElement?.methodName,
            stackTraceElement?.className,
            stackTraceElement,
            desc,
            param
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CustomLog) return false

        if (stackTraceElement != other.stackTraceElement) return false
        if (desc != other.desc) return false
        if (param != other.param) return false

        return true
    }

    override fun hashCode(): Int {
        var result = stackTraceElement?.hashCode() ?: 0
        result = 31 * result + (desc?.hashCode() ?: 0)
        result = 31 * result + (param?.hashCode() ?: 0)
        return result
    }
}

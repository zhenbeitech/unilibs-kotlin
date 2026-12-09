package tech.zhenbei.unilibs.logger.util

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.aspectj.lang.JoinPoint
import org.aspectj.lang.reflect.MethodSignature
import org.slf4j.LoggerFactory
import org.slf4j.MDC
import org.springframework.web.multipart.MultipartFile
import tech.zhenbei.unilibs.common.exception.IUniException
import tech.zhenbei.unilibs.common.exception.UniBusinessException
import tech.zhenbei.unilibs.common.exception.UniRuntimeException
import tech.zhenbei.unilibs.common.util.json.JacksonUtils
import tech.zhenbei.unilibs.common.util.lang.ObjectUtils
import tech.zhenbei.unilibs.common.util.string.StringUtils
import java.time.Instant

/**
 * RequestLoggerHelper
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object RequestLoggerUtils {

    private val log = LoggerFactory.getLogger(RequestLoggerUtils::class.java)

    @JvmStatic
    fun before(joinPoint: JoinPoint) {
        val methodSignature = joinPoint.signature as MethodSignature
        val method = methodSignature.method

        val args = joinPoint.args
        val argNames = methodSignature.parameterNames
        val sb = StringBuilder()

        for (i in args.indices) {
            val arg = args[i]
            val argName = if (ObjectUtils.isNotEmpty(argNames)) {
                argNames[i] ?: ""
            } else ""

            if (arg != null && arg !is HttpServletResponse && arg !is HttpServletRequest) {
                when (arg) {
                    is MultipartFile -> {
                        sb.append(String.format("请求参数[%s]为文件: ", argName))
                            .append(arg.originalFilename)
                            .append(", 大小为: ")
                            .append(arg.size)
                    }

                    else -> {
                        try {
                            sb.append(String.format("请求参数[%s]为: ", argName))
                                .append(JacksonUtils.convertJsonStr(arg))
                        } catch (e: Exception) {
                            sb.append(String.format("请求参数[%s]为: ", argName))
                                .append(arg)
                        }
                    }
                }
            }
        }

        if (StringUtils.isNotEmpty(sb.toString())) {
            log.info(sb.toString())
        }
    }

    @JvmStatic
    fun afterReturn(ret: Any?) {
        val interval = getIntervalTimeMS()

        try {
            log.info("$interval 响应数据: ${JacksonUtils.convertJsonStr(ret ?: "null")}")
        } catch (e: Exception) {
            log.info("$interval 响应数据: $ret")
        }
    }

    @JvmStatic
    fun afterThrowing(exception: Exception) {
        val interval = getIntervalTimeMS()

        when (exception) {
            is UniBusinessException -> {
                val uniException = exception as IUniException
                log.info("$interval  接口业务异常:${uniException.message}")
            }

            is UniRuntimeException -> {
                exception.printStackTrace()
                log.error("$interval  接口运行异常", exception)
            }

            else -> {
                exception.printStackTrace()
                log.error("$interval  接口异常", exception)
            }
        }
    }

    private fun getIntervalTimeMS(): String {
        val requestId = MDC.get("requestId")

        return if (StringUtils.isNotEmpty(requestId)) {
            val startTime = requestId.toLong()
            val endTime = Instant.now().toEpochMilli()
            "处理时间: ${endTime - startTime}ms"
        } else {
            ""
        }
    }
}

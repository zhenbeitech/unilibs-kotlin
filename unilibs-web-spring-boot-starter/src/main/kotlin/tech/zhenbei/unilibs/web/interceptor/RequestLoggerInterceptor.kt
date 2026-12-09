package tech.zhenbei.unilibs.web.interceptor

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.MDC
import org.springframework.web.servlet.HandlerInterceptor
import tech.zhenbei.unilibs.common.util.string.StringUtils
import java.time.Instant

/**
 * RequestLoggerInterceptor
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class RequestLoggerInterceptor : HandlerInterceptor {

    companion object {
        private val EXCLUDE_METHODS = listOf("options")

        const val REQUEST_ID = "requestId"
        const val REQUEST_URL = "requestUrl"
        const val REQUEST_METHOD = "requestMethod"
    }

    override fun preHandle(request: HttpServletRequest, response: HttpServletResponse, handler: Any): Boolean {
        if (EXCLUDE_METHODS.contains(request.method.lowercase())) {
            return true
        }

        if (StringUtils.isEmpty(MDC.get("requestId"))) {
            MDC.put("requestId", Instant.now().toEpochMilli().toString())
        }

        if (StringUtils.isEmpty(MDC.get("requestUrl"))) {
            MDC.put("requestUrl", request.requestURI)
        }

        if (StringUtils.isEmpty(MDC.get("requestMethod"))) {
            MDC.put("requestMethod", request.method.lowercase())
        }

        return true
    }

    override fun afterCompletion(
        request: HttpServletRequest,
        response: HttpServletResponse,
        handler: Any,
        ex: Exception?
    ) {
        MDC.remove("requestId")
        MDC.remove("requestUrl")
        MDC.remove("requestMethod")
    }
}

package tech.zhenbei.unilibs.web.util

import jakarta.servlet.http.Cookie
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.http.server.reactive.ServerHttpRequest
import org.springframework.web.bind.annotation.ResponseBody
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes
import org.springframework.web.method.HandlerMethod
import tech.zhenbei.unilibs.common.constant.HttpHeaderConstant
import tech.zhenbei.unilibs.common.exception.UniRuntimeException
import tech.zhenbei.unilibs.web.constant.WebConstant
import java.nio.charset.StandardCharsets
import java.util.*

/**
 * Web 应用程序的各种工具方法
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object WebUtils : org.springframework.web.util.WebUtils() {

    /**
     * 判断请求返回含有 ResponseBody 或者 RestController 注解
     *
     * @param handlerMethod HandlerMethod
     * @return 是否 ajax 请求
     */
    fun isBody(handlerMethod: HandlerMethod): Boolean {
        // 简化实现，检查方法上的 ResponseBody 注解
        val responseBody = handlerMethod.method.getAnnotation(ResponseBody::class.java)
        return responseBody != null
    }

    /**
     * 读取cookie
     *
     * @param name cookie name
     * @return cookie value
     */
    fun getCookieVal(name: String): String? {
        val request = getRequest()
        return if (request.isPresent) {
            getCookieVal(request.get(), name)
        } else {
            null
        }
    }

    /**
     * 读取cookie
     *
     * @param request HttpServletRequest
     * @param name cookie name
     * @return cookie value
     */
    fun getCookieVal(request: HttpServletRequest, name: String): String? {
        val cookie = getCookie(request, name)
        return cookie?.value
    }

    /**
     * 清除某个指定的 cookie
     *
     * @param response HttpServletResponse
     * @param key cookie key
     */
    fun removeCookie(response: HttpServletResponse, key: String) {
        setCookie(response, key, null, 0)
    }

    /**
     * 设置 Cookie
     *
     * @param response HttpServletResponse
     * @param name cookie name
     * @param value cookie value
     * @param maxAgeInSeconds maxage
     */
    fun setCookie(response: HttpServletResponse, name: String, value: String?, maxAgeInSeconds: Int) {
        val cookie = Cookie(name, value)
        cookie.path = "/"
        cookie.maxAge = maxAgeInSeconds
        cookie.isHttpOnly = true
        response.addCookie(cookie)
    }

    /**
     * 获取 HttpServletRequest
     *
     * @return HttpServletRequest
     */
    fun getRequest(): Optional<HttpServletRequest> {
        return try {
            val attributes = RequestContextHolder.getRequestAttributes() as ServletRequestAttributes
            Optional.of(attributes.request)
        } catch (e: Exception) {
            Optional.empty()
        }
    }

    /**
     * 获取 HttpServletResponse
     *
     * @return HttpServletResponse
     */
    fun getResponse(): HttpServletResponse? {
        return try {
            val attributes = RequestContextHolder.getRequestAttributes() as ServletRequestAttributes
            attributes.response
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 从request 获取 CLIENT_ID
     *
     * @return CLIENT_ID
     */
    fun getClientId(request: ServerHttpRequest): String {
        val header = request.headers.getFirst(HttpHeaders.AUTHORIZATION)
        return splitClient(header)[0]
    }

    fun getClientId(): String? {
        val request = getRequest()
        return if (request.isPresent) {
            val header = request.get().getHeader(HttpHeaders.AUTHORIZATION)
            splitClient(header)[0]
        } else {
            null
        }
    }

    private fun splitClient(header: String?): Array<String> {
        if (header == null || !header.startsWith(HttpHeaderConstant.AUTHORIZATION_BASIC_PREFIX)) {
            throw UniRuntimeException("请求头中client信息为空")
        }

        val base64Token = header.substring(6).toByteArray(StandardCharsets.UTF_8)
        val decoded: ByteArray

        try {
            decoded = Base64.getDecoder().decode(base64Token)
        } catch (e: IllegalArgumentException) {
            throw UniRuntimeException("Failed to decode basic authentication token")
        }

        val token = String(decoded, StandardCharsets.UTF_8)
        val delim = token.indexOf(":")

        if (delim == -1) {
            throw UniRuntimeException("Invalid basic authentication token")
        }

        return arrayOf(token.substring(0, delim), token.substring(delim + 1))
    }

    /**
     * 获得租户编号，从 header 中
     * 考虑到其它 framework 组件也会使用到租户编号，所以不得不放在 WebUtils 统一提供
     *
     * @param request 请求
     * @return 租户编号
     */
    fun getTenantId(request: HttpServletRequest): Long? {
        val tenantId = request.getHeader(WebConstant.HEADER_TENANT_ID)
        // 使用 Kotlin 标准库函数替代 StrUtil.isNotEmpty
        return if (!tenantId.isNullOrBlank()) {
            tenantId.toLongOrNull()
        } else {
            null
        }
    }
}

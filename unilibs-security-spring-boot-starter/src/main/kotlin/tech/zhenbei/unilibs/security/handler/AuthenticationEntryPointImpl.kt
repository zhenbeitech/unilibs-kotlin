package tech.zhenbei.unilibs.security.handler

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.AuthenticationEntryPoint

/**
 * 访问一个需要认证的 URL 资源，但是此时自己尚未认证（登录）的情况下，返回 UNAUTHORIZED 错误码，从而使前端重定向到登录页
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class AuthenticationEntryPointImpl : AuthenticationEntryPoint {

    companion object {
        private val log = LoggerFactory.getLogger(AuthenticationEntryPointImpl::class.java)
    }

    override fun commence(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authnEx: AuthenticationException
    ) {
        log.debug("[commence][访问 URL({}) 时，没有登录]", request.requestURI, authnEx)

        // 返回 401
        response.status = HttpStatus.UNAUTHORIZED.value()
        response.contentType = "application/json;charset=UTF-8"

        // 简化的 JSON 响应，避免依赖未迁移的工具类
        val jsonResponse = """
            {
                "code": ${HttpStatus.UNAUTHORIZED.value()},
                "message": "UNAUTHORIZED",
                "success": false
            }
        """.trimIndent()

        response.writer.write(jsonResponse)
    }
}

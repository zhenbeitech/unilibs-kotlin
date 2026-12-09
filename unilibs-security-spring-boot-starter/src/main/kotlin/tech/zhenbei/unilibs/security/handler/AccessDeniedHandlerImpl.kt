package tech.zhenbei.unilibs.security.handler

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.web.access.AccessDeniedHandler
import tech.zhenbei.unilibs.security.util.SecurityFrameworkUtils

/**
 * 访问一个需要认证的 URL 资源，已经认证（登录）但是没有权限的情况下，返回 FORBIDDEN 错误码
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class AccessDeniedHandlerImpl : AccessDeniedHandler {

    companion object {
        private val log = LoggerFactory.getLogger(AccessDeniedHandlerImpl::class.java)
    }

    override fun handle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        exception: AccessDeniedException
    ) {
        // 打印 warn 的原因是，不定期合并 warn，看看有没恶意破坏
        log.warn(
            "[commence][访问 URL({}) 时，用户({}) 权限不够]",
            request.requestURI,
            SecurityFrameworkUtils.getLoginEntityId(),
            exception
        )

        // 返回 403
        response.status = HttpStatus.FORBIDDEN.value()
        response.contentType = "application/json;charset=UTF-8"

        // 简化的 JSON 响应，避免依赖未迁移的工具类
        val jsonResponse = """
            {
                "code": ${HttpStatus.FORBIDDEN.value()},
                "message": "FORBIDDEN",
                "success": false
            }
        """.trimIndent()

        response.writer.write(jsonResponse)
    }
}

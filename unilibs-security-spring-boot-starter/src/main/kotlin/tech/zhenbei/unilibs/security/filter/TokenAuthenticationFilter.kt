package tech.zhenbei.unilibs.security.filter

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.web.filter.OncePerRequestFilter
import tech.zhenbei.unilibs.common.constant.HttpHeaderConstant
import tech.zhenbei.unilibs.common.exception.UniAbstractException
import tech.zhenbei.unilibs.security.domain.IAuthorizationEntity
import tech.zhenbei.unilibs.security.property.SecurityProperties
import tech.zhenbei.unilibs.security.service.IAuthorizationService
import tech.zhenbei.unilibs.security.util.SecurityFrameworkUtils

/**
 * Token 过滤器，验证 token 的有效性
 * 验证通过后，获得用户信息，并加入到 Spring Security 上下文
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class TokenAuthenticationFilter(
    private val securityProperties: SecurityProperties,
    private val authorizationService: IAuthorizationService<IAuthorizationEntity>
) : OncePerRequestFilter() {

    /**
     * 这里处理登录认证的问题
     * 只用来判断用户是谁，不做具体实现
     * 拿到 token，去相关实现判断该 token 是否有效，有效将用户放到一个标准接口中，同时注入到 SpringSecurity Authentication
     * Token 对应用户，可以用之前的实现方式，使用 Redis/MySQL/Memory
     */
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        // 取出 Token 值
        val token = SecurityFrameworkUtils.obtainAuthorization(request, HttpHeaderConstant.AUTHORIZATION)

        // 使用 Kotlin 标准库函数替代 StringUtils.isEmpty
        if (token.isNullOrBlank()) {
            // 无 Token 情况下，继续过滤链
            filterChain.doFilter(request, response)
            return
        }

        // 验证 Token，解析 AuthEntity
        val authEntity: IAuthorizationEntity

        try {
            authEntity = authorizationService.verify(token)
        } catch (ex: UniAbstractException) {
            response.contentType = HttpHeaderConstant.CONTENT_TYPE_JSON

            val printWriter = response.writer
            // 简化的错误响应，避免依赖未迁移的工具类
            val jsonResponse = """
                {
                    "code": ${ex.code},
                    "message": "${ex.message}",
                    "success": false
                }
            """.trimIndent()
            printWriter.write(jsonResponse)
            response.status = ex.httpStatus.value()

            return
        }

        // 从 AuthEntity 中取出 AccountEntity
        val accountBO = authEntity.data

        if (accountBO == null) {
            // 用户信息为空，继续过滤链
            filterChain.doFilter(request, response)
            return
        }

        // 回调，用来做检查
        try {
            authorizationService.callback(authEntity)
        } catch (ex: UniAbstractException) {
            response.contentType = HttpHeaderConstant.CONTENT_TYPE_JSON

            val printWriter = response.writer
            // 简化的错误响应，避免依赖未迁移的工具类
            val jsonResponse = """
                {
                    "code": ${ex.code},
                    "message": "${ex.message}",
                    "success": false
                }
            """.trimIndent()
            printWriter.write(jsonResponse)
            response.status = ex.httpStatus.value()

            return
        }

        // 设置当前用户
        SecurityFrameworkUtils.setLoginEntity(accountBO, authEntity, request)

        // 继续过滤链
        filterChain.doFilter(request, response)
    }
}

package tech.zhenbei.unilibs.web.filter

import jakarta.servlet.FilterChain
import jakarta.servlet.ServletException
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.web.filter.OncePerRequestFilter
import tech.zhenbei.unilibs.web.util.JakartaServletUtils
import java.io.IOException

/**
 * Request Body 缓存 Filter，实现它的可重复读取
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class CacheRequestBodyFilter : OncePerRequestFilter() {

    @Throws(IOException::class, ServletException::class)
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        filterChain.doFilter(CacheRequestBodyWrapper(request), response)
    }

    override fun shouldNotFilter(request: HttpServletRequest): Boolean {
        // 只处理 json 请求内容
        return !JakartaServletUtils.isJsonRequest(request)
    }
}

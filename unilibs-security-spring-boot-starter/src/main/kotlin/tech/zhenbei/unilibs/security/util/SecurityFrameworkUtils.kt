package tech.zhenbei.unilibs.security.util

import jakarta.servlet.ServletRequest
import jakarta.servlet.http.HttpServletRequest
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource
import tech.zhenbei.unilibs.common.constant.HttpHeaderConstant
import tech.zhenbei.unilibs.common.exception.UniAbstractException
import tech.zhenbei.unilibs.security.domain.IAccountEntity
import tech.zhenbei.unilibs.security.domain.IAuthorizationEntity

/**
 * 安全服务工具类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object SecurityFrameworkUtils {

    // 临时定义 WebConstant 常量，待 web 模块迁移后移除
    private object WebConstant {
        const val REQUEST_ATTRIBUTE_LOGIN_USER_ID = "login_user_id"
        const val REQUEST_ATTRIBUTE_LOGIN_USER = "login_user"
        const val REQUEST_ATTRIBUTE_LOGIN_AUTH_ENTITY = "login_auth_entity"
    }

    /**
     * 从请求中，获得认证 Token
     *
     * @param request 请求
     * @return 认证 Token
     */
    @JvmStatic
    fun obtainAuthorization(request: HttpServletRequest): String? {
        return obtainAuthorization(request, HttpHeaderConstant.AUTHORIZATION)
    }

    /**
     * 从请求中，获得认证 Token
     *
     * @param request 请求
     * @param header 认证 Token 对应的 Header 名字
     * @return 认证 Token
     */
    @JvmStatic
    fun obtainAuthorization(request: HttpServletRequest, header: String): String? {
        val authorizationValue = request.getHeader(header)

        // 使用 Kotlin 标准库函数替代 StringUtils.hasText
        if (authorizationValue.isNullOrBlank()) {
            return null
        }

        val index = authorizationValue.indexOf(HttpHeaderConstant.AUTHORIZATION_BEARER_PREFIX)

        return if (index != -1) {
            authorizationValue.substring(index + 7).trim()
        } else {
            authorizationValue
        }
    }

    /**
     * 设置当前用户
     *
     * @param loginUser 登录用户
     * @param authorizationEntity 授权实体
     * @param request 请求
     */
    @JvmStatic
    fun setLoginEntity(
        loginUser: IAccountEntity,
        authorizationEntity: IAuthorizationEntity,
        request: HttpServletRequest
    ) {
        // 创建 Authentication，并设置到上下文
        val authentication = buildAuthentication(loginUser, request)
        SecurityContextHolder.getContext().authentication = authentication

        // 额外设置到 request 中，用于 ApiAccessLogFilter 可以获取到用户编号
        setLoginEntityId(loginUser.id, request)
        setLoginEntity(loginUser, request)
        setLoginAuthEntity(authorizationEntity, request)
    }

    // ================================ 通过 Authentication ================================ //

    /**
     * 获得当前认证信息
     *
     * @return 认证信息
     */
    @JvmStatic
    fun getAuthentication(): Authentication? {
        val context = SecurityContextHolder.getContext()
        return context.authentication
    }

    /**
     * 获取当前用户
     *
     * @return 当前用户
     */
    @JvmStatic
    fun getLoginEntity(): IAccountEntity? {
        val authentication = getAuthentication() ?: return null
        return if (authentication.principal is IAccountEntity) {
            authentication.principal as IAccountEntity
        } else {
            null
        }
    }

    /**
     * 获得当前用户的编号，从上下文中
     *
     * @return 用户编号
     */
    @JvmStatic
    fun getLoginEntityId(): Long? {
        val loginEntity = getLoginEntity()
        // 使用 Kotlin 空安全特性替代 ObjectUtils.isNotEmpty
        return loginEntity?.id
    }

    // ================================ 通过 request ================================ //

    /**
     * 获得当前用户的编号，从请求中
     * 注意：该方法仅限于 framework 框架使用！！！
     *
     * @param request 请求
     * @return 用户编号
     */
    @JvmStatic
    fun getLoginEntityId(request: HttpServletRequest?): Long? {
        return request?.getAttribute(WebConstant.REQUEST_ATTRIBUTE_LOGIN_USER_ID) as? Long
    }

    @JvmStatic
    fun setLoginEntityId(userId: Long?, request: ServletRequest) {
        request.setAttribute(WebConstant.REQUEST_ATTRIBUTE_LOGIN_USER_ID, userId)
    }

    /**
     * 获得当前用户的类型
     * 注意：该方法仅限于 web 相关的 framework 组件使用！！！
     *
     * @param request 请求
     * @return 用户信息
     */
    @JvmStatic
    @Throws(UniAbstractException::class)
    fun getLoginEntity(request: HttpServletRequest?): IAccountEntity? {
        if (request == null) {
            return null
        }

        // 优先，从 Attribute 中获取
        val userType = request.getAttribute(WebConstant.REQUEST_ATTRIBUTE_LOGIN_USER)

        return if (userType != null) {
            userType as IAccountEntity
        } else {
            null
        }
    }

    /**
     * 设置用户类型
     *
     * @param user 用户信息
     * @param request 请求
     */
    @JvmStatic
    fun setLoginEntity(user: IAccountEntity, request: ServletRequest) {
        request.setAttribute(WebConstant.REQUEST_ATTRIBUTE_LOGIN_USER, user)
    }

    /**
     * 获得当前授权实体
     * 注意：该方法仅限于 web 相关的 framework 组件使用！！！
     *
     * @param request 请求
     * @return 授权实体
     */
    @JvmStatic
    @Throws(UniAbstractException::class)
    fun getLoginAuthEntity(request: HttpServletRequest?): IAuthorizationEntity? {
        if (request == null) {
            return null
        }

        // 优先，从 Attribute 中获取
        val userType = request.getAttribute(WebConstant.REQUEST_ATTRIBUTE_LOGIN_AUTH_ENTITY)

        return if (userType != null) {
            userType as IAuthorizationEntity
        } else {
            null
        }
    }

    /**
     * 设置授权实体
     *
     * @param entity 授权实体
     * @param request 请求
     */
    @JvmStatic
    fun setLoginAuthEntity(entity: IAuthorizationEntity, request: ServletRequest) {
        // 避免重复
        entity.setData(entity.data!!)
        request.setAttribute(WebConstant.REQUEST_ATTRIBUTE_LOGIN_AUTH_ENTITY, entity)
    }

    // ================================ private ================================ //

    private fun buildAuthentication(loginUser: IAccountEntity, request: HttpServletRequest): Authentication {
        // 创建 UsernamePasswordAuthenticationToken 对象
        val authenticationToken = UsernamePasswordAuthenticationToken(
            loginUser,
            null,
            emptyList()
        )
        authenticationToken.details = WebAuthenticationDetailsSource().buildDetails(request)

        return authenticationToken
    }
}

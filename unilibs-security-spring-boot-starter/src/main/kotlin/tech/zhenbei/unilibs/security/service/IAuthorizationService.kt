package tech.zhenbei.unilibs.security.service

import jakarta.servlet.http.HttpServletRequest
import tech.zhenbei.unilibs.common.exception.UniAbstractException
import tech.zhenbei.unilibs.security.domain.IAuthorizationEntity

/**
 * 授权服务接口
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
interface IAuthorizationService<T : IAuthorizationEntity> {

    /**
     * 验证 Token
     *
     * @param request HTTP请求
     * @return 授权实体
     * @throws UniAbstractException 验证异常
     */
    @Throws(UniAbstractException::class)
    fun verify(request: HttpServletRequest): T

    /**
     * 验证 Token
     *
     * @param token 令牌
     * @return 授权实体  
     * @throws UniAbstractException 验证异常
     */
    @Throws(UniAbstractException::class)
    fun verify(token: String): T

    /**
     * 回调
     *
     * @param authorizationEntity 授权实体
     * @return 授权实体
     * @throws UniAbstractException 回调异常
     */
    @Throws(UniAbstractException::class)
    fun callback(authorizationEntity: T): T

    /**
     * 生成 token
     * 将 token & entity 进行 cache
     *
     * @param entity 授权实体
     * @return 授权实体
     */
    fun afterLogin(entity: T): T

    /**
     * 清除 token
     *
     * @param entity 授权实体
     */
    fun afterLogout(entity: T)

    /**
     * 踢出该用户
     *
     * @param accountKey 账号键
     */
    fun kickoutByAccountKey(accountKey: String)

    /**
     * 清空所有缓存
     */
    fun clear()
}

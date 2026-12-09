package tech.zhenbei.unilibs.security.domain

import java.time.LocalDateTime

/**
 * 当前登录账号（缓存）信息
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
interface IAuthorizationEntity {

    val tokenKey: String?

    val token: String?

    val expireAt: LocalDateTime?

    val data: IAccountEntity?

    fun setTokenKey(tokenKey: String): IAuthorizationEntity

    fun setToken(token: String): IAuthorizationEntity

    fun setExpireAt(expireTime: LocalDateTime): IAuthorizationEntity

    fun setData(data: IAccountEntity): IAuthorizationEntity
}

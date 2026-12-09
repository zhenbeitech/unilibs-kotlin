package tech.zhenbei.unilibs.security.domain

/**
 * 当前登录账号信息
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
interface IAccountEntity {

    val id: Long?

    fun audience(): String

    fun loginTypeStr(): String
}

package tech.zhenbei.unilibs.wecom.service

import me.chanjar.weixin.common.error.WxErrorException
import me.chanjar.weixin.cp.bean.WxCpOauth2UserInfo
import me.chanjar.weixin.cp.bean.WxCpUserDetail

/**
 * 企业微信OAuth2服务接口（接口存根版本）
 * 
 * 注意：这是一个简化的接口存根实现，需要在具体项目中集成企业微信SDK
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
interface IWecomSaasOAuth2Service {

    /**
     * 构造oauth2授权的url连接
     */
    fun buildAuthorizationUrl(state: String): String

    /**
     * 构造oauth2授权的url连接
     */
    fun buildAuthorizationUrl(redirectUri: String, state: String): String

    /**
     * 构造oauth2授权的url连接
     */
    fun buildAuthorizationUrl(redirectUri: String, state: String, scope: String): String

    /**
     * 用oauth2获取用户信息
     */
    @Throws(WxErrorException::class)
    fun getUserInfo(code: String): WxCpOauth2UserInfo?

    /**
     * 根据code获取成员信息
     */
    @Throws(WxErrorException::class)
    fun getUserInfo(agentId: Int, code: String): WxCpOauth2UserInfo?

    /**
     * 获取家校访问用户身份
     */
    @Throws(WxErrorException::class)
    fun getSchoolUserInfo(code: String): WxCpOauth2UserInfo?

    /**
     * 使用user_ticket获取成员详情
     */
    @Throws(WxErrorException::class)
    fun getUserDetail(userTicket: String): WxCpUserDetail?
}


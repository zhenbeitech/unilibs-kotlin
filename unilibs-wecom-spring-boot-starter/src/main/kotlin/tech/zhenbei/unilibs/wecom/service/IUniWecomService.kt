package tech.zhenbei.unilibs.wecom.service

import me.chanjar.weixin.cp.api.WxCpService
import me.chanjar.weixin.cp.bean.WxCpOauth2UserInfo

/**
 * 企业微信服务接口（接口存根版本）
 * 
 * 注意：这是一个简化的接口存根实现，需要在具体项目中集成企业微信SDK
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
interface IUniWecomService : WxCpService {
    /**
     * 获取访问Token
     */
    override fun getAccessToken(): String

    /**
     * 根据code获取用户信息
     */
    fun getUserInfo(code: String): WxCpOauth2UserInfo?

    /**
     * 发送消息
     */
    fun sendMessage(message: WecomMessage): String?

    /**
     * 创建部门
     */
    fun createDepartment(department: WecomDepartment): String?

    /**
     * 获取部门列表
     */
    fun getDepartmentList(departmentId: Int? = null): List<WecomDepartment>

    /**
     * 创建用户
     */
    fun createUser(user: WecomUser): String?

    /**
     * 获取用户列表
     */
    fun getUserList(departmentId: Int, fetchChild: Boolean = false): List<WecomUser>
}

/**
 * 企业微信用户信息
 */
data class WecomUserInfo(
    var userId: String? = null,
    var deviceId: String? = null,
    var userTicket: String? = null,
    var expiresIn: Int? = null,
    var openId: String? = null
)

/**
 * 企业微信消息
 */
data class WecomMessage(
    var touser: String? = null,
    var toparty: String? = null,
    var totag: String? = null,
    var msgtype: String = "text",
    var agentid: Int = 0,
    var content: String? = null,
    var safe: Int = 0
)

/**
 * 企业微信部门
 */
data class WecomDepartment(
    var id: Int? = null,
    var name: String? = null,
    var nameEn: String? = null,
    var parentid: Int = 1,
    var order: Int = 0
)

/**
 * 企业微信用户
 */
data class WecomUser(
    var userid: String? = null,
    var name: String? = null,
    var alias: String? = null,
    var mobile: String? = null,
    var department: List<Int> = emptyList(),
    var position: String? = null,
    var gender: String? = null,
    var email: String? = null,
    var isLeaderInDept: List<Int> = emptyList(),
    var enable: Int = 1,
    var avatar: String? = null,
    var telephone: String? = null,
    var address: String? = null
)

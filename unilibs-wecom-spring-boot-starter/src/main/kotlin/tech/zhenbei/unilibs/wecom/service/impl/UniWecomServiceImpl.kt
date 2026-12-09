package tech.zhenbei.unilibs.wecom.service.impl

import me.chanjar.weixin.common.error.WxErrorException
import me.chanjar.weixin.cp.api.impl.WxCpServiceImpl
import me.chanjar.weixin.cp.bean.WxCpOauth2UserInfo
import org.slf4j.LoggerFactory
import tech.zhenbei.unilibs.wecom.service.IUniWecomService
import tech.zhenbei.unilibs.wecom.service.WecomDepartment
import tech.zhenbei.unilibs.wecom.service.WecomMessage
import tech.zhenbei.unilibs.wecom.service.WecomUser

/**
 * 企业微信服务实现（接口存根版本）
 * 
 * 注意：这是一个简化的接口存根实现，需要在具体项目中集成企业微信SDK
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
class UniWecomServiceImpl : WxCpServiceImpl(), IUniWecomService {

    private val log = LoggerFactory.getLogger(UniWecomServiceImpl::class.java)

    override fun getAccessToken(): String {
        return super.getAccessToken()
    }

    override fun getUserInfo(code: String): WxCpOauth2UserInfo? {
        return try {
            this.oauth2Service.getUserInfo(code)
        } catch (ex: WxErrorException) {
            log.error("getUserInfo() error: ${ex.message}", ex)
            null
        }
    }

    override fun sendMessage(message: WecomMessage): String? {
        log.warn("UniWecomServiceImpl.sendMessage() - 接口存根实现，请在具体项目中集成企业微信SDK")
        log.info("发送消息: touser=${message.touser}, content=${message.content}")
        return "stub_message_id"
    }

    override fun createDepartment(department: WecomDepartment): String? {
        log.warn("UniWecomServiceImpl.createDepartment() - 接口存根实现，请在具体项目中集成企业微信SDK")
        log.info("创建部门: name=${department.name}")
        return "1001"
    }

    override fun getDepartmentList(departmentId: Int?): List<WecomDepartment> {
        log.warn("UniWecomServiceImpl.getDepartmentList() - 接口存根实现，请在具体项目中集成企业微信SDK")
        return listOf(
            WecomDepartment(
                id = 1,
                name = "根部门",
                parentid = 0,
                order = 1
            ),
            WecomDepartment(
                id = 2,
                name = "研发部",
                parentid = 1,
                order = 2
            )
        )
    }

    override fun createUser(user: WecomUser): String? {
        log.warn("UniWecomServiceImpl.createUser() - 接口存根实现，请在具体项目中集成企业微信SDK")
        log.info("创建用户: userid=${user.userid}, name=${user.name}")
        return "success"
    }

    override fun getUserList(departmentId: Int, fetchChild: Boolean): List<WecomUser> {
        log.warn("UniWecomServiceImpl.getUserList() - 接口存根实现，请在具体项目中集成企业微信SDK")
        return listOf(
            WecomUser(
                userid = "test001",
                name = "测试用户",
                mobile = "13800138000",
                department = listOf(departmentId),
                position = "开发工程师",
                enable = 1
            )
        )
    }
}

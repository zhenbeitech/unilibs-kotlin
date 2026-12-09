package tech.zhenbei.unilibs.wechat.service.impl

import me.chanjar.weixin.mp.api.WxMpService
import me.chanjar.weixin.mp.api.impl.WxMpServiceHttpClientImpl
import org.slf4j.LoggerFactory
import tech.zhenbei.unilibs.wechat.service.IUniWechatWempService

/**
 * 微信公众号服务实现（接口存根版本）
 * 
 * 注意：这是一个简化的接口存根实现，需要在具体项目中集成微信SDK
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
class UniWechatWempServiceImpl() : IUniWechatWempService, WxMpService by createWxMpService() {

    private val log = LoggerFactory.getLogger(UniWechatWempServiceImpl::class.java)

    companion object {
        @JvmStatic
        private fun createWxMpService(): WxMpService {
            return WxMpServiceHttpClientImpl()
        }
    }
}

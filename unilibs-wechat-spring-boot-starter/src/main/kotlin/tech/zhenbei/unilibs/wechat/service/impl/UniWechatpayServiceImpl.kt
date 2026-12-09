package tech.zhenbei.unilibs.wechat.service.impl

import com.github.binarywang.wxpay.service.WxPayService
import com.github.binarywang.wxpay.service.impl.WxPayServiceImpl
import org.slf4j.LoggerFactory
import tech.zhenbei.unilibs.wechat.service.IUniWechatpayService

/**
 * 微信支付服务实现（接口存根版本）
 * 
 * 注意：这是一个简化的接口存根实现，需要在具体项目中集成微信SDK
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
class UniWechatpayServiceImpl() : IUniWechatpayService, WxPayService by createWxPayService() {

    private val log = LoggerFactory.getLogger(UniWechatpayServiceImpl::class.java)


    companion object {
        @JvmStatic
        private fun createWxPayService(): WxPayService {
            return WxPayServiceImpl()
        }
    }
}

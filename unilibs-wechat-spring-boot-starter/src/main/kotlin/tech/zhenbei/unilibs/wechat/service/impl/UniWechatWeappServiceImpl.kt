package tech.zhenbei.unilibs.wechat.service.impl

import cn.binarywang.wx.miniapp.api.WxMaService
import cn.binarywang.wx.miniapp.api.impl.WxMaServiceHttpClientImpl
import tech.zhenbei.unilibs.wechat.service.IUniWechatWeappService

/**
 * 委托 WxMaService，避免实现大量抽象方法，同时对外仍是 WxMaService 类型。
 */
class UniWechatWeappServiceImpl() : IUniWechatWeappService, WxMaService by createWxMaService() {

    companion object {
        @JvmStatic
        private fun createWxMaService(): WxMaService {
            return WxMaServiceHttpClientImpl()
        }
    }
}

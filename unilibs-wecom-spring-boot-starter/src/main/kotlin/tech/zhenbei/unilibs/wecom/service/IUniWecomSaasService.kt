package tech.zhenbei.unilibs.wecom.service

import me.chanjar.weixin.common.error.WxErrorException
import me.chanjar.weixin.cp.bean.WxCpTpPreauthCode
import me.chanjar.weixin.cp.tp.service.WxCpTpService

/**
 * 企业微信第三方服务
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
interface IUniWecomSaasService : WxCpTpService {

    /**
     * 获取预授权码
     * https://developer.work.weixin.qq.com/document/path/90601
     */
    @Throws(WxErrorException::class)
    fun getPreAuthCode(): WxCpTpPreauthCode
}

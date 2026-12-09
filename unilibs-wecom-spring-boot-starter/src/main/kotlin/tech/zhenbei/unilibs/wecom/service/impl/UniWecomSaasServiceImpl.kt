package tech.zhenbei.unilibs.wecom.service.impl

import me.chanjar.weixin.common.error.WxErrorException
import me.chanjar.weixin.cp.bean.WxCpTpPreauthCode
import me.chanjar.weixin.cp.constant.WxCpApiPathConsts.Tp.GET_PREAUTH_CODE
import me.chanjar.weixin.cp.tp.service.impl.WxCpTpServiceApacheHttpClientImpl
import org.springframework.stereotype.Service
import tech.zhenbei.unilibs.wecom.service.IUniWecomSaasService

/**
 * 企业微信第三方服务实现
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Service
class UniWecomSaasServiceImpl : WxCpTpServiceApacheHttpClientImpl(), IUniWecomSaasService {

    @Throws(WxErrorException::class)
    override fun getPreAuthCode(): WxCpTpPreauthCode {
        val apiUrl = configStorage.getApiUrl(GET_PREAUTH_CODE)
        val result = get(apiUrl, null)
        return WxCpTpPreauthCode.fromJson(result)
    }
}

package tech.zhenbei.unilibs.wecom.domain.externalcontact.bo

import com.google.gson.annotations.SerializedName
import me.chanjar.weixin.cp.bean.WxCpBaseResp
import me.chanjar.weixin.cp.util.json.WxCpGsonBuilder

/**
 * WecomQrcodeWayBO
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class WecomQrcodeWayBO : WxCpBaseResp() {
    @SerializedName("config_id")
    var configId: String? = null

    @SerializedName("qr_code")
    var qrCode: String? = null

    override fun toJson(): String = WxCpGsonBuilder.create().toJson(this)

    companion object {
        @JvmStatic
        fun fromJson(json: String): WecomQrcodeWayBO =
            WxCpGsonBuilder.create().fromJson(json, WecomQrcodeWayBO::class.java)

        @JvmStatic
        fun error(errMsg: String): WecomQrcodeWayBO = WecomQrcodeWayBO().apply {
            // 微信返回的基础响应字段
            this.errcode = -1L
            this.errmsg = errMsg
        }
    }
}
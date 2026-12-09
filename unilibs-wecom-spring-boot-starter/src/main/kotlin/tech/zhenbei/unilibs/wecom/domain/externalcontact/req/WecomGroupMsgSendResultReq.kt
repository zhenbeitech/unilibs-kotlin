package tech.zhenbei.unilibs.wecom.domain.externalcontact.req

import com.google.gson.annotations.SerializedName
import me.chanjar.weixin.cp.util.json.WxCpGsonBuilder

/**
 * WecomGroupMsgSendResultReq
 */
class WecomGroupMsgSendResultReq : WecomPageBaseReq() {
    @SerializedName("msgid")
    var msgId: String? = null

    @SerializedName("userid")
    var userId: String? = null

    fun toJson(): String = WxCpGsonBuilder.create().toJson(this)

    companion object {
        @JvmStatic
        fun fromJson(json: String): WecomGroupMsgSendResultReq =
            WxCpGsonBuilder.create().fromJson(json, WecomGroupMsgSendResultReq::class.java)
    }
}
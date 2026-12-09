package tech.zhenbei.unilibs.wecom.domain.externalcontact.req

import com.google.gson.annotations.SerializedName
import me.chanjar.weixin.cp.util.json.WxCpGsonBuilder

/**
 * WecomGroupMsgTaskReq
 */
class WecomGroupMsgTaskReq : WecomPageBaseReq() {
    @SerializedName("msgid")
    var msgId: String? = null

    fun toJson(): String = WxCpGsonBuilder.create().toJson(this)

    companion object {
        @JvmStatic
        fun fromJson(json: String): WecomGroupMsgTaskReq =
            WxCpGsonBuilder.create().fromJson(json, WecomGroupMsgTaskReq::class.java)
    }
}
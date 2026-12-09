package tech.zhenbei.unilibs.wecom.domain.externalcontact.bo

import com.google.gson.annotations.SerializedName
import me.chanjar.weixin.cp.util.json.WxCpGsonBuilder
import tech.zhenbei.unilibs.wecom.domain.WecomBaseBO
import tech.zhenbei.unilibs.wecom.enums.CustomerMsgSendStatusEnum

/**
 * WecomGroupMsgSendResultBO
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class WecomGroupMsgSendResultBO : WecomBaseBO() {
    @SerializedName("next_cursor")
    var nextCursor: String? = null

    @SerializedName("send_list")
    var sendList: List<SendInfo>? = null

    data class SendInfo(
        @SerializedName("external_userid")
        var externalUserId: String? = null,
        @SerializedName("chat_id")
        var chatId: String? = null,
        @SerializedName("userid")
        var userId: String? = null,
        var status: CustomerMsgSendStatusEnum? = null,
        @SerializedName("send_time")
        var sendTime: Long? = null
    )

    companion object {
        @JvmStatic
        fun fromJson(json: String): WecomGroupMsgSendResultBO =
            WxCpGsonBuilder.create().fromJson(json, WecomGroupMsgSendResultBO::class.java)
    }

    fun toJson(): String = WxCpGsonBuilder.create().toJson(this)
}

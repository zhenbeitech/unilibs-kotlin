package tech.zhenbei.unilibs.wecom.domain.externalcontact.bo

import com.google.gson.annotations.SerializedName
import me.chanjar.weixin.cp.util.json.WxCpGsonBuilder
import tech.zhenbei.unilibs.wecom.domain.WecomBaseBO

/**
 * WecomGroupMsgTaskBO
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class WecomGroupMsgTaskBO : WecomBaseBO() {
    @SerializedName("next_cursor")
    var nextCursor: String? = null

    @SerializedName("task_list")
    var taskList: List<TaskInfo>? = null

    data class TaskInfo(
        @SerializedName("userid")
        var userId: String? = null,
        var status: Int? = null,
        @SerializedName("send_time")
        var sendTime: String? = null
    )

    companion object {
        @JvmStatic
        fun fromJson(json: String): WecomGroupMsgTaskBO =
            WxCpGsonBuilder.create().fromJson(json, WecomGroupMsgTaskBO::class.java)
    }

    fun toJson(): String = WxCpGsonBuilder.create().toJson(this)
}

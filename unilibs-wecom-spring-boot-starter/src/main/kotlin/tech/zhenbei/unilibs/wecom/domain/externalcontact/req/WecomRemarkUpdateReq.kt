package tech.zhenbei.unilibs.wecom.domain.externalcontact.req

import com.google.gson.annotations.SerializedName
import me.chanjar.weixin.cp.util.json.WxCpGsonBuilder

/**
 * WecomRemarkUpdateReq
 */
class WecomRemarkUpdateReq {
    @SerializedName("userid")
    var userId: String? = null

    @SerializedName("external_userid")
    var externalUserId: String? = null

    var remark: String? = null
    var description: String? = null

    @SerializedName("remark_company")
    var remarkCompany: String? = null

    @SerializedName("remark_mobiles")
    var remarkMobiles: List<String>? = null

    @SerializedName("remark_pic_mediaid")
    var remarkPicMediaId: String? = null

    fun toJson(): String = WxCpGsonBuilder.create().toJson(this)

    companion object {
        @JvmStatic
        fun fromJson(json: String): WecomRemarkUpdateReq =
            WxCpGsonBuilder.create().fromJson(json, WecomRemarkUpdateReq::class.java)
    }
}
package tech.zhenbei.unilibs.wecom.domain.wecomauth.bo

import me.chanjar.weixin.cp.util.json.WxCpGsonBuilder

/**
 * WecomAuthUrlBO
 */
data class WecomAuthUrlBO(
    var url: String? = null
) {
    fun toJson(): String = WxCpGsonBuilder.create().toJson(this)

    companion object {
        @JvmStatic
        fun fromJson(json: String): WecomAuthUrlBO =
            WxCpGsonBuilder.create().fromJson(json, WecomAuthUrlBO::class.java)
    }
}
package tech.zhenbei.unilibs.wechat.enums

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue

/**
 * 公众号帐号类型：wemp 统称下的服务号/订阅号判别字段
 * （规范：微信家族词根命名规范）
 *
 * 与微信官方 accountType 原始码的映射：0 订阅号、1 历史老帐号升级后的订阅号
 * （0/1 均归 SUBSCRIPTION）、2 服务号（SERVICE）。
 */
enum class WempAccountTypeEnum(val value: String) {
    /** 订阅号 */
    SUBSCRIPTION("subscription"),

    /** 服务号 */
    SERVICE("service");

    @JsonValue
    fun toValue(): String = value

    companion object {
        @JsonCreator
        @JvmStatic
        fun fromValue(v: String?): WempAccountTypeEnum? =
            if (v == null) null else values().find { it.value.equals(v, ignoreCase = true) }

        /** 微信官方 accountType 原始码 → 判别枚举；未知码返回 null */
        @JvmStatic
        fun fromWechatAccountType(code: Int?): WempAccountTypeEnum? = when (code) {
            0, 1 -> SUBSCRIPTION
            2 -> SERVICE
            else -> null
        }
    }
}

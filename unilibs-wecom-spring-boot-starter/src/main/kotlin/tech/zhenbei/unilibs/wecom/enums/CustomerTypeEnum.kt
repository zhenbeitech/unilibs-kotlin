package tech.zhenbei.unilibs.wecom.enums

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue

/**
 * CustomerTypeEnum
 *
 * 好友类型：1微信用户，2企业微信用户
 */
enum class CustomerTypeEnum(val code: Int, val desc: String) {
    OTHER(0, ""),
    WECHAT(1, "1表示该外部联系人是微信用户"),
    WECOM(2, "2表示该外部联系人是企业微信用户");

    @JsonValue
    fun toValue(): Int = code

    companion object {
        @JsonCreator
        @JvmStatic
        fun fromValue(value: Int?): CustomerTypeEnum? =
            if (value == null) null else values().find { it.code == value }

        @JvmStatic
        fun getNameByValue(value: Int): CustomerTypeEnum? =
            values().find { it.code == value }
    }
}
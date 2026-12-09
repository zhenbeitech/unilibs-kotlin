package tech.zhenbei.unilibs.wecom.enums

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue

/**
 * CustomerGenderEnum
 *
 * 性别：0未知，1男，2女
 */
enum class CustomerGenderEnum(val code: Int, val paramValue: Int, val desc: String) {
    UNKNOW(0, 37591, "未知"),
    MALE(1, 157, "男"),
    FEMALE(2, 158, "女");

    @JsonValue
    fun toValue(): Int = code

    companion object {
        @JsonCreator
        @JvmStatic
        fun fromValue(value: Int?): CustomerGenderEnum? =
            if (value == null) null else values().find { it.code == value }

        @JsonCreator
        @JvmStatic
        fun fromValue(value: String?): CustomerGenderEnum? =
            if (value.isNullOrEmpty()) null else values().find { it.code.toString() == value }

        @JvmStatic
        fun getNameByParamValue(value: Int?): CustomerGenderEnum? =
            if (value == null) UNKNOW else values().find { it.paramValue == value || it.code == value }

        @JvmStatic
        fun getNameByParamValue(value: String?): CustomerGenderEnum? =
            if (value.isNullOrEmpty()) UNKNOW else values().find { it.paramValue.toString() == value || it.code.toString() == value }
    }
}
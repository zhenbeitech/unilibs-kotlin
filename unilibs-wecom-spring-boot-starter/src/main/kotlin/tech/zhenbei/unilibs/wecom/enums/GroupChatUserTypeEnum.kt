package tech.zhenbei.unilibs.wecom.enums

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue

/**
 * 会话留存用户类型
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
enum class GroupChatUserTypeEnum(private val codeValue: Int) {
    /** 外部联系人 */
    EXTERNAL_USER(1),

    /** 企业员工 */
    USER(2),

    /** 群成员 */
    CHAT(3);

    @JsonValue
    fun toValue(): Int = codeValue

    /**
     * 获取代码值 - 为Java兼容性返回Integer包装类型
     */
    @JvmName("getCode")
    fun getCode(): Int? = codeValue

    companion object {
        @JsonCreator
        @JvmStatic
        fun fromValue(value: Int?): GroupChatUserTypeEnum? =
            if (value == null) null else values().find { it.codeValue == value }
    }
}
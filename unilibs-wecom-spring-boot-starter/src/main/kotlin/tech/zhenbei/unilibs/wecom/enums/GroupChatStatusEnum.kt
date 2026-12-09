package tech.zhenbei.unilibs.wecom.enums

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue

/**
 * 群聊状态 删除/更新
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
enum class GroupChatStatusEnum(val code: Int) {
    /** 更新 */
    UPDATE(1),

    /** 删除 */
    DEL(-1);

    @JsonValue
    fun toValue(): Int = code

    companion object {
        @JsonCreator
        @JvmStatic
        fun fromValue(value: Int?): GroupChatStatusEnum? =
            if (value == null) null else values().find { it.code == value }
    }
}
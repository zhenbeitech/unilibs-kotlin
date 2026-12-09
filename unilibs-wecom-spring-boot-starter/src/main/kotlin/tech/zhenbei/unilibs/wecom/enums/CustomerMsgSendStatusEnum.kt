package tech.zhenbei.unilibs.wecom.enums

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue

/**
 * CustomerMsgSendStatusEnum
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
enum class CustomerMsgSendStatusEnum(val code: Int, val desc: String) {
    // -1发送失败 0未发送 1已发送 2因客户不是好友导致发送失败 3接收上限
    FAIL(-1, "-1发送失败"),
    UNSEND(0, "0未发送"),
    SENT(1, "1已发送"),
    FAILURE(2, "2因客户不是好友导致发送失败"),
    FAILURE_LIMIT(3, "3接收上限");

    @JsonValue
    fun toValue(): Int = code

    companion object {
        @JsonCreator
        @JvmStatic
        fun fromValue(value: Int): CustomerMsgSendStatusEnum? = values().find { it.code == value }
    }
}
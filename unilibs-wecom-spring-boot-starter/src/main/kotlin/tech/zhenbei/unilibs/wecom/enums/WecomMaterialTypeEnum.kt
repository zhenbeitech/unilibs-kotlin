package tech.zhenbei.unilibs.wecom.enums

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue

/**
 * 企业微信 素材类型
 * 图片（image）、语音（voice）、视频（video），普通文件（file）
 */
enum class WecomMaterialTypeEnum(val value: String) {
    IMAGE("image"),
    VOICE("voice"),
    VIDEO("video"),
    FILE("file");

    @JsonValue
    fun toValue(): String = value

    companion object {
        @JsonCreator
        @JvmStatic
        fun fromValue(v: String?): WecomMaterialTypeEnum? =
            if (v == null) null else values().find { it.value.equals(v, ignoreCase = true) }
    }
}
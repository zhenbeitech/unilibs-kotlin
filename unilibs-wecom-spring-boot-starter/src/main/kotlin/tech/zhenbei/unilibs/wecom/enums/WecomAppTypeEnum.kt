package tech.zhenbei.unilibs.wecom.enums

/**
 * 企业微信应用类型
 */
enum class WecomAppTypeEnum(val code: Int) {
    /** 网页应用 */
    WEB(1),

    /** 第三方应用 */
    THIRD(2);
}
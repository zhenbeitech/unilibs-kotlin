package tech.zhenbei.unilibs.common.exception

import org.springframework.http.HttpStatus

/**
 * 错误码对象
 * 
 * 全局错误码，占用 [0, 999], 参见 GlobalErrorCodeConstants
 * 业务错误码形态为 HTTP 3 位 + 子码 2 位（如 40901），十位分段已废弃（REST 标准 §八.4 R2 不采用）
 * 
 * TODO: 错误码设计成对象的原因，为未来的 i18n 国际化做准备
 * 
 * 🔍 **问题标识**:
 * 1. ✅ 原Java使用record，设计简洁
 * 2. ✅ 改进：使用data class，提供更好的Kotlin互操作性
 * 3. ⚠️  参数名code可能与HttpStatus的code属性混淆，建议重命名
 * 
 * @param httpStatus HTTP状态码
 * @param message 错误提示消息
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Deprecated(
    message = "R6 退役中（2026-10-28 标废弃）：改用 tech.zhenbei.unilibs.rest.problem.ProblemCodes" +
        "（string 码标准码表）+ ProblemRegistry 双语文案目录；删除于后续清理批执行",
)
data class ErrorCode(
    val httpStatus: HttpStatus,  // 改进：重命名避免混淆
    val message: String          // 改进：重命名为更清晰的名称
) {

    /**
     * 为Java互操作性提供的getter方法
     */
    @JvmName("getCode")
    @Deprecated("使用httpStatus属性", ReplaceWith("httpStatus"))
    fun getCode(): HttpStatus = httpStatus

    /**
     * 为Java互操作性提供的getter方法
     */
    @JvmName("getMsg")
    @Deprecated("使用message属性", ReplaceWith("message"))
    fun getMsg(): String = message
}

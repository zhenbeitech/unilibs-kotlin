package tech.zhenbei.unilibs.logger.enums

/**
 * ResponseResult
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
enum class ResponseResult(private var displayName: String) {
    SUCCESS("Success"),
    BUSINESS_ERROR("BusinessError"),
    SYS_ERROR("SysError"),
    NONE("None");

    fun getName(): String = displayName

    fun setName(name: String) {
        this.displayName = name
    }
}
package tech.zhenbei.unilibs.logger.enums

/**
 * LogTypeEnum
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
enum class LogTypeEnum(private var displayName: String) {
    CONTROLLER("Controller"),
    METHOD("Method"),
    LOG("Log");

    fun getName(): String = displayName

    fun setName(name: String) {
        this.displayName = name
    }
}
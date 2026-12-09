package tech.zhenbei.unilibs.common.enums

/**
 * AOP 切面位置枚举
 * 
 * 🔍 **问题标识**:
 * 1. ✅ 原设计简洁合理
 * 2. ✅ 枚举值清晰明了，对应Spring AOP的切面类型
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
enum class AopPositionEnum {

    /**
     * 前置通知
     */
    BEFORE,

    /**
     * 后置通知
     */
    AFTER,

    /**
     * 异常通知
     */
    AFTER_THROWING
}

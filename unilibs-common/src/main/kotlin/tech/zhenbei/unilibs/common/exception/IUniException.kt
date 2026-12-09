package tech.zhenbei.unilibs.common.exception

import org.springframework.http.HttpStatus
import tools.jackson.databind.node.ObjectNode

/**
 * 统一异常接口
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原接口设计混合了Int和Integer类型，不一致
 * 2. ✅ 改进：统一使用Int类型，避免空指针问题
 * 3. ✅ 保持与Java的良好互操作性
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Deprecated(
    message = "R6 单一错误契约上线（2026-10-28），遗留 int 码体系退役中：域层错误改抛 " +
        "tech.zhenbei.unilibs.rest.problem.ProblemException（string 码，不实现本接口），" +
        "出口统一装配 problem+json；本族暂留作适配层，删除于后续清理批执行",
)
interface IUniException {

    /**
     * 获取HTTP状态码
     */
    val httpStatus: HttpStatus

    /**
     * 获取错误码
     */
    val code: Int  // 改进：使用Int替代Integer，避免空指针

    /**
     * 获取错误消息
     */
    val message: String

    /**
     * 是否为业务异常
     */
    val isBusinessException: Boolean

    /**
     * 转换为简单的JSON对象
     */
    fun toSimpleJson(): ObjectNode
}

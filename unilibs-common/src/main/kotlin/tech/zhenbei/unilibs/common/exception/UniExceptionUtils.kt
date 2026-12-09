package tech.zhenbei.unilibs.common.exception

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import java.util.concurrent.ConcurrentHashMap

/**
 * 统一异常工具类
 * 
 * 目的在于，格式化异常信息提示。
 * 考虑到 String.format 在参数不正确时会报错，因此使用 {} 作为占位符，并使用 doFormat 方法来格式化
 * 
 * 因为 MESSAGES 里面默认是没有异常信息提示的模板的，所以需要使用方自己初始化进去。目前想到的有几种方式：
 * 
 * 1. 异常提示信息，写在枚举类中，例如说，ErrorCodeEnum 类 + ServiceExceptionConfiguration
 * 2. 异常提示信息，写在 .properties 等等配置文件
 * 3. 异常提示信息，写在 Apollo 等等配置中心中，从而实现可动态刷新
 * 4. 异常提示信息，存储在 db 等等数据库中，从而实现可动态刷新
 * 
 * 🔍 **问题标识**:   
 * 1. ❌ 原Java代码依赖Guava的@VisibleForTesting注解，增加外部依赖
 * 2. ❌ 使用Integer作为key，可能存在装箱开箱性能问题
 * 3. ✅ 改进：移除Guava依赖，使用标准库实现
 * 4. ✅ 改进：使用Int替代Integer，提高性能
 * 5. ✅ 改进：使用更Kotlin化的字符串处理方式
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Deprecated(
    message = "R6 退役中（2026-10-28 标废弃）：错误文案改经 " +
        "tech.zhenbei.unilibs.rest.problem.ProblemRegistry 装配期注册" +
        "（registerProblem/registerProblemText 双语文案），异常抛 ProblemException；" +
        "删除于后续清理批执行",
)
object UniExceptionUtils {

    private val logger = LoggerFactory.getLogger(UniExceptionUtils::class.java)

    /**
     * 错误码提示模板
     */
    private val messages: MutableMap<Int, String> = ConcurrentHashMap()

    /**
     * 批量添加错误消息模板
     */
    @JvmStatic
    fun putAll(messages: Map<Int, String>) {
        this.messages.putAll(messages)
    }

    /**
     * 添加错误消息模板
     */
    @JvmStatic
    fun put(code: Int, message: String) {
        messages[code] = message
    }

    /**
     * 删除错误消息模板
     */
    @JvmStatic
    fun delete(code: Int) {
        messages.remove(code)
    }

    // ========== 和 UniAbstractException 的集成 ==========

    /**
     * 创建指定编号的异常
     *
     * @param code 状态码
     * @return 异常
     */
    @JvmStatic
    fun exception(code: HttpStatus): UniAbstractException {
        return exception(code, messages[code.value()])
    }

    /**
     * 创建指定编号的异常
     *
     * @param code   状态码
     * @param params 消息提示的占位符对应的参数
     * @return 异常
     */
    @JvmStatic
    fun exception(code: HttpStatus, vararg params: Any?): UniAbstractException {
        return exception(code, messages[code.value()], *params)
    }

    /**
     * 创建异常
     */
    @JvmStatic
    fun exception(code: HttpStatus, messagePattern: String?, vararg params: Any?): UniAbstractException {
        val message = doFormat(code, messagePattern ?: code.reasonPhrase, *params)
        return UniBusinessException(code, message)
    }

    // ========== 格式化方法 ==========

    /**
     * 将错误编号对应的消息使用 params 进行格式化。
     *
     * @param code           错误编号
     * @param messagePattern 消息模版
     * @param params         参数
     * @return 格式化后的提示
     */
    @JvmStatic
    fun doFormat(code: HttpStatus, messagePattern: String, vararg params: Any?): String {
        if (params.isEmpty()) {
            return messagePattern
        }

        val result = StringBuilder(messagePattern.length + 50)
        var templateIndex = 0

        for ((paramIndex, param) in params.withIndex()) {
            val placeholderIndex = messagePattern.indexOf("{}", templateIndex)

            if (placeholderIndex == -1) {
                logger.error("[doFormat][参数过多：错误码($code)|错误内容($messagePattern)|参数(${params.contentToString()})]")
                if (templateIndex == 0) {
                    return messagePattern
                } else {
                    result.append(messagePattern.substring(templateIndex))
                    return result.toString()
                }
            }

            result.append(messagePattern.substring(templateIndex, placeholderIndex))
            result.append(param?.toString() ?: "null")
            templateIndex = placeholderIndex + 2
        }

        if (messagePattern.indexOf("{}", templateIndex) != -1) {
            logger.error("[doFormat][参数过少：错误码($code)|错误内容($messagePattern)|参数(${params.contentToString()})]")
        }

        result.append(messagePattern.substring(templateIndex))
        return result.toString()
    }
}

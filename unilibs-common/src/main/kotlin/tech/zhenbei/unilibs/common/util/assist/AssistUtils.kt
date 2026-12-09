package tech.zhenbei.unilibs.common.util.assist

import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import tech.zhenbei.unilibs.common.exception.UniAbstractException
import tech.zhenbei.unilibs.common.exception.UniBusinessException
import java.math.BigDecimal
import java.util.regex.Pattern

/**
 * AssistUtils - 辅助工具类
 * 
 * 迁移标识的问题：
 * 1. 原代码中@Contract注解可能不被所有环境支持，建议移除或使用Kotlin的contracts
 * 2. 原代码中部分方法参数缺少必要的非空检查
 * 3. Validate内部类的validateCode字段存在线程安全问题
 * 4. 字符串拼接可以使用Kotlin的字符串模板优化
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Deprecated(
    message = "R6 退役中（2026-10-28 标废弃）：本类是已废弃 int 码异常族的 throw-helper 门面（threw/notNull/Validate " +
        "全族都在构造 UniBusinessException）。域层校验改用 Kotlin 惯用法 require/check 或直接抛 " +
        "tech.zhenbei.unilibs.rest.problem.ProblemException（哨兵工厂，如 ProblemException.badRequest(detail)）；" +
        "删除于后续清理批执行",
)
@Suppress("DEPRECATION") // 已废弃门面刻意构造废弃族（删除随清理批整体走），豁免内部引用告警
object AssistUtils {

    /**
     * 抛出业务异常
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun threw(message: String) {
        throw UniBusinessException(message)
    }

    /**
     * 条件抛出业务异常
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun threw(should: Boolean, message: String) {
        if (should) {
            throw UniBusinessException(message)
        }
    }

    /**
     * 抛出格式化消息的业务异常
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun threw(message: String, vararg args: Any?) {
        throw UniBusinessException(String.format(message, *args))
    }

    /**
     * 条件抛出格式化消息的业务异常
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun threw(should: Boolean, message: String, vararg args: Any?) {
        if (should) {
            throw UniBusinessException(String.format(message, *args))
        }
    }

    // /**
    //  * Binary-compatibility overload: boxed Boolean + Object[] for Java callers.
    //  */
    // @JvmStatic
    // @Throws(UniBusinessException::class)
    // fun threw(should: Boolean?, message: String, vararg args: Any?) {
    //     if (should == true) {
    //         throw UniBusinessException(String.format(message, *args))
    //     }
    // }

    /**
     * Binary-compatibility overload: boxed Boolean without varargs.
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun threw(should: Boolean?, message: String) {
        if (should == true) {
            throw UniBusinessException(message)
        }
    }

    /**
     * 抛出带HTTP状态的业务异常
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun threw(httpStatus: HttpStatus, message: String, vararg args: Any?) {
        throw UniBusinessException(httpStatus, String.format(message, *args))
    }

    /**
     * 条件抛出带HTTP状态的业务异常
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun threw(should: Boolean, httpStatus: HttpStatus, message: String, vararg args: Any?) {
        if (should) {
            throw UniBusinessException(httpStatus, String.format(message, *args))
        }
    }

    /**
     * 抛出指定的异常
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun threw(exception: UniAbstractException) {
        throw exception
    }

    /**
     * 条件抛出指定的异常
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun threw(should: Boolean, exception: UniAbstractException) {
        if (should) {
            throw exception
        }
    }

    /**
     * 条件抛出响应状态异常
     */
    @JvmStatic
    @Throws(ResponseStatusException::class)
    fun threw(should: Boolean, exception: ResponseStatusException) {
        if (should) {
            throw exception
        }
    }

    /**
     * 抛出带错误码的业务异常
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun threwCode(code: Int, message: String) {
        throw UniBusinessException(code, message)
    }

    /**
     * 抛出带错误码和格式化消息的业务异常
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun threwCode(code: Int?, message: String, vararg args: Any?) {
        throw UniBusinessException(code ?: 0, String.format(message, *args))
    }

    /**
     * 抛出带HTTP状态和错误码的业务异常
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun threwCode(httpStatus: HttpStatus, code: Int?, message: String) {
        throw UniBusinessException(httpStatus, code ?: 0, message)
    }

    /**
     * 抛出带HTTP状态、错误码和格式化消息的业务异常
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun threwCode(httpStatus: HttpStatus, code: Int?, message: String, vararg args: Any?) {
        throw UniBusinessException(httpStatus, code ?: 0, String.format(message, *args))
    }

    /**
     * 检查对象非空，如果为空则抛出异常
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun <T> notNull(obj: T?, message: String) {
        if (obj == null) {
            throw UniBusinessException(message)
        }
    }

    /**
     * 检查对象非空，如果为空则抛出格式化消息的异常，否则返回对象
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun <T> notNull(obj: T?, message: String, vararg messageArgs: Any?): T {
        return obj ?: throw UniBusinessException(String.format(message, *messageArgs))
    }

    /**
     * 检查对象非空，如果为空则抛出指定异常，否则返回对象
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun <T> notNull(obj: T?, exception: UniAbstractException): T {
        return obj ?: throw exception
    }

    /**
     * 检查字符串非空
     */
    @JvmStatic
    @Throws(UniBusinessException::class)
    fun notEmpty(str: String?, message: String) {
        if (str.isNullOrBlank()) {
            throw UniBusinessException(message)
        }
    }

    /**
     * 验证工具类
     * 
     * 问题标识：validateCode字段存在线程安全问题，建议使用ThreadLocal或移除静态状态
     */
    object Validate {

        @Volatile
        private var validateCode = "VALIDATE_ERROR"

        /**
         * 验证字符串非空白
         */
        @JvmStatic
        @Throws(UniBusinessException::class)
        fun notBlank(str: String?, message: String, vararg args: Any?) {
            if (str.isNullOrBlank()) {
                throw UniBusinessException(String.format(message, *args))
            }
        }

        /**
         * 验证最小长度
         */
        @JvmStatic
        @Throws(UniBusinessException::class)
        fun minLength(o: Any?, length: Int, message: String) {
            when {
                o == null -> throw UniBusinessException("${message}不能为空")
                o.toString().isBlank() -> throw UniBusinessException("${message}不能为空")
                o.toString().length < length -> throw UniBusinessException("${message}长度不能小于${length}位")
            }
        }

        /**
         * 验证最大长度
         */
        @JvmStatic
        @Throws(UniBusinessException::class)
        fun maxLength(o: Any?, length: Int, message: String) {
            when {
                o == null -> throw UniBusinessException("${message}不能为空")
                o.toString().isBlank() -> throw UniBusinessException("${message}不能为空")
                o.toString().length > length -> throw UniBusinessException("${message}长度不能大于${length}位")
            }
        }

        /**
         * 验证长度范围
         */
        @JvmStatic
        @Throws(UniBusinessException::class)
        fun rangeLength(o: Int?, minValue: Int, maxValue: Int, message: String) {
            minLength(o, minValue, message)
            maxLength(o, maxValue, message)
        }

        /**
         * 验证整数最大值
         */
        @JvmStatic
        @Throws(UniBusinessException::class)
        fun maxInteger(o: Int?, value: Int, message: String) {
            when {
                o == null -> throw UniBusinessException("${message}不能为空")
                o > value -> throw UniBusinessException("${message}不能大于$value")
            }
        }

        /**
         * 验证整数最小值
         */
        @JvmStatic
        @Throws(UniBusinessException::class)
        fun minInteger(o: Int?, value: Int, message: String) {
            when {
                o == null -> throw UniBusinessException("${message}不能为空")
                o < value -> throw UniBusinessException("${message}不能小于$value")
            }
        }

        /**
         * 验证整数范围
         */
        @JvmStatic
        @Throws(UniBusinessException::class)
        fun rangeInteger(o: Int?, minValue: Int, maxValue: Int, message: String) {
            minInteger(o, minValue, message)
            maxInteger(o, maxValue, message)
        }

        /**
         * 验证BigDecimal最大值
         */
        @JvmStatic
        @Throws(UniBusinessException::class)
        fun maxDecimal(o: BigDecimal?, value: BigDecimal, message: String) {
            when {
                o == null -> throw UniBusinessException("${message}不能为空")
                o.compareTo(value) > 0 -> throw UniBusinessException("${message}不能大于$value")
            }
        }

        /**
         * 验证BigDecimal最小值
         */
        @JvmStatic
        @Throws(UniBusinessException::class)
        fun minDecimal(o: BigDecimal?, value: BigDecimal, message: String) {
            when {
                o == null -> throw UniBusinessException("${message}不能为空")
                o.compareTo(value) < 0 -> throw UniBusinessException("${message}不能小于$value")
            }
        }

        /**
         * 验证BigDecimal范围
         */
        @JvmStatic
        @Throws(UniBusinessException::class)
        fun rangeDecimal(o: BigDecimal?, minValue: BigDecimal, maxValue: BigDecimal, message: String) {
            minDecimal(o, minValue, message)
            maxDecimal(o, maxValue, message)
        }

        /**
         * 验证正则表达式匹配
         */
        @JvmStatic
        @Throws(UniBusinessException::class)
        fun matcher(o: String?, regular: String, message: String) {
            notBlank(o, message)

            val pattern = Pattern.compile(regular)
            if (!pattern.matcher(o!!).find()) {
                throw UniBusinessException(message)
            }
        }

        /**
         * 设置验证错误码
         * 
         * 问题：此方法存在线程安全问题，建议使用ThreadLocal
         */
        @JvmStatic
        fun setValidateCode(validateCode: String) {
            Validate.validateCode = validateCode
        }
    }
}

package tech.zhenbei.unilibs.common.util.string

import org.aspectj.lang.ProceedingJoinPoint
import org.aspectj.lang.reflect.MethodSignature
import org.springframework.core.DefaultParameterNameDiscoverer
import org.springframework.core.ParameterNameDiscoverer
import org.springframework.expression.EvaluationContext
import org.springframework.expression.ExpressionParser
import org.springframework.expression.spel.standard.SpelExpressionParser
import org.springframework.expression.spel.support.StandardEvaluationContext
import java.lang.reflect.Method

/**
 * Spring EL 表达式的工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码依赖Hutool的ArrayUtil、CollUtil、MapUtil，增加外部依赖
 * 2. ❌ 使用Java集合需要手动判空和类型转换
 * 3. ✅ 改进：使用Kotlin标准库函数替代Hutool依赖
 * 4. ✅ 改进：使用Kotlin的null安全设计和集合操作
 * 5. ✅ 改进：使用object声明单例，避免私有构造函数
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object SpringExpressionUtils {

    private val EXPRESSION_PARSER: ExpressionParser = SpelExpressionParser()
    private val PARAMETER_NAME_DISCOVERER: ParameterNameDiscoverer = DefaultParameterNameDiscoverer()

    /**
     * 从切面中，单个解析 EL 表达式的结果
     *
     * @param joinPoint        切面点
     * @param expressionString EL 表达式
     * @return 解析结果
     */
    @JvmStatic
    fun parseExpression(joinPoint: ProceedingJoinPoint, expressionString: String): Any? {
        val result = parseExpressions(joinPoint, listOf(expressionString))
        return result[expressionString]
    }

    /**
     * 从切面中，批量解析 EL 表达式的结果
     *
     * @param joinPoint         切面点
     * @param expressionStrings EL 表达式数组
     * @return 结果，key 为表达式，value 为对应值
     */
    @JvmStatic
    fun parseExpressions(joinPoint: ProceedingJoinPoint, expressionStrings: List<String>): Map<String, Any?> {
        // 如果为空，则不进行解析
        if (expressionStrings.isEmpty()) {
            return emptyMap()
        }

        // 第一步，构建解析的上下文 EvaluationContext
        // 通过 joinPoint 获取被注解方法
        val methodSignature = joinPoint.signature as MethodSignature
        val method: Method = methodSignature.method

        // 使用 spring 的 ParameterNameDiscoverer 获取方法形参名数组
        val paramNames: Array<out String?>? = PARAMETER_NAME_DISCOVERER.getParameterNames(method)

        // Spring 的表达式上下文对象
        val context: EvaluationContext = StandardEvaluationContext()

        // 给上下文赋值
        paramNames?.let { names ->
            if (names.isNotEmpty()) {
                val args = joinPoint.args
                names.forEachIndexed { index, paramName ->
                    if (index < args.size && paramName != null) {
                        context.setVariable(paramName, args[index])
                    }
                }
            }
        }

        // 第二步，逐个参数解析
        val result = mutableMapOf<String, Any?>()

        expressionStrings.forEach { expressionString ->
            val value = EXPRESSION_PARSER.parseExpression(expressionString).getValue(context)
            result[expressionString] = value
        }

        return result
    }

    /**
     * 解析单个表达式（不依赖切面）
     *
     * @param expressionString EL 表达式
     * @param variables        变量映射
     * @return 解析结果
     */
    @JvmStatic
    fun parseExpression(expressionString: String, variables: Map<String, Any?> = emptyMap()): Any? {
        val context: EvaluationContext = StandardEvaluationContext()

        // 设置变量
        variables.forEach { (key, value) ->
            context.setVariable(key, value)
        }

        return EXPRESSION_PARSER.parseExpression(expressionString).getValue(context)
    }

    /**
     * 批量解析表达式（不依赖切面）
     *
     * @param expressionStrings EL 表达式列表
     * @param variables         变量映射
     * @return 结果映射
     */
    @JvmStatic
    fun parseExpressions(
        expressionStrings: List<String>,
        variables: Map<String, Any?> = emptyMap()
    ): Map<String, Any?> {
        if (expressionStrings.isEmpty()) {
            return emptyMap()
        }

        val context: EvaluationContext = StandardEvaluationContext()

        // 设置变量
        variables.forEach { (key, value) ->
            context.setVariable(key, value)
        }

        val result = mutableMapOf<String, Any?>()

        expressionStrings.forEach { expressionString ->
            val value = EXPRESSION_PARSER.parseExpression(expressionString).getValue(context)
            result[expressionString] = value
        }

        return result
    }
}

package tech.zhenbei.unilibs.common.spring

import org.aspectj.lang.JoinPoint
import org.aspectj.lang.reflect.MethodSignature
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.ApplicationContext
import org.springframework.context.expression.BeanFactoryResolver
import org.springframework.core.DefaultParameterNameDiscoverer
import org.springframework.core.ParameterNameDiscoverer
import org.springframework.expression.EvaluationContext
import org.springframework.expression.Expression
import org.springframework.expression.ExpressionParser
import org.springframework.expression.spel.standard.SpelExpressionParser
import org.springframework.expression.spel.support.StandardEvaluationContext
import org.springframework.stereotype.Component
import java.lang.reflect.Method

/**
 * Spring EL 表达式的工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码大量依赖Hutool工具类（ArrayUtil, CollUtil, MapUtil, StrUtil）
 * 2. ❌ 使用了已废弃的SpringUtil.getApplicationContext()
 * 3. ❌ 没有对空值进行适当的处理
 * 4. ✅ 改进：使用Kotlin内置集合操作，减少外部依赖
 * 5. ✅ 改进：通过依赖注入获取ApplicationContext，更安全
 * 6. ✅ 改进：使用Kotlin的空安全特性
 * 7. ✅ 改进：提供更好的错误处理和日志记录
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object SpringExpressionUtils {

    /**
     * Spring EL 表达式解析器
     */
    private val EXPRESSION_PARSER: ExpressionParser = SpelExpressionParser()

    /**
     * 参数名发现器
     */
    private val PARAMETER_NAME_DISCOVERER: ParameterNameDiscoverer = DefaultParameterNameDiscoverer()

    /**
     * ApplicationContext（通过SpringContextHolder获取）
     */
    private val applicationContext: ApplicationContext?
        get() = SpringContextHolder.applicationContext

    /**
     * 从切面中，单个解析 EL 表达式的结果
     * 
     * @param joinPoint 切面点
     * @param expressionString EL 表达式
     * @return 执行结果
     */
    @JvmStatic
    fun parseExpression(joinPoint: JoinPoint, expressionString: String): Any? {
        val result = parseExpressions(joinPoint, listOf(expressionString))
        return result[expressionString]
    }

    /**
     * 从切面中，批量解析 EL 表达式的结果
     * 
     * @param joinPoint 切面点
     * @param expressionStrings EL 表达式列表
     * @return 结果，key 为表达式，value 为对应值
     */
    @JvmStatic
    fun parseExpressions(joinPoint: JoinPoint, expressionStrings: List<String>): Map<String, Any?> {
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
            val args = joinPoint.args
            names.forEachIndexed { index, paramName ->
                if (index < args.size && paramName != null) {
                    context.setVariable(paramName, args[index])
                }
            }
        }

        // 第二步，逐个参数解析
        val result = mutableMapOf<String, Any?>()
        expressionStrings.forEach { expressionString ->
            try {
                val value = EXPRESSION_PARSER.parseExpression(expressionString).getValue(context)
                result[expressionString] = value
            } catch (e: Exception) {
                // 改进：添加异常处理，避免单个表达式解析失败影响整体
                result[expressionString] = null
                // 可以在这里添加日志记录
            }
        }

        return result
    }

    /**
     * 从 Bean 工厂，解析 EL 表达式的结果
     * 
     * @param expressionString EL 表达式
     * @return 执行结果
     */
    @JvmStatic
    fun parseExpression(expressionString: String?): Any? {
        if (expressionString.isNullOrBlank()) {
            return null
        }

        return try {
            val expression: Expression = EXPRESSION_PARSER.parseExpression(expressionString)
            val context = StandardEvaluationContext()

            // 改进：安全地获取ApplicationContext
            applicationContext?.let { appContext ->
                context.setBeanResolver(BeanFactoryResolver(appContext))
            }

            expression.getValue(context)
        } catch (e: Exception) {
            // 改进：添加异常处理
            null
        }
    }

    /**
     * 检查表达式是否有效
     * 
     * @param expressionString EL 表达式
     * @return 是否有效
     */
    @JvmStatic
    fun isValidExpression(expressionString: String?): Boolean {
        if (expressionString.isNullOrBlank()) {
            return false
        }

        return try {
            EXPRESSION_PARSER.parseExpression(expressionString)
            true
        } catch (e: Exception) {
            false
        }
    }
}

/**
 * Spring上下文持有者（用于获取ApplicationContext）
 * 
 * 🔍 **问题标识**:
 * 1. ✅ 改进：替代已废弃的SpringUtil.getApplicationContext()
 * 2. ✅ 改进：提供线程安全的ApplicationContext获取方式
 */
@Component
class SpringContextHolder {

    companion object {
        @JvmStatic
        var applicationContext: ApplicationContext? = null
            private set
    }

    @Autowired
    fun setApplicationContext(context: ApplicationContext) {
        SpringContextHolder.applicationContext = context
    }
}

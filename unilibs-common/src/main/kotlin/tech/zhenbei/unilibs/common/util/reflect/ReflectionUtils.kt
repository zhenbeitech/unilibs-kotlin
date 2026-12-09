package tech.zhenbei.unilibs.common.util.reflect

import org.slf4j.LoggerFactory
import org.springframework.util.Assert
import org.springframework.util.ReflectionUtils
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.text.MessageFormat

/**
 * ReflectionUtils - 反射工具类扩展
 *
 * 组合 [org.springframework.util.ReflectionUtils] 提供更多反射操作功能。
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object ReflectionUtils {

    private val log = LoggerFactory.getLogger(ReflectionUtils::class.java)

    private const val FIELD_NOT_FOUND = "对象中[{0}]不存在属性[{1}]"

    /**
     * 获取对象中的指定属性值
     *
     * @param obj       目标对象
     * @param fieldName 字段名称
     * @return 字段值
     */
    @JvmStatic
    fun getFieldValue(obj: Any, fieldName: String): Any? {
        Assert.notNull(obj, "获取属性时对象不能为空")

        val field = ReflectionUtils.findField(obj.javaClass, fieldName)
        Assert.notNull(field, MessageFormat.format(FIELD_NOT_FOUND, obj.javaClass.toString(), fieldName))

        field!!.isAccessible = true // 设置为可访问
        return ReflectionUtils.getField(field, obj)
    }

    /**
     * 设置对象中的指定属性值
     *
     * @param obj       目标对象
     * @param fieldName 字段名称
     * @param value     要设置的值
     */
    @JvmStatic
    fun setFieldValue(obj: Any, fieldName: String, value: Any?) {
        Assert.notNull(obj, "设置属性时对象不能为空")

        val field = ReflectionUtils.findField(obj.javaClass, fieldName)
        Assert.notNull(field, MessageFormat.format(FIELD_NOT_FOUND, obj.javaClass.toString(), fieldName))

        field!!.isAccessible = true

        try {
            field.set(obj, value)
        } catch (e: IllegalAccessException) {
            log.warn("属性访问异常: {}", e.message)
            ReflectionUtils.handleReflectionException(e)
        }
    }

    /**
     * 调用方法，支持智能参数匹配
     */
    @JvmStatic
    fun invokeMethod(method: Method, target: Any?, vararg args: Any?): Any? {
        return if (args.isNotEmpty()) {
            val parameterTypes = method.parameterTypes

            if (parameterTypes.isEmpty()) {
                ReflectionUtils.invokeMethod(method, target, *args)
            } else {
                val execArgs = matchParameters(parameterTypes, args)
                ReflectionUtils.invokeMethod(method, target, *execArgs)
            }
        } else {
            ReflectionUtils.invokeMethod(method, target, *args)
        }
    }

    /**
     * 参数匹配逻辑（简化版）
     */
    private fun matchParameters(parameterTypes: Array<Class<*>>, args: Array<out Any?>): Array<Any?> {
        try {
            // 构建参数类型到值的映射
            val argsMap = mutableMapOf<String, MutableList<Any?>>()

            for (arg in args) {
                if (arg != null) {
                    val className = arg.javaClass.name
                    argsMap.getOrPut(className) { mutableListOf() }.add(arg)
                }
            }

            val execArgs = arrayOfNulls<Any>(parameterTypes.size)

            for (i in parameterTypes.indices) {
                val paramType = parameterTypes[i]
                val wrappedType = basicTypeWrapper(paramType)

                when {
                    argsMap.containsKey(paramType.name) -> {
                        val objectList = argsMap[paramType.name]
                        if (!objectList.isNullOrEmpty()) {
                            execArgs[i] = objectList.removeFirst()
                        }
                    }

                    argsMap.containsKey(wrappedType.name) -> {
                        val objectList = argsMap[wrappedType.name]
                        if (!objectList.isNullOrEmpty()) {
                            execArgs[i] = objectList.removeFirst()
                        }
                    }

                    paramType.isPrimitive -> {
                        execArgs[i] = primitiveDefaultValue(paramType)
                    }
                }
            }

            return execArgs
        } catch (e: Exception) {
            // 如果匹配失败，直接使用原参数
            log.warn("参数匹配失败，使用原参数: {}", e.message)
            return args.toList().toTypedArray()
        }
    }

    /**
     * 基本类型包装器转换（改进版）
     */
    @JvmStatic
    fun basicTypeWrapper(clazz: Class<*>): Class<*> {
        return if (clazz.isPrimitive) {
            when (clazz) {
                java.lang.Long.TYPE -> Long::class.java
                java.lang.Integer.TYPE -> Int::class.java
                java.lang.Short.TYPE -> Short::class.java
                java.lang.Character.TYPE -> Char::class.java
                java.lang.Byte.TYPE -> Byte::class.java
                java.lang.Double.TYPE -> Double::class.java
                java.lang.Float.TYPE -> Float::class.java
                java.lang.Boolean.TYPE -> Boolean::class.java
                else -> clazz
            }
        } else {
            clazz
        }
    }

    /**
     * 基本类型的默认值（用于参数匹配时填充缺失的 primitive 形参，避免拆箱 NPE）。
     *
     * 仅对 [Class.isPrimitive] 为 true 的类型有效，非基本类型返回 null。
     */
    private fun primitiveDefaultValue(clazz: Class<*>): Any? = when (clazz) {
        java.lang.Long.TYPE -> 0L
        java.lang.Integer.TYPE -> 0
        java.lang.Short.TYPE -> 0.toShort()
        java.lang.Character.TYPE -> '\u0000'
        java.lang.Byte.TYPE -> 0.toByte()
        java.lang.Double.TYPE -> 0.0
        java.lang.Float.TYPE -> 0.0f
        java.lang.Boolean.TYPE -> false
        else -> null
    }

    /**
     * 根据类型名称获取包装类型（改进版）
     */
    @JvmStatic
    fun basicTypeWrapper(name: String?): Class<*>? {
        if (name.isNullOrBlank()) {
            return null
        }

        return when (name) {
            "long" -> Long::class.java
            "int" -> Int::class.java
            "short" -> Short::class.java
            "char" -> Char::class.java
            "byte" -> Byte::class.java
            "double" -> Double::class.java
            "float" -> Float::class.java
            "boolean" -> Boolean::class.java
            else -> null
        }
    }

    // 委托给 Spring ReflectionUtils 的常用方法

    /**
     * 查找字段
     */
    @JvmStatic
    fun findField(clazz: Class<*>, name: String): Field? {
        return ReflectionUtils.findField(clazz, name)
    }

    /**
     * 查找字段（指定类型）
     */
    @JvmStatic
    fun findField(clazz: Class<*>, name: String, type: Class<*>): Field? {
        return ReflectionUtils.findField(clazz, name, type)
    }

    /**
     * 查找方法
     */
    @JvmStatic
    fun findMethod(clazz: Class<*>, name: String): Method? {
        return ReflectionUtils.findMethod(clazz, name)
    }

    /**
     * 查找方法（指定参数类型）
     */
    @JvmStatic
    fun findMethod(clazz: Class<*>, name: String, vararg paramTypes: Class<*>): Method? {
        return ReflectionUtils.findMethod(clazz, name, *paramTypes)
    }

    /**
     * 使字段可访问
     */
    @JvmStatic
    fun makeAccessible(field: Field) {
        ReflectionUtils.makeAccessible(field)
    }

    /**
     * 使方法可访问
     */
    @JvmStatic
    fun makeAccessible(method: Method) {
        ReflectionUtils.makeAccessible(method)
    }

    /**
     * 获取所有字段
     */
    @JvmStatic
    fun getAllDeclaredMethods(leafClass: Class<*>): Array<Method> {
        return ReflectionUtils.getAllDeclaredMethods(leafClass)
    }

    /**
     * 对所有字段执行回调
     */
    @JvmStatic
    fun doWithFields(clazz: Class<*>, fc: ReflectionUtils.FieldCallback) {
        ReflectionUtils.doWithFields(clazz, fc)
    }

    /**
     * 对所有方法执行回调
     */
    @JvmStatic
    fun doWithMethods(clazz: Class<*>, mc: ReflectionUtils.MethodCallback) {
        ReflectionUtils.doWithMethods(clazz, mc)
    }

    /**
     * 处理反射异常
     */
    @JvmStatic
    fun handleReflectionException(ex: Exception) {
        ReflectionUtils.handleReflectionException(ex)
    }

    /**
     * 检查两个类是否相等
     */
    @JvmStatic
    fun declaresException(method: Method, exceptionType: Class<*>): Boolean {
        return ReflectionUtils.declaresException(method, exceptionType)
    }
}

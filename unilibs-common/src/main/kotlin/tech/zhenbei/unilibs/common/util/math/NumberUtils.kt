package tech.zhenbei.unilibs.common.util.math

/**
 * 数字常量和工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码定义了很多包装类型常量，可能导致装箱拆箱
 * 2. ❌ 依赖Apache Commons Lang的NumberUtils，增加外部依赖
 * 3. ✅ 改进：使用Kotlin基本类型，避免装箱拆箱
 * 4. ✅ 改进：提供更多数字操作的实用方法
 * 5. ✅ 改进：使用Kotlin内置的数字验证功能
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object NumberUtils {

    // Long 类型常量
    const val LONG_ZERO = 0L
    const val LONG_ONE = 1L
    const val LONG_MINUS_ONE = -1L

    // Int 类型常量（Kotlin推荐使用Int而不是Integer）
    const val INT_ZERO = 0
    const val INT_ONE = 1
    const val INT_TWO = 2
    const val INT_MINUS_ONE = -1

    // Short 类型常量
    const val SHORT_ZERO: Short = 0
    const val SHORT_ONE: Short = 1
    const val SHORT_MINUS_ONE: Short = -1

    // Byte 类型常量
    const val BYTE_ZERO: Byte = 0
    const val BYTE_ONE: Byte = 1
    const val BYTE_MINUS_ONE: Byte = -1

    // Double 类型常量
    const val DOUBLE_ZERO = 0.0
    const val DOUBLE_ONE = 1.0
    const val DOUBLE_MINUS_ONE = -1.0

    // Float 类型常量
    const val FLOAT_ZERO = 0.0f
    const val FLOAT_ONE = 1.0f
    const val FLOAT_MINUS_ONE = -1.0f

    // Int 范围的 Long 常量
    const val LONG_INT_MAX_VALUE = Int.MAX_VALUE.toLong()
    const val LONG_INT_MIN_VALUE = Int.MIN_VALUE.toLong()

    /**
     * 判断字符串是否为数字
     * 
     * @param str 待判断的字符串
     * @return 是否为数字
     */
    @JvmStatic
    fun isNumber(str: String?): Boolean {
        if (str.isNullOrBlank()) {
            return false
        }

        return try {
            str.toDouble()
            true
        } catch (e: NumberFormatException) {
            false
        }
    }

    /**
     * 判断字符串是否为整数
     * 
     * @param str 待判断的字符串
     * @return 是否为整数
     */
    @JvmStatic
    fun isInteger(str: String?): Boolean {
        if (str.isNullOrBlank()) {
            return false
        }

        return try {
            str.toInt()
            true
        } catch (e: NumberFormatException) {
            false
        }
    }

    /**
     * 判断字符串是否为长整数
     * 
     * @param str 待判断的字符串
     * @return 是否为长整数
     */
    @JvmStatic
    fun isLong(str: String?): Boolean {
        if (str.isNullOrBlank()) {
            return false
        }

        return try {
            str.toLong()
            true
        } catch (e: NumberFormatException) {
            false
        }
    }

    /**
     * 安全转换为Int，失败时返回默认值
     * 
     * @param str 待转换的字符串
     * @param defaultValue 默认值
     * @return 转换后的整数或默认值
     */
    @JvmStatic
    fun toInt(str: String?, defaultValue: Int = 0): Int {
        return str?.toIntOrNull() ?: defaultValue
    }

    /**
     * 安全转换为Long，失败时返回默认值
     * 
     * @param str 待转换的字符串
     * @param defaultValue 默认值
     * @return 转换后的长整数或默认值
     */
    @JvmStatic
    fun toLong(str: String?, defaultValue: Long = 0L): Long {
        return str?.toLongOrNull() ?: defaultValue
    }

    /**
     * 安全转换为Double，失败时返回默认值
     * 
     * @param str 待转换的字符串
     * @param defaultValue 默认值
     * @return 转换后的双精度浮点数或默认值
     */
    @JvmStatic
    fun toDouble(str: String?, defaultValue: Double = 0.0): Double {
        return str?.toDoubleOrNull() ?: defaultValue
    }

    /**
     * 安全转换为Float，失败时返回默认值
     * 
     * @param str 待转换的字符串
     * @param defaultValue 默认值
     * @return 转换后的单精度浮点数或默认值
     */
    @JvmStatic
    fun toFloat(str: String?, defaultValue: Float = 0.0f): Float {
        return str?.toFloatOrNull() ?: defaultValue
    }

    /**
     * 比较两个数字是否相等（处理精度问题）
     * 
     * @param a 数字a
     * @param b 数字b
     * @param epsilon 精度阈值
     * @return 是否相等
     */
    @JvmStatic
    fun equals(a: Double, b: Double, epsilon: Double = 1e-9): Boolean {
        return kotlin.math.abs(a - b) < epsilon
    }

    /**
     * 检查数字是否在指定范围内
     * 
     * @param value 待检查的值
     * @param min 最小值（包含）
     * @param max 最大值（包含）
     * @return 是否在范围内
     */
    @JvmStatic
    fun inRange(value: Int, min: Int, max: Int): Boolean {
        return value in min..max
    }

    /**
     * 检查数字是否在指定范围内
     * 
     * @param value 待检查的值
     * @param min 最小值（包含）
     * @param max 最大值（包含）
     * @return 是否在范围内
     */
    @JvmStatic
    fun inRange(value: Long, min: Long, max: Long): Boolean {
        return value in min..max
    }

    /**
     * 检查数字是否在指定范围内
     * 
     * @param value 待检查的值
     * @param min 最小值（包含）
     * @param max 最大值（包含）
     * @return 是否在范围内
     */
    @JvmStatic
    fun inRange(value: Double, min: Double, max: Double): Boolean {
        return value in min..max
    }
}

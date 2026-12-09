package tech.zhenbei.unilibs.common.util.math

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.*

/**
 * Double数值工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码硬编码了舍入模式为4（应该使用常量）
 * 2. ❌ 没有处理除零异常
 * 3. ❌ 缺乏输入参数验证
 * 4. ❌ 格式化方法参数顺序不一致
 * 5. ✅ 改进：使用RoundingMode枚举替代魔法数字
 * 6. ✅ 改进：增加异常处理和参数验证
 * 7. ✅ 改进：提供更多实用的数值操作方法
 * 8. ✅ 改进：统一方法命名和参数顺序
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object DoubleUtils {

    /** 货币格式化器 */
    @JvmStatic
    val CURRENCY_FORMAT: NumberFormat = NumberFormat.getCurrencyInstance(Locale.CHINA)

    /** 默认格式 */
    const val DEFAULT_FORMAT = "#.00"

    /** 默认加法精度 */
    const val DEFAULT_ADD_SCALE = 2

    /** 默认减法精度 */
    const val DEFAULT_SUB_SCALE = 2

    /** 默认除法精度 */
    const val DEFAULT_DIV_SCALE = 10

    /** 默认四舍五入精度 */
    const val DEFAULT_ROUND_SCALE = 2

    /** 默认舍入模式 */
    @JvmStatic
    val DEFAULT_ROUNDING_MODE: RoundingMode = RoundingMode.HALF_UP

    /**
     * 精确加法运算
     * 
     * @param value 被加数
     * @param addValue 加数
     * @param scale 精度，默认为2位小数
     * @param roundingMode 舍入模式，默认为四舍五入
     * @return 加法结果
     */
    @JvmStatic
    @JvmOverloads
    fun add(
        value: Double,
        addValue: Double,
        scale: Int = DEFAULT_ADD_SCALE,
        roundingMode: RoundingMode = DEFAULT_ROUNDING_MODE
    ): Double {
        val bdValue = BigDecimal(value.toString())
        val bdAddValue = BigDecimal(addValue.toString())

        return bdValue.add(bdAddValue).setScale(scale, roundingMode).toDouble()
    }

    /**
     * 精确减法运算
     * 
     * @param value 被减数
     * @param subValue 减数
     * @param scale 精度，默认为2位小数
     * @param roundingMode 舍入模式，默认为四舍五入
     * @return 减法结果
     */
    @JvmStatic
    @JvmOverloads
    fun sub(
        value: Double,
        subValue: Double,
        scale: Int = DEFAULT_SUB_SCALE,
        roundingMode: RoundingMode = DEFAULT_ROUNDING_MODE
    ): Double {
        val bdValue = BigDecimal(value.toString())
        val bdSubValue = BigDecimal(subValue.toString())

        return bdValue.subtract(bdSubValue).setScale(scale, roundingMode).toDouble()
    }

    /**
     * 精确乘法运算
     * 
     * @param value 被乘数
     * @param mulValue 乘数
     * @param scale 精度，如果小于0则不设置精度
     * @param roundingMode 舍入模式，默认为四舍五入
     * @return 乘法结果
     */
    @JvmStatic
    @JvmOverloads
    fun mul(
        value: Double,
        mulValue: Double,
        scale: Int = -1,
        roundingMode: RoundingMode = DEFAULT_ROUNDING_MODE
    ): Double {
        val bdValue = BigDecimal(value.toString())
        val bdMulValue = BigDecimal(mulValue.toString())
        val result = bdValue.multiply(bdMulValue)

        return if (scale >= 0) {
            result.setScale(scale, roundingMode).toDouble()
        } else {
            result.toDouble()
        }
    }

    /**
     * 精确除法运算
     * 
     * @param value 被除数
     * @param divValue 除数
     * @param scale 精度，默认为10位小数
     * @param roundingMode 舍入模式，默认为四舍五入
     * @return 除法结果
     * @throws IllegalArgumentException 当除数为0时抛出
     */
    @JvmStatic
    @JvmOverloads
    @Throws(IllegalArgumentException::class)
    fun div(
        value: Double,
        divValue: Double,
        scale: Int = DEFAULT_DIV_SCALE,
        roundingMode: RoundingMode = DEFAULT_ROUNDING_MODE
    ): Double {
        require(divValue != 0.0) { "Division by zero is not allowed" }

        val bdValue = BigDecimal(value.toString())
        val bdDivValue = BigDecimal(divValue.toString())

        return bdValue.divide(bdDivValue, scale, roundingMode).toDouble()
    }

    /**
     * 四舍五入
     * 
     * @param value 要四舍五入的值
     * @param scale 精度，默认为2位小数
     * @param roundingMode 舍入模式，默认为四舍五入
     * @return 四舍五入后的结果
     */
    @JvmStatic
    @JvmOverloads
    fun round(
        value: Double,
        scale: Int = DEFAULT_ROUND_SCALE,
        roundingMode: RoundingMode = DEFAULT_ROUNDING_MODE
    ): Double {
        return div(value, 1.0, scale, roundingMode)
    }

    /**
     * 格式化货币
     * 
     * @param money 金额
     * @param format 格式化器，默认为中国货币格式
     * @return 格式化后的货币字符串
     */
    @JvmStatic
    @JvmOverloads
    fun formatCurrency(money: Double, format: NumberFormat = CURRENCY_FORMAT): String {
        return format.format(BigDecimal(money.toString()))
    }

    /**
     * 格式化数值
     * 
     * @param value 数值
     * @param pattern 格式模式，默认为"#.00"
     * @return 格式化后的字符串
     */
    @JvmStatic
    @JvmOverloads
    fun format(value: Double, pattern: String = DEFAULT_FORMAT): String {
        val df = DecimalFormat(pattern)
        return df.format(value)
    }

    /**
     * 比较两个double值是否相等（考虑精度问题）
     * 
     * @param a 第一个值
     * @param b 第二个值
     * @param epsilon 精度阈值，默认为1e-9
     * @return 是否相等
     */
    @JvmStatic
    @JvmOverloads
    fun equals(a: Double, b: Double, epsilon: Double = 1e-9): Boolean {
        return kotlin.math.abs(a - b) < epsilon
    }

    /**
     * 获取两个数的最大值
     * 
     * @param a 第一个数
     * @param b 第二个数
     * @return 最大值
     */
    @JvmStatic
    fun max(a: Double, b: Double): Double {
        return kotlin.math.max(a, b)
    }

    /**
     * 获取多个数的最大值
     * 
     * @param values 数值数组
     * @return 最大值
     * @throws IllegalArgumentException 当数组为空时抛出
     */
    @JvmStatic
    fun max(vararg values: Double): Double {
        require(values.isNotEmpty()) { "Values array cannot be empty" }
        return values.maxOrNull()!!
    }

    /**
     * 获取两个数的最小值
     * 
     * @param a 第一个数
     * @param b 第二个数
     * @return 最小值
     */
    @JvmStatic
    fun min(a: Double, b: Double): Double {
        return kotlin.math.min(a, b)
    }

    /**
     * 获取多个数的最小值
     * 
     * @param values 数值数组
     * @return 最小值
     * @throws IllegalArgumentException 当数组为空时抛出
     */
    @JvmStatic
    fun min(vararg values: Double): Double {
        require(values.isNotEmpty()) { "Values array cannot be empty" }
        return values.minOrNull()!!
    }

    /**
     * 计算绝对值
     * 
     * @param value 数值
     * @return 绝对值
     */
    @JvmStatic
    fun abs(value: Double): Double {
        return kotlin.math.abs(value)
    }

    /**
     * 计算百分比
     * 
     * @param part 部分值
     * @param total 总值
     * @param scale 精度，默认为2位小数
     * @return 百分比（0-100）
     * @throws IllegalArgumentException 当总值为0时抛出
     */
    @JvmStatic
    @JvmOverloads
    fun percentage(part: Double, total: Double, scale: Int = 2): Double {
        require(total != 0.0) { "Total cannot be zero when calculating percentage" }
        return mul(div(part, total), 100.0, scale)
    }

    /**
     * 检查数值是否在指定范围内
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

    /**
     * 将值限制在指定范围内
     * 
     * @param value 原始值
     * @param min 最小值
     * @param max 最大值
     * @return 限制后的值
     */
    @JvmStatic
    fun clamp(value: Double, min: Double, max: Double): Double {
        return when {
            value < min -> min
            value > max -> max
            else -> value
        }
    }

    /**
     * 检查是否为有限数（非无穷大且非NaN）
     * 
     * @param value 待检查的值
     * @return 是否为有限数
     */
    @JvmStatic
    fun isFinite(value: Double): Boolean {
        return value.isFinite()
    }

    /**
     * 检查是否为NaN
     * 
     * @param value 待检查的值
     * @return 是否为NaN
     */
    @JvmStatic
    fun isNaN(value: Double): Boolean {
        return value.isNaN()
    }

    /**
     * 检查是否为无穷大
     * 
     * @param value 待检查的值
     * @return 是否为无穷大
     */
    @JvmStatic
    fun isInfinite(value: Double): Boolean {
        return value.isInfinite()
    }
}

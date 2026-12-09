package tech.zhenbei.unilibs.common.util.validate

import java.util.regex.Pattern

/**
 * 格式校验工具类
 *
 * 纯正则/格式校验，不依赖 Spring 或 Jakarta Validation。
 * Jakarta Bean Validation 相关方法见 [ValidatorUtils]。
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object ValidateUtils {

    // 正则表达式模式
    private val PATTERN_DIGITS = Pattern.compile("^\\d+$")
    private val PATTERN_DECIMAL = Pattern.compile("^-?\\d+$")
    private val PATTERN_FLOAT = Pattern.compile("^-?\\d+(\\.\\d+)?$")
    private val PATTERN_ACCOUNT = Pattern.compile("^[^\\u4e00-\\u9fa5]{6,18}$")
    private val PATTERN_PASSWORD = Pattern.compile("^[^\\u4e00-\\u9fa5]{6,18}$")

    // 更严格的验证模式
    private val PATTERN_EMAIL = Pattern.compile("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")
    private val PATTERN_USERNAME = Pattern.compile("^[a-zA-Z0-9_]{3,20}$")
    private val PATTERN_IP_ADDRESS =
        Pattern.compile("^((25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(25[0-5]|2[0-4]\\d|[01]?\\d\\d?)$")

    /**
     * URL 校验：支持 http/https/ftp/file 协议。
     */
    private val PATTERN_URL = Pattern.compile(
        "^(https?|ftp|file)://[-a-zA-Z0-9+&@#/%?=~_|!:,.;]*[-a-zA-Z0-9+&@#/%=~_|]"
    )

    /**
     * XML NCName 校验：不以数字开头、不含冒号的 XML 名称。
     */
    private val PATTERN_XML_NCNAME = Pattern.compile("[a-zA-Z_][\\-_.0-9_a-zA-Z$]*")

    /**
     * 18 位中国大陆身份证校验（简单规则）。
     */
    private val PATTERN_ID_CARD = Pattern.compile(
        "^[1-9]\\d{5}(18|19|20)\\d{2}((0[1-9])|(1[0-2]))(([0-2][1-9])|10|20|30|31)\\d{3}[0-9Xx]$"
    )

    // ==================== 数字类校验 ====================

    /**
     * 验证是否为纯数字（仅 0-9，不含符号）
     *
     * @param value 待验证的字符串
     * @return 是否为纯数字
     */
    @JvmStatic
    fun isDigits(value: String?): Boolean {
        return !value.isNullOrBlank() && PATTERN_DIGITS.matcher(value).matches()
    }

    /**
     * 验证是否为整数（包括负数）
     *
     * @param value 待验证的字符串
     * @return 是否为整数
     */
    @JvmStatic
    fun isDecimal(value: String?): Boolean {
        return !value.isNullOrBlank() && PATTERN_DECIMAL.matcher(value).matches()
    }

    /**
     * 验证是否为浮点数
     *
     * @param value 待验证的字符串
     * @return 是否为浮点数
     */
    @JvmStatic
    fun isFloat(value: String?): Boolean {
        return !value.isNullOrBlank() && PATTERN_FLOAT.matcher(value).matches()
    }

    /**
     * 验证是否为正整数
     *
     * @param value 待验证的字符串
     * @return 是否为正整数
     */
    @JvmStatic
    fun isPositiveInteger(value: String?): Boolean {
        if (value.isNullOrBlank()) return false

        return try {
            value.toInt() > 0
        } catch (e: NumberFormatException) {
            false
        }
    }

    /**
     * 验证是否为非负整数
     *
     * @param value 待验证的字符串
     * @return 是否为非负整数
     */
    @JvmStatic
    fun isNonNegativeInteger(value: String?): Boolean {
        if (value.isNullOrBlank()) return false

        return try {
            value.toInt() >= 0
        } catch (e: NumberFormatException) {
            false
        }
    }

    // ==================== 字符串/格式校验 ====================

    /**
     * 验证账号格式（6-18 位非中文字符）
     *
     * @param value 待验证的字符串
     * @return 是否为有效账号格式
     */
    @JvmStatic
    fun isAccount(value: String?): Boolean {
        return !value.isNullOrBlank() && PATTERN_ACCOUNT.matcher(value).matches()
    }

    /**
     * 验证密码格式（6-18 位非中文字符）
     *
     * @param value 待验证的字符串
     * @return 是否为有效密码格式
     */
    @JvmStatic
    fun isPassword(value: String?): Boolean {
        return !value.isNullOrBlank() && PATTERN_PASSWORD.matcher(value).matches()
    }

    /**
     * 验证用户名格式（3-20 位字母数字下划线）
     *
     * @param value 待验证的字符串
     * @return 是否为有效用户名格式
     */
    @JvmStatic
    fun isUsername(value: String?): Boolean {
        return !value.isNullOrBlank() && PATTERN_USERNAME.matcher(value).matches()
    }

    /**
     * 验证强密码格式：至少 8 位，包含大小写字母与数字。
     *
     * @param value 密码
     * @return 是否为强密码
     */
    @JvmStatic
    fun isStrongPassword(value: String?): Boolean {
        if (value.isNullOrBlank() || value.length < 8) return false

        val hasLowerCase = value.any { it.isLowerCase() }
        val hasUpperCase = value.any { it.isUpperCase() }
        val hasDigit = value.any { it.isDigit() }

        return hasLowerCase && hasUpperCase && hasDigit
    }

    /**
     * 验证字符串长度是否在指定范围内
     *
     * @param value 待验证的字符串
     * @param minLength 最小长度（包含）
     * @param maxLength 最大长度（包含）
     * @return 是否在长度范围内
     */
    @JvmStatic
    fun isLengthInRange(value: String?, minLength: Int, maxLength: Int): Boolean {
        if (value == null) return false
        return value.length in minLength..maxLength
    }

    /**
     * 验证是否只包含字母
     *
     * @param value 待验证的字符串
     * @return 是否只包含字母
     */
    @JvmStatic
    fun isAlpha(value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        return value.all { it.isLetter() }
    }

    /**
     * 验证是否只包含字母和数字
     *
     * @param value 待验证的字符串
     * @return 是否只包含字母和数字
     */
    @JvmStatic
    fun isAlphanumeric(value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        return value.all { it.isLetterOrDigit() }
    }

    /**
     * 验证字符串是否为数字（可解析为 Double，含负数/小数）
     *
     * @param value 待验证的字符串
     * @return 是否为数字
     */
    @JvmStatic
    fun isNumeric(value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        return try {
            value.toDouble()
            true
        } catch (e: NumberFormatException) {
            false
        }
    }

    /**
     * 验证字符串是否为整数（可解析为 Int，含负数）
     *
     * @param value 待验证的字符串
     * @return 是否为整数
     */
    @JvmStatic
    fun isInteger(value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        return try {
            value.toInt()
            true
        } catch (e: NumberFormatException) {
            false
        }
    }

    /**
     * 验证是否包含中文字符
     *
     * @param value 待验证的字符串
     * @return 是否包含中文字符
     */
    @JvmStatic
    fun containsChinese(value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        return value.any { it in '\u4e00'..'\u9fa5' }
    }

    /**
     * 验证 XML NCName 格式
     *
     * @param value 待验证的字符串
     * @return 是否为有效的 XML NCName
     */
    @JvmStatic
    fun isXmlNCName(value: String?): Boolean {
        return !value.isNullOrBlank() && PATTERN_XML_NCNAME.matcher(value).matches()
    }

    // ==================== 网络/标识校验 ====================

    /**
     * 手机号相关校验（中国大陆手机号、带国际区号的宽松校验、运营商识别、脱敏等）
     * 见 [MobileUtils]，避免在本通用校验类中维护领域语义。
     */

    /**
     * 验证邮箱地址
     *
     * @param value 邮箱地址
     * @return 是否为有效的邮箱地址
     */
    @JvmStatic
    fun isEmail(value: String?): Boolean {
        return !value.isNullOrBlank() && PATTERN_EMAIL.matcher(value).matches()
    }

    /**
     * 验证 IP 地址
     *
     * @param value IP 地址
     * @return 是否为有效的 IP 地址
     */
    @JvmStatic
    fun isIpAddress(value: String?): Boolean {
        return !value.isNullOrBlank() && PATTERN_IP_ADDRESS.matcher(value).matches()
    }

    /**
     * 验证 URL 地址（http/https/ftp/file）
     *
     * @param value URL 地址
     * @return 是否为有效的 URL
     */
    @JvmStatic
    fun isUrl(value: String?): Boolean {
        return !value.isNullOrBlank() && PATTERN_URL.matcher(value).matches()
    }

    /**
     * URL 校验别名（[isUrl] 的同义方法，沿用驼峰大写习惯）。
     *
     * @param value URL 地址
     * @return 是否为有效的 URL
     */
    @JvmStatic
    fun isURL(value: String?): Boolean = isUrl(value)

    /**
     * 验证身份证号码格式（简单规则，18 位）
     *
     * @param value 身份证号码
     * @return 是否为有效身份证格式
     */
    @JvmStatic
    fun isIdCard(value: String?): Boolean {
        return !value.isNullOrBlank() && PATTERN_ID_CARD.matcher(value).matches()
    }

    // ==================== 批量校验 ====================

    /**
     * 批量验证
     *
     * @param values 待验证的字符串列表
     * @param validator 验证函数
     * @return 验证结果映射
     */
    @JvmStatic
    fun <T> batchValidate(values: List<T>, validator: (T) -> Boolean): Map<T, Boolean> {
        return values.associateWith { validator(it) }
    }

    /**
     * 检查所有值是否都通过验证
     *
     * @param values 待验证的字符串列表
     * @param validator 验证函数
     * @return 是否全部通过验证
     */
    @JvmStatic
    fun <T> allValid(values: List<T>, validator: (T) -> Boolean): Boolean {
        return values.all { validator(it) }
    }

    /**
     * 检查是否有值通过验证
     *
     * @param values 待验证的字符串列表
     * @param validator 验证函数
     * @return 是否有值通过验证
     */
    @JvmStatic
    fun <T> anyValid(values: List<T>, validator: (T) -> Boolean): Boolean {
        return values.any { validator(it) }
    }
}

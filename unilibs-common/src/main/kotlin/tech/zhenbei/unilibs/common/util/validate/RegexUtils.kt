package tech.zhenbei.unilibs.common.util.validate

/**
 * 正则表达式工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码只是简单继承Apache Commons的RegExUtils，没有实际价值
 * 2. ❌ 缺乏常用的正则表达式模式和验证方法
 * 3. ✅ 改进：提供常用的正则表达式模式
 * 4. ✅ 改进：提供实用的正则验证方法
 * 5. ✅ 改进：使用Kotlin的Regex类，更简洁
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object RegexUtils {

    // 常用正则表达式模式
    object Patterns {
        /** 手机号码 */
        val MOBILE = Regex("^1[3-9]\\d{9}$")

        /** 邮箱地址 */
        val EMAIL = Regex("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")

        /** 身份证号码（18位） */
        val ID_CARD = Regex("^[1-9]\\d{5}(18|19|20)\\d{2}((0[1-9])|(1[0-2]))(([0-2][1-9])|10|20|30|31)\\d{3}[0-9Xx]$")

        /** 中文字符 */
        val CHINESE = Regex("[\\u4e00-\\u9fa5]")

        /** 数字 */
        val NUMBER = Regex("^-?\\d+(\\.\\d+)?$")

        /** 整数 */
        val INTEGER = Regex("^-?\\d+$")

        /** 正整数 */
        val POSITIVE_INTEGER = Regex("^[1-9]\\d*$")

        /** 负整数 */
        val NEGATIVE_INTEGER = Regex("^-[1-9]\\d*$")

        /** IP地址 */
        val IP_ADDRESS = Regex("^((25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(25[0-5]|2[0-4]\\d|[01]?\\d\\d?)$")

        /** URL地址 */
        val URL = Regex("^(https?|ftp)://[^\\s/$.?#].[^\\s]*$")

        /** 密码强度（至少8位，包含大小写字母、数字） */
        val STRONG_PASSWORD = Regex("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)[a-zA-Z\\d@$!%*?&]{8,}$")

        /** 日期格式 yyyy-MM-dd */
        val DATE_YYYY_MM_DD = Regex("^\\d{4}-\\d{2}-\\d{2}$")

        /** 时间格式 HH:mm:ss */
        val TIME_HH_MM_SS = Regex("^\\d{2}:\\d{2}:\\d{2}$")

        /** 日期时间格式 yyyy-MM-dd HH:mm:ss */
        val DATETIME_YYYY_MM_DD_HH_MM_SS = Regex("^\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}$")
    }

    /**
     * 验证手机号码
     * 
     * @param mobile 手机号码
     * @return 是否为有效的手机号码
     */
    @JvmStatic
    fun isMobile(mobile: String?): Boolean {
        return mobile != null && Patterns.MOBILE.matches(mobile)
    }

    /**
     * 验证邮箱地址
     * 
     * @param email 邮箱地址
     * @return 是否为有效的邮箱地址
     */
    @JvmStatic
    fun isEmail(email: String?): Boolean {
        return email != null && Patterns.EMAIL.matches(email)
    }

    /**
     * 验证身份证号码
     * 
     * @param idCard 身份证号码
     * @return 是否为有效的身份证号码
     */
    @JvmStatic
    fun isIdCard(idCard: String?): Boolean {
        return idCard != null && Patterns.ID_CARD.matches(idCard)
    }

    /**
     * 验证是否包含中文字符
     * 
     * @param text 文本
     * @return 是否包含中文字符
     */
    @JvmStatic
    fun containsChinese(text: String?): Boolean {
        return text != null && Patterns.CHINESE.containsMatchIn(text)
    }

    /**
     * 验证是否为数字
     * 
     * @param str 字符串
     * @return 是否为数字
     */
    @JvmStatic
    fun isNumber(str: String?): Boolean {
        return str != null && Patterns.NUMBER.matches(str)
    }

    /**
     * 验证是否为整数
     * 
     * @param str 字符串
     * @return 是否为整数
     */
    @JvmStatic
    fun isInteger(str: String?): Boolean {
        return str != null && Patterns.INTEGER.matches(str)
    }

    /**
     * 验证是否为正整数
     * 
     * @param str 字符串
     * @return 是否为正整数
     */
    @JvmStatic
    fun isPositiveInteger(str: String?): Boolean {
        return str != null && Patterns.POSITIVE_INTEGER.matches(str)
    }

    /**
     * 验证IP地址
     * 
     * @param ip IP地址
     * @return 是否为有效的IP地址
     */
    @JvmStatic
    fun isIpAddress(ip: String?): Boolean {
        return ip != null && Patterns.IP_ADDRESS.matches(ip)
    }

    /**
     * 验证URL地址
     * 
     * @param url URL地址
     * @return 是否为有效的URL地址
     */
    @JvmStatic
    fun isUrl(url: String?): Boolean {
        return url != null && Patterns.URL.matches(url)
    }

    /**
     * 验证密码强度
     * 
     * @param password 密码
     * @return 是否为强密码
     */
    @JvmStatic
    fun isStrongPassword(password: String?): Boolean {
        return password != null && Patterns.STRONG_PASSWORD.matches(password)
    }

    /**
     * 验证日期格式（yyyy-MM-dd）
     * 
     * @param date 日期字符串
     * @return 是否为有效的日期格式
     */
    @JvmStatic
    fun isDateFormat(date: String?): Boolean {
        return date != null && Patterns.DATE_YYYY_MM_DD.matches(date)
    }

    /**
     * 使用指定正则表达式验证字符串
     * 
     * @param text 待验证的文本
     * @param pattern 正则表达式模式
     * @return 是否匹配
     */
    @JvmStatic
    fun matches(text: String?, pattern: String): Boolean {
        return text != null && Regex(pattern).matches(text)
    }

    /**
     * 使用指定正则表达式查找匹配项
     * 
     * @param text 待搜索的文本
     * @param pattern 正则表达式模式
     * @return 匹配的结果列表
     */
    @JvmStatic
    fun findAll(text: String?, pattern: String): List<String> {
        if (text == null) return emptyList()

        return Regex(pattern).findAll(text).map { it.value }.toList()
    }

    /**
     * 使用正则表达式替换文本
     * 
     * @param text 原始文本
     * @param pattern 正则表达式模式
     * @param replacement 替换内容
     * @return 替换后的文本
     */
    @JvmStatic
    fun replace(text: String?, pattern: String, replacement: String): String? {
        return text?.replace(Regex(pattern), replacement)
    }

    /**
     * 提取字符串中的数字
     * 
     * @param text 文本
     * @return 提取的数字列表
     */
    @JvmStatic
    fun extractNumbers(text: String?): List<String> {
        return findAll(text, "\\d+")
    }

    /**
     * 提取字符串中的中文字符
     * 
     * @param text 文本
     * @return 提取的中文字符列表
     */
    @JvmStatic
    fun extractChinese(text: String?): List<String> {
        return findAll(text, "[\\u4e00-\\u9fa5]+")
    }
}

package tech.zhenbei.unilibs.common.util.validate

import org.slf4j.LoggerFactory
import java.util.regex.Pattern

/**
 * 手机号工具类
 *
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码calcMobileCity方法被注释掉，功能不完整
 * 2. ❌ 手机号正则表达式过时，不支持最新号段
 * 3. ❌ 缺乏号码归属地查询的实际实现
 * 4. ✅ 改进：提供更完整的手机号验证规则
 * 5. ✅ 改进：移除无用的注释代码
 * 6. ✅ 改进：提供更多手机号相关的工具方法
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object MobileUtils {

    private val log = LoggerFactory.getLogger(MobileUtils::class.java)

    // 手机号正则表达式（支持最新号段）
    private val MOBILE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$")

    // 严格的手机号正则表达式（具体号段）
    private val STRICT_MOBILE_PATTERN = Pattern.compile(
        "^(13[0-9]|14[01456879]|15[0-35-9]|16[2567]|17[0-8]|18[0-9]|19[0-35-9])\\d{8}$"
    )

    // 宽松手机号正则表达式（可选 +国际区号 前缀，11 位 1 开头）
    private val PHONE_PATTERN = Pattern.compile("^(\\+\\d+)?1\\d{10}$")

    /**
     * 计算手机号归属地
     *
     * 注意：原Java实现被注释掉，这里提供一个基础框架
     * 实际使用时需要接入第三方API或本地数据库
     *
     * @param mobileNumber 手机号码
     * @return 归属地信息，当前返回空字符串
     */
    @JvmStatic
    fun calcMobileCity(mobileNumber: String): String {
        return try {
            // TODO: 实现手机号归属地查询逻辑
            // 可以接入第三方API或使用本地号段数据库
            // 原实现依赖淘宝API，已不推荐使用

            if (!isMobile(mobileNumber)) {
                log.warn("Invalid mobile number: $mobileNumber")
                return ""
            }

            // 这里可以实现：
            // 1. 调用第三方API（如阿里云、腾讯云等）
            // 2. 使用本地号段数据库
            // 3. 缓存查询结果

            ""
        } catch (e: Exception) {
            log.error("Failed to calculate mobile city for: $mobileNumber", e)
            ""
        }
    }

    /**
     * 验证是否为有效的手机号码
     *
     * @param mobile 手机号码
     * @return 是否为有效的手机号码
     */
    @JvmStatic
    fun isMobile(mobile: String?): Boolean {
        return mobile != null && MOBILE_PATTERN.matcher(mobile).matches()
    }

    /**
     * 严格验证是否为有效的手机号码（验证具体号段）
     *
     * @param mobile 手机号码
     * @return 是否为有效的手机号码
     */
    @JvmStatic
    fun isMobileStrict(mobile: String?): Boolean {
        return mobile != null && STRICT_MOBILE_PATTERN.matcher(mobile).matches()
    }

    /**
     * 宽松验证是否为有效的手机号码（支持 `+国际区号` 前缀）
     * 例如：13812345678、+8613812345678 均通过。
     *
     * 与 [isMobile]（严格中国大陆 11 位）互补，用于不关心具体号段的场景。
     *
     * @param phone 手机号码（可带国际区号前缀）
     * @return 是否为有效的手机号码格式
     */
    @JvmStatic
    fun isPhone(phone: String?): Boolean {
        return phone != null && PHONE_PATTERN.matcher(phone).matches()
    }

    /**
     * 格式化手机号码（添加分隔符）
     * 例如：13812345678 -> 138-1234-5678
     *
     * @param mobile 手机号码
     * @param separator 分隔符，默认为"-"
     * @return 格式化后的手机号码
     */
    @JvmStatic
    @JvmOverloads
    fun formatMobile(mobile: String?, separator: String = "-"): String {
        if (!isMobile(mobile)) {
            return mobile ?: ""
        }

        return "${mobile!!.substring(0, 3)}$separator${mobile.substring(3, 7)}$separator${mobile.substring(7)}"
    }

    /**
     * 隐藏手机号中间四位
     * 例如：13812345678 -> 138****5678
     *
     * @param mobile 手机号码
     * @param mask 掩码字符，默认为"*"
     * @return 隐藏后的手机号码
     */
    @JvmStatic
    @JvmOverloads
    fun maskMobile(mobile: String?, mask: String = "*"): String {
        if (!isMobile(mobile)) {
            return mobile ?: ""
        }

        val maskStr = mask.repeat(4)
        return "${mobile!!.substring(0, 3)}$maskStr${mobile.substring(7)}"
    }

    /**
     * 获取手机号运营商类型
     *
     * @param mobile 手机号码
     * @return 运营商类型
     */
    @JvmStatic
    fun getOperator(mobile: String?): MobileOperator {
        if (!isMobile(mobile)) {
            return MobileOperator.UNKNOWN
        }

        val prefix = mobile!!.substring(0, 3)
        return when (prefix) {
            "134", "135", "136", "137", "138", "139", "147", "150", "151", "152", "157", "158", "159",
            "178", "182", "183", "184", "187", "188", "198" -> MobileOperator.CHINA_MOBILE

            "130", "131", "132", "145", "155", "156", "166", "175", "176", "185", "186", "196" -> MobileOperator.CHINA_UNICOM

            "133", "149", "153", "173", "177", "180", "181", "189", "191", "199" -> MobileOperator.CHINA_TELECOM

            else -> MobileOperator.UNKNOWN
        }
    }

    /**
     * 验证多个手机号码
     *
     * @param mobiles 手机号码列表
     * @return 验证结果，key为手机号，value为是否有效
     */
    @JvmStatic
    fun validateMobiles(mobiles: List<String>): Map<String, Boolean> {
        return mobiles.associateWith { isMobile(it) }
    }

    /**
     * 从文本中提取手机号码
     *
     * @param text 包含手机号的文本
     * @return 提取到的手机号码列表
     */
    @JvmStatic
    fun extractMobiles(text: String?): List<String> {
        if (text.isNullOrBlank()) return emptyList()

        val matcher = MOBILE_PATTERN.matcher(text)
        val mobiles = mutableListOf<String>()

        while (matcher.find()) {
            mobiles.add(matcher.group())
        }

        return mobiles
    }

    /**
     * 手机号运营商枚举
     */
    enum class MobileOperator(val operatorName: String) {
        CHINA_MOBILE("中国移动"),
        CHINA_UNICOM("中国联通"),
        CHINA_TELECOM("中国电信"),
        UNKNOWN("未知")
    }
}

package tech.zhenbei.unilibs.common.crypto

import java.security.SecureRandom

/**
 * 口令 BCrypt 哈希与强度工具——**自带钥匙的工具层**（口令策略由调用方负责）。
 *
 * 2026-09-28 自 util.encrypt 包并入。哈希/校验走 hutool 标准 BCrypt（`$2a$` 通用格式），
 * 供 uiam 等宿主凭据校验使用。2026-09-28 同批清理：删除与标准格式不兼容的
 * `checkPasswordNative`/hex 自造格式死代码；[needsRehash] 改为解析标准 BCrypt 成本因子
 * （原实现对标准哈希恒解析失败、恒返回 true）。
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object PasswordUtils {

    private const val DEFAULT_COST = 10
    private val secureRandom = SecureRandom()

    /**
     * 为原始密码生成BCrypt哈希
     */
    @JvmStatic
    fun genHashPassword(password: String): String {
        return genHashPassword(password, DEFAULT_COST)
    }

    /**
     * 为原始密码生成BCrypt哈希（指定成本因子）
     *
     * 使用 Hutool 的标准 BCrypt 实现，确保与 checkPassword() 兼容
     */
    @JvmStatic
    fun genHashPassword(password: String, cost: Int): String {
        require(cost in 4..31) { "BCrypt成本因子必须在4-31之间" }

        // 🔧 修复：使用 Hutool 的标准 BCrypt 实现
        // BCrypt.hashpw() 会自动生成 salt 并返回标准格式的哈希
        val salt = cn.hutool.v7.crypto.digest.BCrypt.gensalt(cost)
        return cn.hutool.v7.crypto.digest.BCrypt.hashpw(password, salt)
    }

    /**
     * 验证密码是否匹配
     */
    @JvmStatic
    fun checkPassword(passwordPlain: String?, passwordDigest: String?): Boolean {
        return cn.hutool.v7.crypto.digest.BCrypt.checkpw(passwordPlain, passwordDigest)
    }

    /**
     * 验证密码强度
     */
    @JvmStatic
    fun validatePasswordStrength(password: String): PasswordStrength {
        if (password.length < 6) {
            return PasswordStrength.WEAK
        }

        var score = 0

        // 长度检查
        when {
            password.length >= 12 -> score += 2
            password.length >= 8 -> score += 1
        }

        // 字符类型检查
        if (password.any { it.isLowerCase() }) score++
        if (password.any { it.isUpperCase() }) score++
        if (password.any { it.isDigit() }) score++
        if (password.any { !it.isLetterOrDigit() }) score++

        return when {
            score >= 6 -> PasswordStrength.STRONG
            score >= 4 -> PasswordStrength.MEDIUM
            else -> PasswordStrength.WEAK
        }
    }

    /**
     * 生成随机密码
     */
    @JvmStatic
    fun generateRandomPassword(length: Int = 12): String {
        require(length >= 4) { "密码长度至少为4位" }

        val lowercase = "abcdefghijklmnopqrstuvwxyz"
        val uppercase = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val digits = "0123456789"
        val special = "!@#$%^&*"
        val allChars = lowercase + uppercase + digits + special

        // 确保包含各种字符类型
        val result = StringBuilder()
        result.append(lowercase[secureRandom.nextInt(lowercase.length)])
        result.append(uppercase[secureRandom.nextInt(uppercase.length)])
        result.append(digits[secureRandom.nextInt(digits.length)])
        result.append(special[secureRandom.nextInt(special.length)])

        // 填充剩余长度
        repeat(length - 4) {
            result.append(allChars[secureRandom.nextInt(allChars.length)])
        }

        // 打乱顺序
        val chars = result.toString().toCharArray()
        for (i in chars.indices) {
            val j = secureRandom.nextInt(chars.size)
            val temp = chars[i]
            chars[i] = chars[j]
            chars[j] = temp
        }

        return String(chars)
    }

    /**
     * 检查密码是否需要重新哈希（成本因子过低）
     *
     * 解析标准 BCrypt 格式 `$2a$<cost>$...` 的成本因子（[genHashPassword]/[checkPassword]
     * 的产出与输入即此格式）；解析失败（非标准/损坏哈希）按需要重哈希处理。
     */
    @JvmStatic
    fun needsRehash(passwordDigest: String, minCost: Int = DEFAULT_COST): Boolean {
        val cost = passwordDigest.split('$').getOrNull(2)?.toIntOrNull() ?: return true
        return cost < minCost
    }

    /**
     * 密码强度枚举
     */
    enum class PasswordStrength(val description: String) {
        WEAK("弱密码"),
        MEDIUM("中等密码"),
        STRONG("强密码")
    }

    /**
     * 密码验证结果
     */
    data class ValidationResult(
        val isValid: Boolean,
        val strength: PasswordStrength,
        val suggestions: List<String>
    )

    /**
     * 全面的密码验证
     */
    @JvmStatic
    fun validatePassword(password: String, minLength: Int = 8): ValidationResult {
        val suggestions = mutableListOf<String>()

        if (password.length < minLength) {
            suggestions.add("密码长度至少需要${minLength}位")
        }

        if (!password.any { it.isLowerCase() }) {
            suggestions.add("至少包含一个小写字母")
        }

        if (!password.any { it.isUpperCase() }) {
            suggestions.add("至少包含一个大写字母")
        }

        if (!password.any { it.isDigit() }) {
            suggestions.add("至少包含一个数字")
        }

        if (!password.any { !it.isLetterOrDigit() }) {
            suggestions.add("至少包含一个特殊字符")
        }

        val strength = validatePasswordStrength(password)
        val isValid = suggestions.isEmpty() && strength != PasswordStrength.WEAK

        return ValidationResult(isValid, strength, suggestions)
    }

    // ================================ 私有辅助方法 ================================
}

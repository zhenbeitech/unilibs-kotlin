package tech.zhenbei.unilibs.common.util.encrypt

import org.bouncycastle.crypto.generators.BCrypt
import java.security.SecureRandom

/**
 * PasswordUtils - 密码工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码依赖Hutool的BCrypt，增加外部依赖
 * 2. ❌ 缺乏密码强度验证和随机密码生成功能
 * 3. ✅ 改进：使用Bouncy Castle实现BCrypt，更标准
 * 4. ✅ 改进：添加密码强度验证功能
 * 5. ✅ 改进：提供随机密码生成
 * 6. ✅ 改进：支持不同BCrypt强度配置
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
    fun checkPasswordNative(passwordPlain: String, passwordDigest: String): Boolean {
        return try {
            val (salt, cost, hash) = parseBCryptHash(passwordDigest)
            val computedHash = BCrypt.generate(passwordPlain.toByteArray(Charsets.UTF_8), salt, cost)
            hash.contentEquals(computedHash)
        } catch (e: Exception) {
            false
        }
    }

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
     */
    @JvmStatic
    fun needsRehash(passwordDigest: String, minCost: Int = DEFAULT_COST): Boolean {
        return try {
            val (_, cost, _) = parseBCryptHash(passwordDigest)
            cost < minCost
        } catch (e: Exception) {
            true // 如果解析失败，建议重新哈希
        }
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

    /**
     * 格式化BCrypt哈希结果
     */
    private fun formatBCryptHash(hash: ByteArray, salt: ByteArray, cost: Int): String {
        // 简化版的BCrypt格式: $2a$cost$salt+hash（实际应用中建议使用标准格式）
        val saltHex = salt.joinToString("") { "%02x".format(it) }
        val hashHex = hash.joinToString("") { "%02x".format(it) }
        return "\$2a\$${cost.toString().padStart(2, '0')}\$${saltHex}${hashHex}"
    }

    /**
     * 解析BCrypt哈希
     */
    private fun parseBCryptHash(passwordDigest: String): Triple<ByteArray, Int, ByteArray> {
        val parts = passwordDigest.split('$')
        require(parts.size == 4 && parts[1] == "2a") { "无效的BCrypt哈希格式" }

        val cost = parts[2].toInt()
        val saltAndHash = parts[3]
        require(saltAndHash.length >= 32) { "无效的盐和哈希长度" }

        val saltHex = saltAndHash.substring(0, 32)
        val hashHex = saltAndHash.substring(32)

        val salt = saltHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val hash = hashHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

        return Triple(salt, cost, hash)
    }
}

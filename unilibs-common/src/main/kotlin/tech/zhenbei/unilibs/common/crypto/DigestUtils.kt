package tech.zhenbei.unilibs.common.crypto

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.*
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * 哈希与随机串工具（纯逻辑，便于单测）。
 *
 * 2026-09-28 自 util.encrypt 包并入。与 [PasswordUtils]（BCrypt 慢哈希）互补：
 * 本类只做摘要与一次性令牌；密钥托管的等值索引场景用 [HmacSha256BlindIndexCipher]
 * （32 字节密钥校验 + fail-fast），本类 [hmacSha256Hex] 面向调用方自带 secret 的签名用法。
 *
 * @author UIAM Team
 */
object DigestUtils {

    private val secureRandom = SecureRandom()

    /** 生成 [byteLength] 字节随机串，Base64url 无填充编码。用于一次性令牌等。 */
    @JvmStatic
    fun generateRandomToken(byteLength: Int = 32): String {
        val raw = ByteArray(byteLength).also { secureRandom.nextBytes(it) }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw)
    }

    /** MD5 哈希，返回小写十六进制串。仅用于非安全场景（如指纹/缓存键），不要用于口令存储。 */
    @JvmStatic
    fun md5Hex(data: String): String {
        val md = MessageDigest.getInstance("MD5")
        val raw = md.digest(data.toByteArray(Charsets.UTF_8))
        return raw.joinToString("") { "%02x".format(it) }
    }

    /** SHA-256 哈希，返回小写十六进制串。 */
    @JvmStatic
    fun sha256Hex(data: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val raw = md.digest(data.toByteArray(Charsets.UTF_8))
        return raw.joinToString("") { "%02x".format(it) }
    }

    /** HMAC-SHA256，返回小写十六进制串。 */
    @JvmStatic
    fun hmacSha256Hex(data: String, secret: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val raw = mac.doFinal(data.toByteArray(Charsets.UTF_8))
        return raw.joinToString("") { "%02x".format(it) }
    }
}

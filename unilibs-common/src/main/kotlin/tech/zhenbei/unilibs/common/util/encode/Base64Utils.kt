package tech.zhenbei.unilibs.common.util.encode

import java.util.*

/**
 * Base64Utils - Base64编码解码工具类
 * 
 * 提供Base64编码和解码的便捷方法
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object Base64Utils {

    /**
     * Base64编码
     */
    @JvmStatic
    fun encode(src: ByteArray): ByteArray {
        return if (src.isEmpty()) src else Base64.getEncoder().encode(src)
    }

    /**
     * Base64解码
     */
    @JvmStatic
    fun decode(src: ByteArray): ByteArray {
        return if (src.isEmpty()) src else Base64.getDecoder().decode(src)
    }

    /**
     * URL安全的Base64编码
     */
    @JvmStatic
    fun encodeUrlSafe(src: ByteArray): ByteArray {
        return if (src.isEmpty()) src else Base64.getUrlEncoder().encode(src)
    }

    /**
     * URL安全的Base64解码
     */
    @JvmStatic
    fun decodeUrlSafe(src: ByteArray): ByteArray {
        return if (src.isEmpty()) src else Base64.getUrlDecoder().decode(src)
    }

    /**
     * Base64编码为字符串
     */
    @JvmStatic
    fun encodeToString(src: ByteArray): String {
        return if (src.isEmpty()) "" else Base64.getEncoder().encodeToString(src)
    }

    /**
     * 从Base64字符串解码
     */
    @JvmStatic
    fun decodeFromString(src: String): ByteArray {
        return if (src.isEmpty()) ByteArray(0) else Base64.getDecoder().decode(src)
    }

    /**
     * URL安全的Base64编码为字符串
     */
    @JvmStatic
    fun encodeToUrlSafeString(src: ByteArray): String {
        return Base64.getUrlEncoder().encodeToString(src)
    }

    /**
     * 从URL安全的Base64字符串解码
     */
    @JvmStatic
    fun decodeFromUrlSafeString(src: String): ByteArray {
        return Base64.getUrlDecoder().decode(src)
    }

    /**
     * 字符串Base64编码
     */
    @JvmStatic
    fun encodeString(src: String): String {
        return encodeToString(src.toByteArray())
    }

    /**
     * 字符串Base64解码
     */
    @JvmStatic
    fun decodeString(src: String): String {
        return String(decodeFromString(src))
    }

    /**
     * URL安全的字符串Base64编码
     */
    @JvmStatic
    fun encodeUrlSafeString(src: String): String {
        return encodeToUrlSafeString(src.toByteArray())
    }

    /**
     * URL安全的字符串Base64解码
     */
    @JvmStatic
    fun decodeUrlSafeString(src: String): String {
        return String(decodeFromUrlSafeString(src))
    }
}
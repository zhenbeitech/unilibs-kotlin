package tech.zhenbei.unilibs.common.util.id

import cn.hutool.v7.core.data.id.NanoId
import java.security.SecureRandom

/**
 * NanoId 工具类 —— 基于 Hutool 7 [NanoId] 的薄封装。
 *
 * 不重新实现 nanoid 的无偏拒绝采样算法：Hutool 的实现（mask + reject）与 nanoid 官方
 * 逐字节等价，且 unilibs-common 已依赖 hutool-all，零新增依赖。
 *
 * 同时提供项目常用预设（standardId / shortId / secret），本质是 [custom] 的常用调用。
 *
 * @author Zhenbei Tech
 */
object NanoIdUtils {

    /** 数字 + 小写字母（36 字符），用于可读 ID。 */
    private const val LOWERCASE_ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyz"

    /** 数字 + 小写字母 + 大写字母（62 字符），用于密钥等。 */
    private const val FULL_ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"

    private val secureRandom = SecureRandom()

    /** 生成默认长度 21 的 NanoId（Hutool 默认 URL-safe 64 字符集）。 */
    @JvmStatic
    fun generate(size: Int = 21): String = NanoId.randomNanoId(size)

    /**
     * 自定义字符集与长度，复刻 nanoid `customAlphabet(alphabet, size)`。
     *
     * @param alphabet 字符集（长度 1..255）
     * @param size     ID 长度（必须 > 0）
     */
    @JvmStatic
    fun custom(alphabet: String, size: Int): String =
        NanoId.randomNanoId(secureRandom, alphabet.toCharArray(), size)

    /** 标准 ID（21 字符，小写字母+数字）。 */
    @JvmStatic
    fun standardId(): String = custom(LOWERCASE_ALPHABET, 21)

    /** 标准短 ID（12 字符，小写字母+数字）。 */
    @JvmStatic
    fun shortId(): String = custom(LOWERCASE_ALPHABET, 12)

    /** 标准密钥（32 字符，大小写+数字）。 */
    @JvmStatic
    fun secret(): String = custom(FULL_ALPHABET, 32)
}

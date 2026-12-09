package tech.zhenbei.unilibs.common.crypto

import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.util.*
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * 默认 [BlindIndexCipher] 实现：HMAC-SHA256，小写 hex（64 字符）。
 *
 * 语义要点：
 * - pepper key **独立于加密主密钥**：加密主密钥泄露面（可逆解密）与盲索引 pepper
 *   泄露面（字典穷举还原）不同，两者分离使「轮换/收紧」互不牵连，且盲索引密钥永不参与解密；
 * - 确定性输出：同明文同 key 恒等——密文（随机 IV）不可等值比较，盲索引补上等值查询面；
 * - pepper fail-fast 选「首次使用」：构造函数不校验，index 首次实际用钥时校验，
 *   同 [AesGcmCredentialCipher] 先例——测试与无凭据场景启动进程不炸；
 * - 换 pepper = 全部 `*_idx` 列作废，须重算重填（宿主运维手册口径）。
 *
 * [blindIndexKeyInvalidMessage] 是 fail-fast 消息注入口，口径同
 * [AesGcmCredentialCipher.masterKeyInvalidMessage]。
 */
class HmacSha256BlindIndexCipher @JvmOverloads constructor(
    pepperKey: ByteArray?,
    private val blindIndexKeyInvalidMessage: String = DEFAULT_BLIND_INDEX_KEY_INVALID_MESSAGE,
) : BlindIndexCipher {

    private val pepperKey: ByteArray? = pepperKey?.clone()

    override fun index(plaintext: String?): String? {
        if (plaintext.isNullOrBlank()) {
            return null
        }
        try {
            val mac = Mac.getInstance(ALGORITHM)
            mac.init(SecretKeySpec(ensureKey(), KEY_ALGORITHM))
            val digest = mac.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
            val hex = HexFormat.of().formatHex(digest)
            if (hex.length != HEX_LENGTH) {
                throw IllegalStateException("盲索引输出宽度异常: ${hex.length}")
            }
            return hex
        } catch (e: GeneralSecurityException) {
            throw IllegalStateException("盲索引计算失败", e)
        }
    }

    /** 首次实际用钥时校验（构造不校验）：key 缺失或解码后非 32 字节即 fail-fast，消息为宿主注入的配置指引。 */
    private fun ensureKey(): ByteArray {
        val key = pepperKey
        if (key == null || key.size != KEY_LENGTH_BYTES) {
            throw IllegalStateException(blindIndexKeyInvalidMessage)
        }
        return key
    }

    companion object {
        /**
         * 默认 fail-fast 消息：不含宿主配置方式。
         * 宿主应用应经构造参数注入含自身环境变量名的完整指引。
         */
        const val DEFAULT_BLIND_INDEX_KEY_INVALID_MESSAGE: String =
            "盲索引密钥未配置或非法。请按应用说明以 Base64 编码注入 32 字节 " +
                    "HMAC 密钥（生成：openssl rand -base64 32），配置后重启进程。" +
                    "密钥经环境变量或安全配置注入，禁止写入任何 yml/properties。"

        private const val ALGORITHM = "HmacSHA256"
        private const val KEY_ALGORITHM = "HMAC"
        private const val KEY_LENGTH_BYTES = 32

        /** HMAC-SHA256 输出 256 bit = 64 个小写 hex 字符（DDL 列宽 varchar(64) 的依据）。 */
        private const val HEX_LENGTH = 64
    }
}

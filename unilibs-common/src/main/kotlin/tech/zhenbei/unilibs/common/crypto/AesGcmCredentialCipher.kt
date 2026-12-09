package tech.zhenbei.unilibs.common.crypto

import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.Provider
import java.security.SecureRandom
import java.util.*
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * 默认 [CredentialCipher] 实现：AES-256-GCM。
 *
 * 密文格式（冻结契约）：
 * `v1:Base64( IV[12] || GCM-ct || GCM-tag[16] )`——v1 = AES-256-GCM，密钥 = 主密钥直用，
 * 刻意不做 DEK 信封；换 KMS/合规产品时以 `v2:` 起步、解密端按前缀分派，`v1:` 行原地可读。
 *
 * 语义要点：
 * - SecureRandom 每次 12 字节 IV：同明文两次加密产物不同，密文不可等值比较
 *   （下游禁止 eq(凭据列) 类 WHERE 条件）；
 * - 无 `v<数字>:` 前缀 = 存量明文，原样返回（懒迁移读侧兼容，不做数据搬迁）；
 *   `v2:`..`v9:` 前缀但本实现不识别 → IllegalStateException（为双读迁移预留）；
 * - 主密钥 fail-fast 选「首次使用」：构造函数不校验，encrypt/decrypt 首次实际用钥时校验——
 *   测试与无凭据场景大量启动进程但极少触达凭据列，启动即炸会打断冒烟与测试面；
 * - 主密钥字节数组构造时防御性拷贝，无 getter、无 toString 覆盖，无任何对外暴露面。
 *
 * [masterKeyInvalidMessage] 是 fail-fast 消息注入口：key 缺失/非法时首次用钥抛出的
 * IllegalStateException 即用它。默认文案为通用提示；宿主应用应传入含自身配置方式
 * （环境变量名等）的完整指引，让报错直接可执行。
 */
class AesGcmCredentialCipher @JvmOverloads constructor(
    masterKey: ByteArray?,
    private val masterKeyInvalidMessage: String = DEFAULT_MASTER_KEY_INVALID_MESSAGE,
    private val jceProvider: Provider? = null,
    private val jceProviderName: String? = null,
) : CredentialCipher {

    private val masterKey: ByteArray? = masterKey?.clone()
    private val random = SecureRandom()

    override fun encrypt(plaintext: String?): String? {
        if (plaintext == null) return null
        if (plaintext.isEmpty()) return plaintext
        val key = ensureKey()
        try {
            val cipher = newCipher()
            val iv = ByteArray(IV_LENGTH_BYTES)
            random.nextBytes(iv)
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
            val encrypted = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
            val payload = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, payload, 0, iv.size)
            System.arraycopy(encrypted, 0, payload, iv.size, encrypted.size)
            return VERSION_PREFIX + Base64.getEncoder().encodeToString(payload)
        } catch (e: GeneralSecurityException) {
            throw IllegalStateException("凭据加密失败", e)
        }
    }

    override fun decrypt(stored: String?): String? {
        if (stored == null) return null
        if (stored.isEmpty()) return stored
        if (!isVersioned(stored)) return stored
        val version = Character.getNumericValue(stored[1])
        if (version != 1) {
            throw IllegalStateException(
                "凭据密文版本 v$version: 不被当前实现识别，请升级加密库或按升级说明迁移（版本前缀为算法演进点，为双读迁移预留）"
            )
        }
        val key = ensureKey()
        try {
            val payload = Base64.getDecoder().decode(stored.substring(VERSION_PREFIX_LENGTH))
            if (payload.size < IV_LENGTH_BYTES + TAG_LENGTH_BYTES) {
                throw IllegalStateException(DECRYPT_FAILED_MESSAGE)
            }
            val cipher = newCipher()
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, payload, 0, IV_LENGTH_BYTES))
            val plaintext = cipher.doFinal(payload, IV_LENGTH_BYTES, payload.size - IV_LENGTH_BYTES)
            return String(plaintext, StandardCharsets.UTF_8)
        } catch (e: GeneralSecurityException) {
            // 含 GCM 认证失败（AEADBadTagException）：包装上抛，消息不含密文原文
            throw IllegalStateException(DECRYPT_FAILED_MESSAGE, e)
        } catch (e: IllegalArgumentException) {
            // 非法 Base64：同口径包装
            throw IllegalStateException(DECRYPT_FAILED_MESSAGE, e)
        }
    }

    /** 首次实际用钥时校验（构造不校验）：key 缺失或解码后非 32 字节即 fail-fast，消息为宿主注入的配置指引。 */
    private fun ensureKey(): SecretKey {
        val key = masterKey
        if (key == null || key.size != KEY_LENGTH_BYTES) {
            throw IllegalStateException(masterKeyInvalidMessage)
        }
        return SecretKeySpec(key, KEY_ALGORITHM)
    }

    private fun newCipher(): Cipher {
        jceProvider?.let { return Cipher.getInstance(TRANSFORMATION, it) }
        jceProviderName?.let { return Cipher.getInstance(TRANSFORMATION, it) }
        return Cipher.getInstance(TRANSFORMATION)
    }

    /** `v + 单个数字 + :` 开头才算版本化密文；其余（含大写 V、v12: 等）一律视为存量明文。 */
    private fun isVersioned(stored: String): Boolean =
        stored.length >= VERSION_PREFIX_LENGTH && stored[0] == 'v' && stored[1].isDigit() && stored[2] == ':'

    companion object {
        /** 版本前缀 = 算法演进点：v1 = AES-256-GCM 主密钥直用；将来信封加密/KMS 以 v2: 起步。 */
        const val VERSION_PREFIX = "v1:"

        /**
         * 默认 fail-fast 消息：不含宿主配置方式。
         * 宿主应用应经构造参数注入含自身环境变量名的完整指引（见 [masterKeyInvalidMessage]）。
         */
        const val DEFAULT_MASTER_KEY_INVALID_MESSAGE: String =
            "凭据加密主密钥未配置或非法。请按应用说明以 Base64 编码注入 32 字节 " +
                    "AES-256 密钥（生成：openssl rand -base64 32），配置后重启进程。" +
                    "密钥经环境变量或安全配置注入，禁止写入任何 yml/properties。"

        /** 解密失败消息：不含密文原文（异常消息可能进日志/响应，密文不可回显）。 */
        private const val DECRYPT_FAILED_MESSAGE = "凭据密文解密失败：密文损坏或密钥不匹配"

        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEY_ALGORITHM = "AES"
        private const val KEY_LENGTH_BYTES = 32
        private const val IV_LENGTH_BYTES = 12
        private const val TAG_LENGTH_BITS = 128
        private const val TAG_LENGTH_BYTES = 16
        private const val VERSION_PREFIX_LENGTH = 3
    }
}

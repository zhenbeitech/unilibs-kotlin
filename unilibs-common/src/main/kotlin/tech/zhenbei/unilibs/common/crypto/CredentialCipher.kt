package tech.zhenbei.unilibs.common.crypto

/**
 * 可逆凭据加解密契约：入参/出参均为业务明文。null 恒通（encrypt(null)=null）。
 *
 * 实现方语义要求：
 * - [encrypt]：null → null；空串原样返回（不加密，保住业务侧 isBlank() 判空语义）；
 * - [decrypt]：null → null；空串 → 空串；无版本前缀 → 原样返回（存量明文懒迁移读侧兼容）。
 *
 * 演进点：接 GB/T 37092 合规密码产品或云 KMS 时，提供方实现本接口直接替换 Bean，
 * 密文信封随之换格式、版本前缀升位（如 `v2:`），新旧前缀并存由实现内 decrypt 分派消化。
 */
interface CredentialCipher {

    /**
     * 明文 → 密文（带版本前缀）。null → null；空串原样返回。
     * 实现须保证同明文两次调用产物不同（随机 IV），密文不可等值比较。
     */
    fun encrypt(plaintext: String?): String?

    /**
     * 库值 → 明文。null → null；无前缀 → 原样返回（存量明文兼容）。
     * 认证失败/密文损坏抛 [IllegalStateException]，消息不得含密文原文。
     */
    fun decrypt(stored: String?): String?
}

package tech.zhenbei.unilibs.common.crypto

/**
 * 加密停用逃生语义（正式逃生口而非测试桩）：恒等直通——
 * encrypt/decrypt 对 null/空串照旧，其余原样返回，不产生也不识别 `v1:` 前缀。
 *
 * 停用期间的读写均为明文；存量 `v1:` 密文将原样读出（不可解），
 * 故宿主装配本实现时应以 WARN 提示（如 `crypto.enabled=false` 开关默认态）。
 */
class PassthroughCredentialCipher : CredentialCipher {

    override fun encrypt(plaintext: String?): String? = plaintext

    override fun decrypt(stored: String?): String? = stored
}

package tech.zhenbei.unilibs.common.crypto

/**
 * 盲索引契约：确定性单向 HMAC，登录键等值查询的索引面。
 *
 * 与可逆的 [CredentialCipher] 互补：密文（AES-GCM 随机 IV）不可等值比较，
 * 登录键的「等值查询 → 行」路径改走本索引列——`*_idx = index(明文)`，
 * 查询条件 `eq(idx 列, index(入参))`，明文列上不再出现任何等值条件。
 *
 * 实现方语义要求：
 * - null/blank → null（不进索引，与现网 `列 IS NULL` 语义对齐）；
 * - 确定性：同明文同 key 恒等输出（可等值比较），非随机；
 * - 单向：索引值不含可逆信息，泄露不还原明文（暴露同值等价关系，pepper 与加密主密钥同级保管且必须不同值）。
 */
interface BlindIndexCipher {

    /**
     * 明文 → 盲索引值（确定性）。null/blank → null。
     * 实现须保证同明文两次调用产物相同，且输出宽度固定（DDL 侧按此定列宽）。
     */
    fun index(plaintext: String?): String?
}

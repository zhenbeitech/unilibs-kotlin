package tech.zhenbei.unilibs.common.crypto

/**
 * 盲索引停用逃生语义（正式逃生口而非测试桩）：恒等直通——
 * index(null/blank)=null，其余原样返回，与 [PassthroughCredentialCipher] 口径一致。
 *
 * 注意：停用期间写入的 `*_idx` 列落的是**明文**；曾在停用状态下写入过 idx 列的库，
 * 重新启用前必须清空全部 `*_idx` 列再重启（由宿主迁移器自动重算）——宿主运维手册口径。
 */
class PassthroughBlindIndexCipher : BlindIndexCipher {

    override fun index(plaintext: String?): String? =
        if (plaintext.isNullOrBlank()) null else plaintext
}

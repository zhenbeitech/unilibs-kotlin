package tech.zhenbei.unilibs.wecom.service.config

/**
 * Credentials for a self-built (企业内部开发 / INTERNAL) WeCom application.
 *
 * One such tuple maps to exactly one self-built app in one corp; a corp may run
 * several self-built apps, each with its own [EnterpriseWecomConfig] and thus its
 * own resolved [tech.zhenbei.unilibs.wecom.service.IUniWecomService].
 *
 * @property corpId       企业 CorpID。
 * @property agentId      自建应用 AgentID（WeCom 要求 int）。
 * @property secret       自建应用 Secret（即 corp_secret / agent_secret）。
 * @property token        回调消息校验 Token（可为空——仅同步调用时不必要）。
 * @property aesKey       回调消息解密 EncodingAESKey（同上）。
 * @property cacheKeyPrefix Redis token-cache 命名空间前缀，多租户隔离用；默认 `wecom:enterprise:`。
 */
data class EnterpriseWecomConfig(
    val corpId: String,
    val agentId: Int?,
    val secret: String,
    val token: String? = null,
    val aesKey: String? = null,
    val cacheKeyPrefix: String = "wecom:enterprise:"
)

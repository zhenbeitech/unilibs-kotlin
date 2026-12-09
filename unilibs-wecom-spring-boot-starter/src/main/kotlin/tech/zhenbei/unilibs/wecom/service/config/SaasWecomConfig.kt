package tech.zhenbei.unilibs.wecom.service.config

/**
 * Credentials for a third-party / suite (第三方应用开发 / 服务商代开发 / THIRD_PARTY)
 * WeCom application.
 *
 * One such tuple maps to exactly one suite (服务商套件) that can serve many authorized
 * corps. Per-authorized-corp access tokens are obtained at runtime via the suite
 * access token + the corp's permanent code, so this config only carries the
 * suite-level identity — the corp side is resolved by the caller when needed.
 *
 * Note: WeCom's "服务商代开发" is the same credential chain as "第三方应用开发"
 * (both go through suite_id/suite_secret → suite_access_token → corp token); the
 * difference is only the authorization type selected in the WeCom admin console,
 * so it is NOT modeled as a separate mode here.
 *
 * @property suiteId        套件 SuiteID。
 * @property suiteSecret    套件 SuiteSecret。
 * @property token          套件回调校验 Token。
 * @property aesKey         套件回调解密 EncodingAESKey。
 * @property cacheKeyPrefix Redis token-cache 命名空间前缀；默认 `wecom:saas:`。
 */
data class SaasWecomConfig(
    val suiteId: String,
    val suiteSecret: String,
    val token: String? = null,
    val aesKey: String? = null,
    val cacheKeyPrefix: String = "wecom:saas:"
)

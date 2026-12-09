package tech.zhenbei.unilibs.wecom.service.config

import me.chanjar.weixin.cp.config.impl.WxCpRedissonConfigImpl
import me.chanjar.weixin.cp.config.impl.WxCpTpRedissonConfigImpl
import org.redisson.api.RedissonClient
import tech.zhenbei.unilibs.wecom.service.IUniWecomSaasService
import tech.zhenbei.unilibs.wecom.service.IUniWecomService
import tech.zhenbei.unilibs.wecom.service.impl.UniWecomSaasServiceImpl
import tech.zhenbei.unilibs.wecom.service.impl.UniWecomServiceImpl

/**
 * Builds fully-configured, tenant-specific WeCom service instances from pure
 * credential tuples, encapsulating the WxJava config-storage wiring (token fetch
 * + Redis caching are handled internally by the Redisson-backed storage).
 *
 * This is the library-level seam that every consuming project should reach for
 * instead of hand-writing the `WxCpRedissonConfigImpl` setter chain. What stays
 * out of this builder: *where* the credentials come from (which table, which
 * tenant, yml vs DB) — that is a project-level business concern and belongs in a
 * project-level factory.
 *
 * Two modes are supported, matching WeCom's two distinct credential chains:
 *
 * - [buildEnterprise] — 企业内部开发 / self-built app. One corp + one secret.
 * - [buildSaas] — 第三方应用开发 / 服务商代开发 (suite). One suite credential
 *   set powers every authorized corp; per-corp tokens are obtained at runtime.
 *
 * (WeCom's "服务商代开发" shares the suite credential chain with "第三方应用开发"
 * and is therefore NOT a separate builder path.)
 */
class UniWecomServiceBuilder(private val redissonClient: RedissonClient) {

    /**
     * Builds a self-built-app ([IUniWecomService]) client for one corp.
     */
    fun buildEnterprise(config: EnterpriseWecomConfig): IUniWecomService {
        require(config.corpId.isNotBlank()) { "corpId must not be blank" }
        require(config.secret.isNotBlank()) { "secret must not be blank" }

        val storage = WxCpRedissonConfigImpl(redissonClient, config.cacheKeyPrefix)
        storage.corpId = config.corpId
        // weixin-java 4.8.6 起 WxCpDefaultConfigStorage.agentId 为 Long（配置面仍以 Int 表达 agentId）
        config.agentId?.let { storage.agentId = it.toLong() }
        storage.corpSecret = config.secret
        config.token?.takeIf { it.isNotBlank() }?.let { storage.token = it }
        config.aesKey?.takeIf { it.isNotBlank() }?.let { storage.aesKey = it }

        return UniWecomServiceImpl().apply { setWxCpConfigStorage(storage) }
    }

    /**
     * Builds a suite ([IUniWecomSaasService]) client for one service provider.
     * The returned client can later resolve per-corp access tokens via the suite
     * access token + each authorized corp's permanent code.
     */
    fun buildSaas(config: SaasWecomConfig): IUniWecomSaasService {
        require(config.suiteId.isNotBlank()) { "suiteId must not be blank" }
        require(config.suiteSecret.isNotBlank()) { "suiteSecret must not be blank" }

        // WxCpTpRedissonConfigImpl(redissonClient, keyPrefix) internally wires a
        // RedissonWxRedisOps; the suite-credential setters come from its
        // WxCpTpDefaultConfigImpl parent (Lombok @Data).
        val storage = WxCpTpRedissonConfigImpl(redissonClient, config.cacheKeyPrefix)
        storage.suiteId = config.suiteId
        storage.suiteSecret = config.suiteSecret
        config.token?.takeIf { it.isNotBlank() }?.let { storage.token = it }
        config.aesKey?.takeIf { it.isNotBlank() }?.let { storage.encodingAESKey = it }

        return UniWecomSaasServiceImpl().apply { setWxCpTpConfigStorage(storage) }
    }
}


package tech.zhenbei.unilibs.wecom.config

import me.chanjar.weixin.cp.api.WxCpService
import org.redisson.api.RedissonClient
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import tech.zhenbei.unilibs.wecom.property.WecomProperties
import tech.zhenbei.unilibs.wecom.service.IUniWecomService
import tech.zhenbei.unilibs.wecom.service.IWecomSaasOAuth2Service
import tech.zhenbei.unilibs.wecom.service.config.UniWecomServiceBuilder
import tech.zhenbei.unilibs.wecom.service.impl.UniWecomServiceImpl
import tech.zhenbei.unilibs.wecom.service.impl.WecomSaasOAuth2ServiceImpl
import java.lang.reflect.Proxy

/**
 * 企业微信自动配置类
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
@AutoConfiguration
@ConditionalOnWebApplication
@EnableConfigurationProperties(WecomProperties::class)
class WecomAutoConfiguration(
    private val wecomProperties: WecomProperties
) {

    /**
     * 企业微信服务构建器：把"凭据 → 配好的 WxCpService"这一通用动作收口在库内，
     * 项目侧 factory 只需解析出凭据后调用本构建器，无需重复写 config storage 的 setter 链。
     * 仅当 classpath 存在 [RedissonClient]（即引入了 unilibs-redis starter）时注册。
     */
    @Bean
    @ConditionalOnBean(RedissonClient::class)
    @ConditionalOnMissingBean
    fun uniWecomServiceBuilder(redissonClient: RedissonClient): UniWecomServiceBuilder {
        return UniWecomServiceBuilder(redissonClient)
    }

    /**
     * 企业微信服务
     */
    @Bean
    @ConditionalOnMissingBean
    fun uniWecomService(): IUniWecomService {
        val svc = UniWecomServiceImpl()
        // 通过 ApplicationContext 获取 WxCpService，避免直接依赖参数导致的循环依赖
        return svc
    }

    /**
     * 当没有提供真实 WxCpService Bean 时，注入一个简单的存根实现，避免上下文创建失败。
     */
    @Bean
    @ConditionalOnMissingBean(WxCpService::class)
    fun wxCpServiceStub(): WxCpService {
        return Proxy.newProxyInstance(
            WxCpService::class.java.classLoader,
            arrayOf(WxCpService::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "getAccessToken" -> "stub_access_token"
                else -> null
            }
        } as WxCpService
    }

    /**
     * 企业微信OAuth2服务
     */
    @Bean
    @ConditionalOnMissingBean
    fun wecomSaasOAuth2Service(): IWecomSaasOAuth2Service {
        return WecomSaasOAuth2ServiceImpl()
    }
}


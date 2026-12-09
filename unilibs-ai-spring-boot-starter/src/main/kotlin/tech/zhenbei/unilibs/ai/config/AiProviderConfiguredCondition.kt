package tech.zhenbei.unilibs.ai.config

import org.springframework.context.annotation.ConditionContext
import org.springframework.context.annotation.ConfigurationCondition
import org.springframework.core.type.AnnotatedTypeMetadata

import tech.zhenbei.unilibs.ai.client.AiChatClient

/**
 * 「已配置至少一个 provider」装配条件：注册真实门面 [AiChatClient] 的前提。
 *
 * <p>设计 §6.4：无任何 provider 配置时不注册门面 Bean——消费方 `ObjectProvider<AiChatClient>`
 * 可空注入，应用照常启动（消费方按自有配置键做功能开关的双开关联动依赖此语义）。
 * 判定直接扫描 Environment 属性名前缀，不做完整 properties 绑定（绑定失败留给
 * [tech.zhenbei.unilibs.ai.provider.AiProviderRegistry] 的 fail fast 校验）。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
class AiProviderConfiguredCondition : ConfigurationCondition {

    override fun getConfigurationPhase(): ConfigurationCondition.ConfigurationPhase =
        ConfigurationCondition.ConfigurationPhase.REGISTER_BEAN

    override fun matches(context: ConditionContext, metadata: AnnotatedTypeMetadata): Boolean {
        val env = context.environment as? org.springframework.core.env.ConfigurableEnvironment ?: return false
        if (env.getProperty("unilibs.ai.default-provider") != null) return true
        return env.propertySources.asSequence()
            .filterIsInstance<org.springframework.core.env.EnumerablePropertySource<*>>()
            .flatMap { source -> source.propertyNames.asSequence() }
            .any { name -> name.startsWith("unilibs.ai.providers") }
    }
}

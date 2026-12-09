package tech.zhenbei.unilibs.jooq.config

import org.jooq.RecordListener
import org.jooq.VisitListener
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.ObjectProvider
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.jooq.autoconfigure.DefaultConfigurationCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tech.zhenbei.unilibs.jooq.listener.AuditRecordListener
import tech.zhenbei.unilibs.jooq.listener.SoftDeleteVisitListener
import tech.zhenbei.unilibs.jooq.property.JooqProperties
import tech.zhenbei.unilibs.jooq.spi.JooqAuditUserProvider
import org.jooq.Configuration as JooqConfiguration

/**
 * 装配审计 [RecordListener] 与可选软删除 [VisitListener]。
 *
 * Listener 通过 [DefaultConfigurationCustomizer] 注册到 jOOQ [JooqConfiguration]：
 * 用 `cfg.set(listener)` 覆盖 listener 数组（varargs 单值自动包装）。
 * 本 customizer 与 [JooqSettingsConfiguration.uniJooqSettingsCustomizer] 并存 ——
 * Spring Boot 会按顺序调用所有 `DefaultConfigurationCustomizer` Bean，两者互不覆盖。
 *
 * `JooqAuditUserProvider` 用 [ObjectProvider] 注入：找不到时 listener 降级为只填时间戳。
 *
 * @author zhenbei.tech
 * @since 2026-07-03
 */
@Configuration
class JooqAuditConfiguration {

    companion object {
        private val log = LoggerFactory.getLogger(JooqAuditConfiguration::class.java)
    }

    /**
     * 审计 RecordListener。默认启用，可通过 `unilibs.jooq.audit.enabled=false` 关闭。
     */
    @Bean
    @ConditionalOnMissingBean(AuditRecordListener::class)
    @ConditionalOnProperty(
        prefix = "unilibs.jooq.audit",
        name = ["enabled"],
        havingValue = "true",
        matchIfMissing = true
    )
    fun uniJooqAuditRecordListener(
        props: JooqProperties,
        userProviders: ObjectProvider<JooqAuditUserProvider>
    ): AuditRecordListener {
        val provider = userProviders.ifAvailable
        if (provider == null) {
            log.warn(
                "未找到 JooqAuditUserProvider Bean，审计 listener 将只填充时间戳，不写入 *_by 列。" +
                        "请在应用侧提供一个实现 tech.zhenbei.unilibs.jooq.spi.JooqAuditUserProvider 的 Bean。"
            )
        }
        return AuditRecordListener(props, provider)
    }

    /**
     * 软删除 VisitListener。**默认关闭**（全局 SQL 改写风险高），
     * 通过 `unilibs.jooq.soft-delete.enabled=true` 显式开启。
     */
    @Bean
    @ConditionalOnMissingBean(SoftDeleteVisitListener::class)
    @ConditionalOnProperty(
        prefix = "unilibs.jooq.soft-delete",
        name = ["enabled"],
        havingValue = "true"
    )
    fun uniJooqSoftDeleteVisitListener(props: JooqProperties): SoftDeleteVisitListener {
        log.info(
            "软删除 VisitListener 已启用（全局 SQL 改写），列名: {}，排除表: {}",
            props.softDelete.columnName, props.softDelete.excludedTables
        )
        return SoftDeleteVisitListener(props)
    }

    /**
     * 把已注册的 RecordListener / VisitListener 接到 jOOQ Configuration。
     *
     * `cfg.set(RecordListener...)` / `cfg.set(VisitListener...)` 是 varargs 重载；
     * 传入单个 listener 时 Kotlin 自动包装为单元素数组，重载可正确解析（受目标类型约束）。
     */
    @Bean
    @ConditionalOnMissingBean(name = ["uniJooqListenerCustomizer"])
    fun uniJooqListenerCustomizer(
        recordListeners: ObjectProvider<AuditRecordListener>,
        visitListeners: ObjectProvider<SoftDeleteVisitListener>
    ): DefaultConfigurationCustomizer = DefaultConfigurationCustomizer { cfg: JooqConfiguration ->
        recordListeners.ifAvailable?.let { listener: RecordListener ->
            cfg.set(listener)
            log.info("AuditRecordListener 已注册到 Configuration")
        }
        visitListeners.ifAvailable?.let { listener: VisitListener ->
            cfg.set(listener)
            log.info("SoftDeleteVisitListener 已注册到 Configuration")
        }
    }
}

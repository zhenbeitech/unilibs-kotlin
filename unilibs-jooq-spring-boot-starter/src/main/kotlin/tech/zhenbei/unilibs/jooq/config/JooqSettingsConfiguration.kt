package tech.zhenbei.unilibs.jooq.config

import org.jooq.conf.ExecuteWithoutWhere
import org.jooq.conf.RenderNameCase
import org.jooq.conf.Settings
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.jooq.autoconfigure.DefaultConfigurationCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tech.zhenbei.unilibs.jooq.property.JooqProperties
import org.jooq.Configuration as JooqConfiguration

/**
 * 注册 jOOQ [Settings] 安全网，并通过 Spring Boot 官方扩展点 [DefaultConfigurationCustomizer]
 * 把它（连同 listener，见 [JooqAuditConfiguration]）注入到已建好的 `DefaultConfiguration`。
 *
 * 安全网（强制覆盖，应用不可关）：
 * - [ExecuteWithoutWhere.THROW] —— 无 WHERE 的 UPDATE/DELETE 直接抛异常，防止误全表操作。
 *   jOOQ 用两个字段分别控制：`executeUpdateWithoutWhere` 与 `executeDeleteWithoutWhere`。
 * - `attachRecords = true` —— 让 [org.jooq.Record] 持有 `DSLContext` 引用，`record.store()` 等可用。
 * - `updatablePrimaryKeys = true` —— 主键更新后 record 状态保持一致。
 * - [RenderNameCase.LOWER] —— 渲染标识符为小写。jOOQ 代码生成基于 LiquibaseDatabase（内存 H2），
 *   会把小写表名折叠成大写（`DSL.name("TENANT_SPACES")`）；若不强制小写，PostgreSQL 下带引号大写
 *   标识符严格区分大小写，与 Liquibase 创建的小写表对不上，报 `relation "X" does not exist`。
 *   强制 LOWER 后生成 `"tenant_spaces"`（PG）/ `` `tenant_spaces` ``（MySQL），两边均匹配小写 schema。
 *
 * @author zhenbei.tech
 * @since 2026-07-03
 */
@Configuration
class JooqSettingsConfiguration {

    companion object {
        private val log = LoggerFactory.getLogger(JooqSettingsConfiguration::class.java)
    }

    /**
     * 装配 jOOQ Settings。应用提供的 `unilibs.jooq.settings` 会被合并，
     * 但安全网相关字段强制以起步器的值覆盖。
     *
     * 应用可通过定义自己的 [Settings] Bean（`@ConditionalOnMissingBean` 会回退）完全接管。
     */
    @Bean
    @ConditionalOnMissingBean(Settings::class)
    fun uniJooqSettings(props: JooqProperties): Settings {
        val merged = props.settings
        // 强制安全网（覆盖应用可能错误关闭的值）
        merged.executeUpdateWithoutWhere = ExecuteWithoutWhere.THROW
        merged.executeDeleteWithoutWhere = ExecuteWithoutWhere.THROW
        merged.isAttachRecords = true
        merged.isUpdatablePrimaryKeys = true
        // 强制标识符小写：代码生成被 H2 折叠成大写，与 PG/MySQL 实际小写 schema 不匹配
        merged.setRenderNameCase(RenderNameCase.LOWER)
        log.info("unilibs jOOQ Settings 已装配：execute{Update,Delete}WithoutWhere=THROW, attachRecords=true, renderNameCase=LOWER")
        return merged
    }

    /**
     * 通过 Spring Boot 官方扩展点把 Settings 写入 Configuration。
     * lambda 参数是 jOOQ [JooqConfiguration]（DefaultConfiguration 实现之），
     * 用 `set(*arrayOf(settings))` 显式展开 varargs，避免 Kotlin 重载解析歧义。
     *
     * 审计/软删除 listener 的注册见 [JooqAuditConfiguration.uniJooqListenerCustomizer]。
     */
    @Bean
    @ConditionalOnMissingBean(DefaultConfigurationCustomizer::class)
    fun uniJooqSettingsCustomizer(settings: Settings): DefaultConfigurationCustomizer =
        DefaultConfigurationCustomizer { cfg: JooqConfiguration ->
            cfg.set(settings)
        }
}

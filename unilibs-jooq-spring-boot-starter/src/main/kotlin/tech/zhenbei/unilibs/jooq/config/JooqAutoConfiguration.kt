package tech.zhenbei.unilibs.jooq.config

import org.jooq.DSLContext
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Import
import tech.zhenbei.unilibs.jooq.property.JooqProperties

/**
 * jOOQ 起步器自动配置入口（thin gateway 模式，参考 unilibs-redis）。
 *
 * 仅承载类级激活条件，把具体 bean 定义拆到两个被 `@Import` 的兄弟配置类：
 * - [JooqSettingsConfiguration] —— jOOQ [org.jooq.Settings] 安全网（防无 WHERE 全表更新/删除）。
 * - [JooqAuditConfiguration] —— 审计 [org.jooq.RecordListener] + 软删除 [org.jooq.VisitListener]。
 *
 * `afterName` 确保在 Spring Boot 自己的 `JooqAutoConfiguration` 建好 `DefaultConfiguration`/`DSLContext`
 * 之后才做增强（注册 [org.springframework.boot.jooq.DefaultConfigurationCustomizer]）。
 *
 * @author zhenbei.tech
 * @since 2026-07-03
 */
@AutoConfiguration(afterName = ["org.springframework.boot.jooq.autoconfigure.JooqAutoConfiguration"])
@ConditionalOnClass(DSLContext::class)
@ConditionalOnBean(DSLContext::class)
@EnableConfigurationProperties(JooqProperties::class)
@Import(JooqSettingsConfiguration::class, JooqAuditConfiguration::class)
class JooqAutoConfiguration

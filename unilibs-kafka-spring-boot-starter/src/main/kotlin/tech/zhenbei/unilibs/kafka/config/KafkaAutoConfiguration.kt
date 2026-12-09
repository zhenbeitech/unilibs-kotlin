package tech.zhenbei.unilibs.kafka.config

import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.kafka.core.KafkaTemplate
import tech.zhenbei.unilibs.kafka.util.KafkaSender
import tech.zhenbei.unilibs.kafka.util.KafkaSenderSync

/**
 * Unilibs Kafka 自动配置
 *
 * 说明：
 * - 基于 Spring Boot 官方 Kafka Starter
 * - 复用官方提供的 KafkaTemplate 和所有配置
 * - 只提供增强功能：简化的工具类封装
 *
 * 架构设计：
 * - 完全依赖 Spring Boot 原生配置: spring.kafka.*
 * - 无额外的扩展配置项，保持简洁
 * - 通过 @ConditionalOnClass 自动检测 Kafka 环境
 * 
 * SASL 认证配置示例：
 * ```yaml
 * spring:
 *   kafka:
 *     properties:
 *       security.protocol: SASL_PLAINTEXT
 *       sasl.mechanism: PLAIN
 *       sasl.jaas.config: org.apache.kafka.common.security.plain.PlainLoginModule required username="user" password="pass";
 * ```
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@AutoConfiguration
@ConditionalOnClass(KafkaTemplate::class)
class KafkaAutoConfiguration {

    companion object {
        private val log = LoggerFactory.getLogger(KafkaAutoConfiguration::class.java)
    }

    /**
     * Kafka 发送工具类（异步）
     * 提供简化的消息发送 API
     */
    @Bean
    @ConditionalOnMissingBean
    fun kafkaSender(kafkaTemplate: KafkaTemplate<String, Any>): KafkaSender {
        log.debug("注册 KafkaSender Bean")
        return KafkaSender(kafkaTemplate)
    }

    /**
     * Kafka 发送工具类（同步）
     * 提供简化的同步消息发送 API
     */
    @Bean
    @ConditionalOnMissingBean
    fun kafkaSenderSync(kafkaTemplate: KafkaTemplate<String, Any>): KafkaSenderSync {
        log.debug("注册 KafkaSenderSync Bean")
        return KafkaSenderSync(kafkaTemplate)
    }
}

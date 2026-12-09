package tech.zhenbei.unilibs.mqtt.config

import jakarta.annotation.PostConstruct
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.integration.annotation.IntegrationComponentScan
import org.springframework.integration.config.EnableIntegration
import org.springframework.integration.mqtt.core.DefaultMqttPahoClientFactory
import org.springframework.integration.mqtt.core.MqttPahoClientFactory
import tech.zhenbei.unilibs.mqtt.property.MqttClientProperties
import tech.zhenbei.unilibs.mqtt.property.MqttServerProperties

/**
 * MQTT 配置类
 *
 * Mqtt 协议框架中没有"客户端"和"服务端"概念，只有 Broker 和 Client。所有接入 Broker 的组件都是 Client。如果使用本组件，那么包含本组件的应用即为 Client。
 *
 * Mqtt 中的 Inbound 和 Outbound 均为 Client 中的概念，对应 Client 的数据 "输入"和 "输出"
 * · Inbound：入站，对应的是接受某个被订阅主题的数据，即 Subscribe
 * · Outbound：出站，对应的是向某个主题发送数据，即 Publish
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@AutoConfiguration
@ConditionalOnProperty(value = ["spring.mqtt.server.enabled"], havingValue = "true")
@EnableConfigurationProperties(MqttServerProperties::class, MqttClientProperties::class)
@EnableIntegration
@IntegrationComponentScan
@ComponentScan(basePackages = ["tech.zhenbei.unilibs.mqtt"])
class MqttAutoConfiguration(
    private val mqttServerProperties: MqttServerProperties,
    private val mqttClientProperties: MqttClientProperties
) {

    companion object {
        private val log = LoggerFactory.getLogger(MqttAutoConfiguration::class.java)
    }

    @PostConstruct
    fun postConstruct() {
        log.debug("[Unilibs] |- SDK [Message Mqtt] Auto Configure.")
    }

    fun getMqttConnectOptions(): MqttConnectOptions {
        val serverURIs = mqttServerProperties.serverURIs
        val username = mqttServerProperties.username
        val password = mqttServerProperties.password.toCharArray()

        val cleanSession = mqttServerProperties.cleanSession
        val keepAliveInterval = mqttServerProperties.keepAliveInterval
        val automaticReconnect = mqttServerProperties.automaticReconnect
        val connectionTimeout = mqttServerProperties.mqttConnectionTimeout

        // 配置 MQTT 连接参数
        val mqttConnectOptions = MqttConnectOptions()
        mqttConnectOptions.userName = username
        mqttConnectOptions.password = password
        mqttConnectOptions.serverURIs = serverURIs

        // 清除会话
        mqttConnectOptions.isCleanSession = cleanSession
        // 设置超时时间
        mqttConnectOptions.connectionTimeout = connectionTimeout
        // 设置会话心跳时间
        mqttConnectOptions.keepAliveInterval = keepAliveInterval
        // 是否自动重联
        mqttConnectOptions.isAutomaticReconnect = automaticReconnect

        return mqttConnectOptions
    }

    /**
     * 创建 MQTT 客户端
     */
    @Bean
    fun mqttClientFactory(): MqttPahoClientFactory {
        val factory = DefaultMqttPahoClientFactory()
        factory.connectionOptions = getMqttConnectOptions()
        return factory
    }
}

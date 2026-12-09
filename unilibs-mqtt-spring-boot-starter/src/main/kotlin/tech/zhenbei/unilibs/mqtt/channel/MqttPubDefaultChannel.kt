package tech.zhenbei.unilibs.mqtt.channel

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.integration.annotation.ServiceActivator
import org.springframework.integration.channel.DirectChannel
import org.springframework.integration.mqtt.core.MqttPahoClientFactory
import org.springframework.integration.mqtt.outbound.MqttPahoMessageHandler
import org.springframework.integration.mqtt.support.DefaultPahoMessageConverter
import org.springframework.messaging.MessageChannel
import org.springframework.messaging.MessageHandler
import org.springframework.stereotype.Component
import java.time.Instant

/**
 * 发送消息的通道
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Component
@ConditionalOnProperty(value = ["spring.mqtt.server.enabled"], havingValue = "true")
class MqttPubDefaultChannel {

    /**
     * 创建推送消息通道
     */
    @Bean
    fun mqttPublishDirectChannel(): MessageChannel {
        return DirectChannel()
    }

    /**
     * 发送消息
     *
     * @param mqttClientFactory MQTT 客户端
     * @return MessageHandler
     */
    @Bean
    @ServiceActivator(inputChannel = "pubDefaultChannel")
    fun mqttOutbound(mqttClientFactory: MqttPahoClientFactory): MessageHandler {
        // 连接 clientId 保证唯一
        val outClientId = "mqtt-publish-${Instant.now().toEpochMilli()}"

        val messageHandler = MqttPahoMessageHandler(outClientId, mqttClientFactory)

        // 如果设置成 true，即异步，发送消息时将不会阻塞。
        messageHandler.setAsync(true)
        // 设置默认的 topic
        // messageHandler.defaultTopic = "defaultTopic"
        // 设置默认 QoS
        // TODO: 不生效
        messageHandler.setDefaultQos(1)

        // Paho消息转换器
        val defaultPahoMessageConverter = DefaultPahoMessageConverter()

        // 发送默认按字节类型发送消息
        // defaultPahoMessageConverter.isPayloadAsBytes = true
        messageHandler.setConverter(defaultPahoMessageConverter)

        return messageHandler
    }
}

package tech.zhenbei.unilibs.mqtt.publisher

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.integration.annotation.MessagingGateway
import org.springframework.integration.mqtt.support.MqttHeaders
import org.springframework.messaging.handler.annotation.Header
import org.springframework.stereotype.Component

/**
 * MqttMsgPublisher
 * 向 MQTT 服务器推送消息
 * MqttGateway 消息推送接口类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Component
@ConditionalOnProperty(value = ["spring.mqtt.server.enabled"], havingValue = "true")
@MessagingGateway(defaultRequestChannel = "pubDefaultChannel")
interface IMqttGateway {

    /**
     * 定义重载方法，用于消息发送
     *
     * @param payload payload
     */
    fun sendToMqtt(payload: String)

    /**
     * 指定topic进行消息发送
     *
     * @param topic   topic
     * @param payload payload
     */
    fun sendToMqtt(@Header(MqttHeaders.TOPIC) topic: String, payload: String)

    /**
     * 指定topic进行消息发送
     *
     * @param topic   topic
     * @param qos     qos
     * @param payload payload
     */
    fun sendToMqtt(@Header(MqttHeaders.TOPIC) topic: String, @Header(MqttHeaders.QOS) qos: Int, payload: String)

    /**
     * 指定 topic 和消息保留时间进行消息发送
     *
     * @param topic                 topic
     * @param qos                   qos
     * @param messageExpiryInterval messageExpiryInterval
     * @param payload               payload
     */
    fun sendToMqtt(
        @Header(MqttHeaders.TOPIC) topic: String,
        @Header(MqttHeaders.QOS) qos: Int,
        @Header(MqttHeaders.MESSAGE_EXPIRY_INTERVAL) messageExpiryInterval: Int,
        payload: String
    )

    /**
     * 指定 topic 进行消息发送
     *
     * @param topic   topic
     * @param qos     qos
     * @param payload payload
     */
    fun sendToMqtt(@Header(MqttHeaders.TOPIC) topic: String, @Header(MqttHeaders.QOS) qos: Int, payload: ByteArray)
}

package tech.zhenbei.unilibs.mqtt.util

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.MqttCallback
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

/**
 * 常规 MQTT 回调函数
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Component
class UniMqttCallback : MqttCallback {

    companion object {
        private val log = LoggerFactory.getLogger(UniMqttCallback::class.java)
    }

    /**
     * MQTT 断开连接会执行此方法
     */
    override fun connectionLost(throwable: Throwable?) {
        log.info("断开了MQTT连接：{}", throwable?.message)
        log.error(throwable?.message, throwable)
    }

    /**
     * publish 发布成功后会执行到这里
     */
    override fun deliveryComplete(token: IMqttDeliveryToken?) {
        log.info("发布消息成功")
    }

    /**
     * subscribe 订阅后得到的消息会执行到这里
     */
    @Throws(Exception::class)
    override fun messageArrived(topic: String?, message: MqttMessage?) {
        // TODO: 此处可以将订阅得到的消息进行业务处理、数据存储
        log.info("收到来自 {} 的消息：{}", topic, message?.payload?.let { String(it) })
    }
}
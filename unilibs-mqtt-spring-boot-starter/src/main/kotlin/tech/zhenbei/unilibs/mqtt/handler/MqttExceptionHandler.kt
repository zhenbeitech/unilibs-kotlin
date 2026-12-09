package tech.zhenbei.unilibs.mqtt.handler

import org.eclipse.paho.client.mqttv3.MqttException
import org.slf4j.LoggerFactory
import org.springframework.web.bind.annotation.ControllerAdvice
import org.springframework.web.bind.annotation.ExceptionHandler

/**
 * MqttExceptionHandler
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@ControllerAdvice
class MqttExceptionHandler {

    companion object {
        private val log = LoggerFactory.getLogger(MqttExceptionHandler::class.java)
    }

    @ExceptionHandler(MqttException::class)
    fun handleMqttException(ex: MqttException) {
        log.error("MQTT连接异常：{}", ex.message)
        // 发送邮件/短信告警
    }
}
package tech.zhenbei.unilibs.mqtt.property

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * MqttClientProperties
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@ConfigurationProperties(prefix = "spring.mqtt.client")
data class MqttClientProperties(
    var serverURI: String = "",
    var username: String = "",
    var password: String = ""
)
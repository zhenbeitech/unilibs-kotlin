package tech.zhenbei.unilibs.mqtt.property

import org.springframework.boot.context.properties.ConfigurationProperties
import java.util.*

/**
 * MqttServerProperties
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@ConfigurationProperties(prefix = "spring.mqtt.server")
data class MqttServerProperties(

    var serverURIs: Array<String> = arrayOf("tcp://localhost:1883"),

    var username: String = "",

    var password: String = "",

    /**
     * 客户端ID
     */
    var clientId: String = (100000 + Random().nextInt(900000)).toString(),

    /**
     * 通信质量，详见 MQTT 协议
     * 默认为 0
     */
    var qos: Int = 0,

    /**
     * 设置是否清空 session
     * 默认为 true
     * 这里如果设置为 false 表示服务器会保留客户端的连接记录
     */
    var cleanSession: Boolean = true,

    /**
     * 是否自动重联，默认为开启自动重联
     */
    var automaticReconnect: Boolean = true,

    /**
     * 连接超时,默认为 30 秒
     */
    var mqttConnectionTimeout: Int = 30,

    /**
     * 心跳时间,默认为5分钟
     *
     * 设置会话心跳时间 单位为秒 服务器会每隔 keepAliveInterval 秒的时间向客户端发送心跳判断客户端是否在线
     */
    var keepAliveInterval: Int = 60,

    /**
     * 恢复间隔
     */
    var mqttRecoveryInterval: Int = 10,

    /**
     * MaxInflight 指标用来控制该数量，以避免网络拥塞
     * 最大传输中数，默认值 10，qos!=0 时生效
     * 表示允许同时在传输中的最大消息数量。
     * MQTT 协议规定，在未收到 ACK 确认之前，客户端只能同时传输一定数量的消息。
     */
    var maxInflight: Int = 100
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as MqttServerProperties

        if (!serverURIs.contentEquals(other.serverURIs)) return false
        if (username != other.username) return false
        if (password != other.password) return false
        if (clientId != other.clientId) return false
        if (qos != other.qos) return false
        if (cleanSession != other.cleanSession) return false
        if (automaticReconnect != other.automaticReconnect) return false
        if (mqttConnectionTimeout != other.mqttConnectionTimeout) return false
        if (keepAliveInterval != other.keepAliveInterval) return false
        if (mqttRecoveryInterval != other.mqttRecoveryInterval) return false
        if (maxInflight != other.maxInflight) return false

        return true
    }

    override fun hashCode(): Int {
        var result = serverURIs.contentHashCode()
        result = 31 * result + username.hashCode()
        result = 31 * result + password.hashCode()
        result = 31 * result + clientId.hashCode()
        result = 31 * result + qos
        result = 31 * result + cleanSession.hashCode()
        result = 31 * result + automaticReconnect.hashCode()
        result = 31 * result + mqttConnectionTimeout
        result = 31 * result + keepAliveInterval
        result = 31 * result + mqttRecoveryInterval
        result = 31 * result + maxInflight
        return result
    }
}

package tech.zhenbei.unilibs.mqtt.util

import org.eclipse.paho.client.mqttv3.*
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import kotlin.random.Random

/**
 * MQTT 工具类操作测试类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Component
class UniMqttClientDebugger {

    companion object {
        private val log = LoggerFactory.getLogger(UniMqttClientDebugger::class.java)

        /**
         * main 函数自己测试用
         */
        @JvmStatic
        fun main(args: Array<String>) {
            val uniMqttClient = UniMqttClientDebugger()
            try {
                uniMqttClient.setMqttClient("admin", "public", UniMqttCallback())
                uniMqttClient.sub("com/iot/init")
                uniMqttClient.pub("com/iot/init", "Mr.Qu${Random.nextInt(100000000)}")
            } catch (e: MqttException) {
                log.error("MQTT操作失败", e)
            }
        }
    }

    private val clientId = "DC${Random.nextInt(100000000)}"
    private var host = "tcp://localhost:1883" // mqtt 服务器的地址和端口号
    private lateinit var mqttClient: MqttClient

    /**
     * 客户端 connect 连接 mqtt 服务器
     *
     * @param userName     用户名
     * @param passWord     密码
     * @param mqttCallback 回调函数
     */
    @Throws(MqttException::class)
    fun setMqttClient(userName: String, passWord: String, mqttCallback: MqttCallback?) {
        val options = mqttConnectOptions(userName, passWord)

        mqttClient.setCallback(mqttCallback ?: UniMqttCallback())
        mqttClient.connect(options)
    }

    /**
     * MQTT 连接参数设置
     */
    @Throws(MqttException::class)
    private fun mqttConnectOptions(userName: String, passWord: String): MqttConnectOptions {
        mqttClient = MqttClient(host, clientId, MemoryPersistence())

        val options = MqttConnectOptions()
        options.userName = userName
        options.password = passWord.toCharArray()
        options.connectionTimeout = 10    // 默认：30
        options.isAutomaticReconnect = true // 默认：false
        options.isCleanSession = false      // 默认：true
        // options.keepAliveInterval = 20 //默认：60

        return options
    }

    /**
     * 关闭 MQTT 连接
     */
    @Throws(MqttException::class)
    fun close() {
        mqttClient.close()
        mqttClient.disconnect()
    }

    /**
     * 向某个主题发布消息 默认qos：1
     *
     * @param topic 发布的主题
     * @param msg   发布的消息
     */
    @Throws(MqttException::class)
    fun pub(topic: String, msg: String) {
        val mqttMessage = MqttMessage()
        mqttMessage.payload = msg.toByteArray()
        val mqttTopic = mqttClient.getTopic(topic)

        val token = mqttTopic.publish(mqttMessage)
        token.waitForCompletion()
    }

    /**
     * 向某个主题发布消息
     *
     * @param topic 发布的主题
     * @param msg   发布的消息
     * @param qos   消息质量 Qos：0、1、2
     */
    @Throws(MqttException::class)
    fun pub(topic: String, msg: String, qos: Int) {
        val mqttMessage = MqttMessage()
        mqttMessage.qos = qos
        mqttMessage.payload = msg.toByteArray()
        val mqttTopic = mqttClient.getTopic(topic)

        val token = mqttTopic.publish(mqttMessage)
        token.waitForCompletion()
    }

    /**
     * 订阅某一个主题，此方法默认的的Qos等级为：1
     *
     * @param topic 主题
     */
    @Throws(MqttException::class)
    fun sub(topic: String) {
        mqttClient.subscribe(topic)
    }

    /**
     * 订阅某一个主题，可携带Qos
     *
     * @param topic 所要订阅的主题
     * @param qos   消息质量：0、1、2
     */
    @Throws(MqttException::class)
    fun sub(topic: String, qos: Int) {
        mqttClient.subscribe(topic, qos)
    }
}
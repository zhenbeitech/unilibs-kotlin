package tech.zhenbei.unilibs.kafka.util

import org.slf4j.LoggerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.support.SendResult
import tech.zhenbei.unilibs.common.util.json.JacksonUtils
import tech.zhenbei.unilibs.common.util.string.StringUtils
import java.util.concurrent.CompletableFuture

/**
 * KafkaSender
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class KafkaSender(val kafkaTemplate: KafkaTemplate<String, Any>) {

    companion object {
        private val log = LoggerFactory.getLogger(KafkaSender::class.java)
    }

    fun sendMsgToTopic(topic: String, data: Any, isJson: Boolean): CompletableFuture<SendResult<String, Any>> {
        return sendMsgToTopic(topic, null, data, isJson)
    }

    /**
     * 发送消息
     *
     * @param topic  topic
     * @param key    key
     * @param data   data
     * @param isJson isJson
     * @return result
     */
    fun sendMsgToTopic(
        topic: String,
        key: String?,
        data: Any,
        isJson: Boolean
    ): CompletableFuture<SendResult<String, Any>> {
        val actualKey = if (StringUtils.isEmpty(key)) {
            data.hashCode().toString()
        } else {
            key!!
        }

        return if (isJson) {
            log.info("sendMsgToTopic JSON - Topic = {} message = {}", topic, JacksonUtils.convertJsonStr(data))
            kafkaTemplate.send(topic, actualKey, JacksonUtils.convertJsonStr(data))
        } else {
            log.info("sendMsgToTopic Topic = {} message = {}", topic, data.toString())
            kafkaTemplate.send(topic, actualKey, data)
        }
    }

    fun sendMsgToTopicPartition(
        topic: String,
        partition: Int,
        data: Any,
        isJson: Boolean
    ): CompletableFuture<SendResult<String, Any>> {
        return sendMsgToTopicPartition(topic, partition, null, data, isJson)
    }

    /**
     * 发送消息到指定分区
     *
     * @param topic     topic
     * @param partition 分区
     * @param key       key
     * @param data      data
     * @param isJson    json
     * @return result
     */
    fun sendMsgToTopicPartition(
        topic: String,
        partition: Int,
        key: String?,
        data: Any,
        isJson: Boolean
    ): CompletableFuture<SendResult<String, Any>> {
        val actualKey = if (StringUtils.isEmpty(key)) {
            data.hashCode().toString()
        } else {
            key!!
        }

        return if (isJson) {
            log.info("sendMsgToTopicPartition JSON topic = {}  message = {}", topic, JacksonUtils.convertJsonStr(data))
            kafkaTemplate.send(topic, partition, actualKey, JacksonUtils.convertJsonStr(data))
        } else {
            log.info("sendMsgToTopicPartition topic = {}  message = {}", topic, data.toString())
            kafkaTemplate.send(topic, partition, actualKey, data.toString())
        }
    }
}

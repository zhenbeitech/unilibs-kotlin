package tech.zhenbei.unilibs.kafka.util

import org.slf4j.LoggerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.support.SendResult
import tech.zhenbei.unilibs.common.exception.UniBusinessException
import tech.zhenbei.unilibs.common.util.string.StringUtils
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.function.Consumer

/**
 * KafkaSenderSync
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class KafkaSenderSync(val kafkaTemplate: KafkaTemplate<String, Any>) {

    companion object {
        private val log = LoggerFactory.getLogger(KafkaSenderSync::class.java)
    }

    fun sendMsgToTopic(topic: String, data: Any, isJson: Boolean) {
        sendMsgToTopic(topic, null, data, isJson)
    }

    fun sendMsgToTopic(topic: String, key: String?, data: Any, isJson: Boolean) {
        sendMsgToTopic(topic, key, data, isJson, null, null)
    }

    fun sendMsgToTopicCallback(
        topic: String,
        data: Any,
        isJson: Boolean,
        sucBack: Consumer<SendResult<String, Any>>?,
        failBack: Consumer<Throwable>?
    ) {
        sendMsgToTopic(topic, null, data, isJson, sucBack, failBack)
    }

    fun sendMsgToTopicCallback(
        topic: String,
        key: String?,
        data: Any,
        isJson: Boolean,
        sucBack: Consumer<SendResult<String, Any>>?,
        failBack: Consumer<Throwable>?
    ) {
        sendMsgToTopic(topic, key, data, isJson, sucBack, failBack)
    }

    fun sendMsgToTopic(
        topic: String,
        key: String?,
        data: Any,
        isJson: Boolean,
        sucBack: Consumer<SendResult<String, Any>>?,
        failBack: Consumer<Throwable>?
    ) {
        val actualKey = if (StringUtils.isEmpty(key)) {
            data.hashCode().toString()
        } else {
            key!!
        }

        // 注意：原Java代码中这部分被注释了，这里同样注释掉
        // val future = if (isJson) {
        //     log.info("topic$topic  message = ${JacksonUtils.convertJsonStr(data)}")
        //     kafkaTemplate.send(topic, actualKey, JacksonUtils.convertJsonStr(data))
        // } else {
        //     log.info("topic$topic  message = ${data}")
        //     kafkaTemplate.send(topic, actualKey, data)
        // }

        // kafkaCallback(future, sucBack, failBack)
    }

    fun sendMsgToTopicPartition(topic: String, partition: Int, data: Any, isJson: Boolean) {
        sendMsgToTopicPartition(topic, partition, null, data, isJson)
    }

    fun sendMsgToTopicPartition(topic: String, partition: Int, key: String?, data: Any, isJson: Boolean) {
        sendMsgToTopicPartition(topic, partition, key, data, isJson, null, null)
    }

    fun sendMsgToTopicPartition(
        topic: String,
        partition: Int,
        key: String?,
        data: Any,
        isJson: Boolean,
        sucBack: Consumer<SendResult<String, Any>>?,
        failBack: Consumer<Throwable>?
    ) {
        val actualKey = if (StringUtils.isEmpty(key)) {
            data.hashCode().toString()
        } else {
            key!!
        }

        // 注意：原Java代码中这部分被注释了，这里同样注释掉
        // val future = if (isJson) {
        //     log.info("topic$topic  message = ${JacksonUtils.convertJsonStr(data)}")
        //     kafkaTemplate.send(topic, partition, actualKey, JacksonUtils.convertJsonStr(data))
        // } else {
        //     log.info("topic$topic  message = ${data}")
        //     kafkaTemplate.send(topic, partition, actualKey, data.toString())
        // }

        // kafkaCallback(future, sucBack, failBack)
    }

    private fun kafkaCallback(
        future: CompletableFuture<SendResult<String, Any>>,
        sucBack: Consumer<SendResult<String, Any>>?,
        failBack: Consumer<Throwable>?
    ) {
        if (sucBack == null && failBack == null) {
            try {
                future.get()
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                throw UniBusinessException("kafka消息发送失败")
            } catch (e: ExecutionException) {
                throw UniBusinessException("kafka消息发送失败")
            }
        } else {
            sucBack?.let { future.thenAccept(it) }
            failBack?.let {
                future.exceptionally { throwable ->
                    it.accept(throwable)
                    null
                }
            }
        }
    }
}

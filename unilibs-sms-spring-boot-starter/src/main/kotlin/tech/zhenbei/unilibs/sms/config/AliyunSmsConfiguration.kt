package tech.zhenbei.unilibs.sms.config

import com.aliyun.dysmsapi20170525.Client
import com.aliyun.teaopenapi.models.Config
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import tech.zhenbei.unilibs.common.util.bean.BeanUtils
import tech.zhenbei.unilibs.sms.domain.SmsAliyunConfig
import tech.zhenbei.unilibs.sms.property.SmsProperties

/**
 * AliyunSmsConfiguration
 */
@EnableConfigurationProperties(SmsProperties::class)
class AliyunSmsConfiguration(
    private val smsProperties: SmsProperties
) {

    companion object {
        private val log = LoggerFactory.getLogger(AliyunSmsConfiguration::class.java)
    }

    @Bean(name = ["aliyunSmsClient"])
    @ConditionalOnMissingBean
    fun aliyunSmsClient(): Client? {
        return try {
            createClient(smsProperties.accessKey, smsProperties.secretKey)
        } catch (exception: Exception) {
            log.error("Create Aliyun SMS client error", exception)
            null
        }
    }

    @Bean(name = ["aliyunSmsConfig"])
    @ConditionalOnMissingBean
    fun aliyunSmsConfig(): SmsAliyunConfig {
        val config = SmsAliyunConfig()
        BeanUtils.copyProperties(this.smsProperties, config)
        return config
    }

    @Throws(Exception::class)
    fun createClient(accessKeyId: String?, accessKeySecret: String?): Client {
        val cfg = Config()
            .setAccessKeyId(accessKeyId)
            .setAccessKeySecret(accessKeySecret)

        cfg.endpoint = "dysmsapi.aliyuncs.com"
        return Client(cfg)
    }
}

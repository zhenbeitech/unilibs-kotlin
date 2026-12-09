package tech.zhenbei.unilibs.sms.config

import com.aliyun.dysmsapi20170525.Client
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import tech.zhenbei.unilibs.sms.domain.SmsAliyunConfig
import tech.zhenbei.unilibs.sms.service.AliyunSmsService

/**
 * UniSmsAutoConfiguration
 */
@AutoConfiguration
@Import(AliyunSmsConfiguration::class)
class UniSmsAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    fun aliyunSmsService(aliyunSmsClient: Client, aliyunSmsConfig: SmsAliyunConfig): AliyunSmsService {
        return AliyunSmsService(aliyunSmsClient, aliyunSmsConfig)
    }
}

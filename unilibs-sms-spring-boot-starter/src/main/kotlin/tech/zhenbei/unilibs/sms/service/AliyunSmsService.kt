package tech.zhenbei.unilibs.sms.service

import com.aliyun.dysmsapi20170525.Client
import com.aliyun.dysmsapi20170525.models.SendSmsRequest
import com.aliyun.tea.TeaException
import com.aliyun.teautil.models.RuntimeOptions
import org.slf4j.LoggerFactory
import tech.zhenbei.unilibs.sms.domain.SmsAliyunConfig

/**
 * AliyunSmsService
 *
 * 阿里云短信发送服务
 */
class AliyunSmsService(
    private val smsClient: Client,
    val aliyunSmsConfig: SmsAliyunConfig
) {

    companion object {
        private val log = LoggerFactory.getLogger(AliyunSmsService::class.java)
    }

    fun sendMsg(request: SendSmsRequest) {
        try {
            smsClient.sendSmsWithOptions(request, RuntimeOptions())
        } catch (error: TeaException) {
            com.aliyun.teautil.Common.assertAsString(error.message)
        } catch (e: Exception) {
            log.error("AliyunSmsService.sendMsg error: {}", e.message)
        }
    }
}

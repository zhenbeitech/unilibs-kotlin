package tech.zhenbei.unilibs.sms.domain

/**
 * SmsAliyunConfig
 *
 * 阿里云短信配置参数
 */
data class SmsAliyunConfig(
    var aliSmsSend: Boolean? = false,
    var codeLength: Int? = 4,
    var mock: Boolean? = false,
    // 过期时间（单位秒）
    var expire: Int? = 300,
    var signName: String? = null,
    var templateCode: String? = null,
)
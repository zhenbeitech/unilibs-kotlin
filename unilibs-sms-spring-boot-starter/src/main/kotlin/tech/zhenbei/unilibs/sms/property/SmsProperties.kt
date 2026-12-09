package tech.zhenbei.unilibs.sms.property

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * SmsProperties
 *
 * 绑定应用配置中的短信相关属性
 */
@ConfigurationProperties(prefix = "unilibs.sms")
class SmsProperties {

    @Value(value = "\${unilibs.sms.param.sms-send:false}")
    var aliSmsSend: Boolean? = false

    @Value(value = "\${unilibs.sms.length:4}")
    var codeLength: Int? = 4

    @Value(value = "\${unilibs.sms.mock:false}")
    var mock: Boolean? = false

    // 过期时间（单位秒）
    @Value(value = "\${unilibs.sms.expire:300}")
    var expire: Int? = 300

    @Value(value = "\${unilibs.sms.template.sign-name}")
    var signName: String? = null

    @Value(value = "\${unilibs.sms.template.template-code}")
    var templateCode: String? = null

    @Value(value = "\${unilibs.sms.aliyun.access-key}")
    var accessKey: String? = null

    @Value(value = "\${unilibs.sms.aliyun.secret-key}")
    var secretKey: String? = null
}
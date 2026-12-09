package tech.zhenbei.unilibs.sms

import org.springframework.context.annotation.Import
import tech.zhenbei.unilibs.sms.config.UniSmsAutoConfiguration

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Import(UniSmsAutoConfiguration::class)
annotation class EnableUniSms

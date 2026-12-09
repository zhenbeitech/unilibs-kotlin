package tech.zhenbei.unilibs.wechat.config

import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication
import org.springframework.context.annotation.Bean
import tech.zhenbei.unilibs.wechat.service.IUniWechatWeappService
import tech.zhenbei.unilibs.wechat.service.IUniWechatWempService
import tech.zhenbei.unilibs.wechat.service.IUniWechatpayService
import tech.zhenbei.unilibs.wechat.service.impl.UniWechatWeappServiceImpl
import tech.zhenbei.unilibs.wechat.service.impl.UniWechatWempServiceImpl
import tech.zhenbei.unilibs.wechat.service.impl.UniWechatpayServiceImpl

/**
 * 微信自动配置类
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
@AutoConfiguration
@ConditionalOnWebApplication
class WechatAutoConfiguration {

    /**
     * 微信公众号服务
     */
    @Bean
    @ConditionalOnMissingBean
    fun uniWechatWempService(): IUniWechatWempService {
        return UniWechatWempServiceImpl()
    }

    /**
     * 微信小程序服务
     */
    @Bean
    @ConditionalOnMissingBean
    fun uniWechatWeappService(): IUniWechatWeappService {
        return UniWechatWeappServiceImpl()
    }

    /**
     * 微信支付服务
     */
    @Bean
    @ConditionalOnMissingBean
    fun uniWechatpayService(): IUniWechatpayService {
        return UniWechatpayServiceImpl()
    }
}

package tech.zhenbei.unilibs.wechat

import cn.binarywang.wx.miniapp.api.WxMaService
import com.github.binarywang.wxpay.service.WxPayService
import me.chanjar.weixin.mp.api.WxMpService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.runner.WebApplicationContextRunner
import tech.zhenbei.unilibs.wechat.config.WechatAutoConfiguration
import tech.zhenbei.unilibs.wechat.service.IUniWechatWeappService
import tech.zhenbei.unilibs.wechat.service.IUniWechatWempService
import tech.zhenbei.unilibs.wechat.service.IUniWechatpayService

/**
 * WeChat 模块测试
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
class WechatModuleTest {

    private val contextRunner = WebApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(WechatAutoConfiguration::class.java))

    @Test
    fun `should create wechat service beans`() {
        contextRunner.run { context ->
            assertThat(context).hasSingleBean(IUniWechatWempService::class.java)
            assertThat(context).hasSingleBean(IUniWechatWeappService::class.java)
            assertThat(context).hasSingleBean(IUniWechatpayService::class.java)
        }
    }

    @Test
    fun `should wemp service work with sdk implementation`() {
        contextRunner.run { context ->
            val wempService = context.getBean(IUniWechatWempService::class.java)

            // 验证服务实例存在且继承了 WxMpService
            assertThat(wempService).isNotNull()
            assertThat(wempService as WxMpService).isNotNull()

            // 验证服务的基本方法可用（不调用真实API）
            assertThat(wempService.userService).isNotNull()
            assertThat(wempService.menuService).isNotNull()
            assertThat(wempService.templateMsgService).isNotNull()
        }
    }

    @Test
    fun `should weapp service work with stub implementation`() {
        contextRunner.run { context ->
            val weappService = context.getBean(IUniWechatWeappService::class.java)

            // 验证服务实例存在且继承了 WxMaService
            assertThat(weappService).isNotNull()
            assertThat(weappService as WxMaService).isNotNull()

            // 验证服务的基本方法可用（不调用真实API）
            assertThat(weappService.userService).isNotNull()
            assertThat(weappService.qrcodeService).isNotNull()
            assertThat(weappService.msgService).isNotNull()
        }
    }

    @Test
    fun `should wechatpay service work with sdk implementation`() {
        contextRunner.run { context ->
            val wechatpayService = context.getBean(IUniWechatpayService::class.java)

            // 验证服务实例存在且继承了 WxPayService
            assertThat(wechatpayService).isNotNull()
            assertThat(wechatpayService as WxPayService).isNotNull()

            // 验证服务的基本方法可用（不调用真实API）
            assertThat(wechatpayService.config).isNull() // 配置未设置时为null
        }
    }
}

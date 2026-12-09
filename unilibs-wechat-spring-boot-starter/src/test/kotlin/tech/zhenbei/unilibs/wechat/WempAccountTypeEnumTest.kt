package tech.zhenbei.unilibs.wechat

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.wechat.domain.wempauth.bo.WempAuthBO
import tech.zhenbei.unilibs.wechat.domain.wempauth.dto.WempAuth2DTO
import tech.zhenbei.unilibs.wechat.enums.WempAccountTypeEnum

/**
 * 公众号帐号类型判别测试（规范 §二：wemp 统称 + type 判别）
 *
 * @author zhenbei.tech
 * @since 2026-10-06
 */
class WempAccountTypeEnumTest {

    @Test
    fun `should map wechat official accountType codes`() {
        assertThat(WempAccountTypeEnum.fromWechatAccountType(0)).isEqualTo(WempAccountTypeEnum.SUBSCRIPTION)
        assertThat(WempAccountTypeEnum.fromWechatAccountType(1)).isEqualTo(WempAccountTypeEnum.SUBSCRIPTION)
        assertThat(WempAccountTypeEnum.fromWechatAccountType(2)).isEqualTo(WempAccountTypeEnum.SERVICE)
        assertThat(WempAccountTypeEnum.fromWechatAccountType(null)).isNull()
        assertThat(WempAccountTypeEnum.fromWechatAccountType(3)).isNull()
    }

    @Test
    fun `should resolve from wire value case-insensitively`() {
        assertThat(WempAccountTypeEnum.fromValue("service")).isEqualTo(WempAccountTypeEnum.SERVICE)
        assertThat(WempAccountTypeEnum.fromValue("Subscription")).isEqualTo(WempAccountTypeEnum.SUBSCRIPTION)
        assertThat(WempAccountTypeEnum.fromValue("svc")).isNull()
        assertThat(WempAccountTypeEnum.fromValue(null)).isNull()
        assertThat(WempAccountTypeEnum.SUBSCRIPTION.toValue()).isEqualTo("subscription")
        assertThat(WempAccountTypeEnum.SERVICE.toValue()).isEqualTo("service")
    }

    @Test
    fun `should carry type discriminator on wemp auth shapes`() {
        val bo = WempAuthBO(type = WempAccountTypeEnum.SERVICE)
        val dto = WempAuth2DTO(type = WempAccountTypeEnum.SUBSCRIPTION)

        assertThat(bo.type).isEqualTo(WempAccountTypeEnum.SERVICE)
        assertThat(dto.type).isEqualTo(WempAccountTypeEnum.SUBSCRIPTION)
    }
}

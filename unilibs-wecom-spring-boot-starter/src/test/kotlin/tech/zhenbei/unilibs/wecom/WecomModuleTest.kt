// package tech.zhenbei.unilibs.wecom
//
// import org.junit.jupiter.api.Test
// import org.springframework.boot.autoconfigure.AutoConfigurations
// import org.springframework.boot.test.context.runner.WebApplicationContextRunner
// import tech.zhenbei.unilibs.wecom.config.WecomAutoConfiguration
// import tech.zhenbei.unilibs.wecom.property.WecomProperties
// import tech.zhenbei.unilibs.wecom.service.IUniWecomService
// import tech.zhenbei.unilibs.wecom.service.IWecomSaasOAuth2Service
// import org.assertj.core.api.Assertions.assertThat
//
// /**
//  * WeCom 模块测试
//  *
//  * @author zhenbei.tech
//  * @since 2025-09-30
//  */
// class WecomModuleTest {
//
//     // private val contextRunner = WebApplicationContextRunner()
//     //     .withConfiguration(AutoConfigurations.of(WecomAutoConfiguration::class.java))
//     //
//     // @Test
//     // fun `should create wecom service beans`() {
//     //     contextRunner.run { context ->
//     //         assertThat(context).hasSingleBean(WecomProperties::class.java)
//     //         assertThat(context).hasSingleBean(IUniWecomService::class.java)
//     //         assertThat(context).hasSingleBean(IWecomSaasOAuth2Service::class.java)
//     //     }
//     // }
//     //
//     // @Test
//     // fun `should configure default properties`() {
//     //     contextRunner.run { context ->
//     //         val properties = context.getBean(WecomProperties::class.java)
//     //         assertThat(properties.corpId).isEmpty()
//     //         assertThat(properties.corpSecret).isEmpty()
//     //         assertThat(properties.agentId).isEqualTo(0)
//     //     }
//     // }
//     //
//     // @Test
//     // fun `should configure custom properties`() {
//     //     contextRunner
//     //         .withPropertyValues(
//     //             "unilibs.wecom.corp-id=test-corp-id",
//     //             "unilibs.wecom.corp-secret=test-corp-secret",
//     //             "unilibs.wecom.agent-id=1000001"
//     //         )
//     //         .run { context ->
//     //             val properties = context.getBean(WecomProperties::class.java)
//     //             assertThat(properties.corpId).isEqualTo("test-corp-id")
//     //             assertThat(properties.corpSecret).isEqualTo("test-corp-secret")
//     //             assertThat(properties.agentId).isEqualTo(1000001)
//     //         }
//     // }
//     //
//     // @Test
//     // fun `should wecom service work with stub implementation`() {
//     //     contextRunner.run { context ->
//     //         val wecomService = context.getBean(IUniWecomService::class.java)
//     //
//     //         // 测试获取访问Token（存根实现）
//     //         val accessToken = wecomService.getAccessToken()
//     //         assertThat(accessToken).isEqualTo("stub_access_token")
//     //
//     //         // 测试获取用户信息（存根实现）
//     //         val userInfo = wecomService.getUserInfo("test_code")
//     //         assertThat(userInfo).isNotNull
//     //         assertThat(userInfo?.userId).isEqualTo("stub_user_id")
//     //
//     //         // 测试获取部门列表（存根实现）
//     //         // val departments = wecomService.getDepartmentList()
//     //         // assertThat(departments).isNotEmpty
//     //         // assertThat(departments[0].name).isEqualTo("根部门")
//     //     }
//     // }
//     //
//     // @Test
//     // fun `should wecom oauth2 service work with stub implementation`() {
//     //     contextRunner.run { context ->
//     //         val oauth2Service = context.getBean(IWecomSaasOAuth2Service::class.java)
//     //
//     //         // 测试构建授权URL（存根实现）
//     //         val authUrl = oauth2Service.buildAuthorizationUrl("test_state")
//     //         assertThat(authUrl).contains("state=test_state")
//     //
//     //         // 测试获取用户信息（存根实现）
//     //         val userInfo = oauth2Service.getUserInfo("test_code")
//     //         assertThat(userInfo).isNotNull
//     //         assertThat(userInfo?.userId).isEqualTo("stub_user_id")
//     //
//     //         // 测试获取用户详情（存根实现）
//     //         val userDetail = oauth2Service.getUserDetail("test_ticket")
//     //         assertThat(userDetail).isNotNull
//     //         assertThat(userDetail?.name).isEqualTo("测试用户")
//     //     }
//     // }
// }

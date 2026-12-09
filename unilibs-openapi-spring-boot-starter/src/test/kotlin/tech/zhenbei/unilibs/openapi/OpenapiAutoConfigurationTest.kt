package tech.zhenbei.unilibs.openapi

import io.swagger.v3.oas.models.OpenAPI
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import tech.zhenbei.unilibs.openapi.config.OpenapiAutoConfiguration
import tech.zhenbei.unilibs.openapi.property.OpenapiProperties

/**
 * OpenAPI 自动配置测试
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
class OpenapiAutoConfigurationTest {

    private val contextRunner = ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(OpenapiAutoConfiguration::class.java))

    @Test
    fun `should create OpenAPI bean when springdoc is available`() {
        contextRunner.run { context ->
            assertThat(context).hasSingleBean(OpenAPI::class.java)
            assertThat(context).hasSingleBean(OpenapiProperties::class.java)
        }
    }

    @Test
    fun `should configure default properties`() {
        contextRunner.run { context ->
            val properties = context.getBean(OpenapiProperties::class.java)
            assertThat(properties.title).isEqualTo("API Documentation")
            assertThat(properties.description).isEqualTo("RESTful API 接口文档")
            assertThat(properties.version).isEqualTo("1.0.0")
            assertThat(properties.author).isEqualTo("Unilibs Team")
        }
    }

    @Test
    fun `should configure custom properties`() {
        contextRunner
            .withPropertyValues(
                "unilibs.openapi.title=Custom API",
                "unilibs.openapi.description=Custom Description",
                "unilibs.openapi.version=2.0.0",
                "unilibs.openapi.author=Custom Author"
            )
            .run { context ->
                val properties = context.getBean(OpenapiProperties::class.java)
                assertThat(properties.title).isEqualTo("Custom API")
                assertThat(properties.description).isEqualTo("Custom Description")
                assertThat(properties.version).isEqualTo("2.0.0")
                assertThat(properties.author).isEqualTo("Custom Author")
            }
    }
}

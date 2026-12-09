package tech.zhenbei.unilibs.openapi.config

import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Contact
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.info.License
import io.swagger.v3.oas.models.security.SecurityRequirement
import io.swagger.v3.oas.models.security.SecurityScheme
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.http.HttpHeaders
import tech.zhenbei.unilibs.openapi.property.OpenapiProperties

/**
 * OpenAPI 自动配置类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@AutoConfiguration
@ConditionalOnClass(OpenAPI::class)
@EnableConfigurationProperties(OpenapiProperties::class)
class OpenapiAutoConfiguration {

    /**
     * 创建 OpenAPI 实例
     */
    @Bean
    @ConditionalOnMissingBean
    fun createApi(properties: OpenapiProperties): OpenAPI {
        val securitySchemas = buildSecuritySchemes()
        val components = Components().securitySchemes(securitySchemas)
        val securityRequirement = SecurityRequirement().addList(HttpHeaders.AUTHORIZATION)

        return OpenAPI()
            .info(buildInfo(properties))
            .components(components)
            .addSecurityItem(securityRequirement)
    }

    /**
     * 构建 API 信息
     */
    private fun buildInfo(properties: OpenapiProperties): Info {
        val contact = Contact()
            .name(properties.author)
            .email(properties.email)

        val license = License()
            .name(properties.license)
            .url(properties.licenseUrl)

        return Info()
            .title(properties.title)
            .description(properties.description)
            .version(properties.version)
            .contact(contact)
            .license(license)
            .apply {
                if (properties.termsOfServiceUrl.isNotBlank()) {
                    termsOfService(properties.termsOfServiceUrl)
                }
            }
    }

    /**
     * 构建安全方案
     */
    private fun buildSecuritySchemes(): Map<String, SecurityScheme> {
        val authorizationScheme = SecurityScheme()
            .name(HttpHeaders.AUTHORIZATION)
            .type(SecurityScheme.Type.HTTP)
            .scheme("bearer")
            .bearerFormat("JWT")

        return mapOf(HttpHeaders.AUTHORIZATION to authorizationScheme)
    }
}

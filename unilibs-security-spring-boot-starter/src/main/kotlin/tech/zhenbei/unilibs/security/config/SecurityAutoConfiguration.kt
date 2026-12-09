package tech.zhenbei.unilibs.security.config

import jakarta.annotation.Resource
import org.springframework.beans.factory.config.MethodInvokingFactoryBean
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.security.web.access.AccessDeniedHandler
import tech.zhenbei.unilibs.security.aop.PreAuthenticatedAspect
import tech.zhenbei.unilibs.security.context.TransmittableThreadLocalSecurityContextHolderStrategy
import tech.zhenbei.unilibs.security.domain.IAuthorizationEntity
import tech.zhenbei.unilibs.security.filter.TokenAuthenticationFilter
import tech.zhenbei.unilibs.security.handler.AccessDeniedHandlerImpl
import tech.zhenbei.unilibs.security.handler.AuthenticationEntryPointImpl
import tech.zhenbei.unilibs.security.property.SecurityProperties
import tech.zhenbei.unilibs.security.service.IAuthorizationService

/**
 * Spring Security 自动配置类，主要用于相关组件的配置
 *
 * 注意，不能和 SecurityFilterChainConfiguration 用一个，原因是会导致初始化报错。
 * 参见 https://stackoverflow.com/questions/53847050/spring-boot-delegatebuilder-cannot-be-null-on-autowiring-authenticationmanager 文档。
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@AutoConfiguration
// 类级 @ConditionalOnClass：本 starter 面向「自带 Spring Security」与「仅受众前缀
// 守卫（tier 包）」两类宿主；后者经 exclusion 摘除 spring-boot-starter-security 时，
// 本装配须结构性跳过而不是类加载失败。
@ConditionalOnClass(AuthenticationManager::class)
class SecurityAutoConfiguration {

    @Resource
    private lateinit var securityProperties: SecurityProperties

    @Resource
    private lateinit var authorizationService: IAuthorizationService<IAuthorizationEntity>

    /**
     * 处理用户未登录拦截的切面的 Bean
     */
    @Bean
    fun preAuthenticatedAspect(): PreAuthenticatedAspect {
        return PreAuthenticatedAspect()
    }

    /**
     * 认证失败处理类 Bean
     */
    @Bean
    fun authenticationEntryPoint(): AuthenticationEntryPoint {
        return AuthenticationEntryPointImpl()
    }

    /**
     * 权限不够处理器 Bean
     */
    @Bean
    fun accessDeniedHandler(): AccessDeniedHandler {
        return AccessDeniedHandlerImpl()
    }

    /**
     * 由于 Spring Security 创建 AuthenticationManager 对象时，没声明 @Bean 注解，导致无法被注入
     * 通过覆写父类的该方法，添加 @Bean 注解，解决该问题
     */
    @Bean
    @Throws(Exception::class)
    fun authenticationManagerBean(authenticationConfiguration: AuthenticationConfiguration): AuthenticationManager {
        return authenticationConfiguration.authenticationManager
    }

    /**
     * Spring Security 加密器
     * 考虑到安全性，这里采用 BCryptPasswordEncoder 加密器
     *
     * @see <a href="http://stackabuse.com/password-encoding-with-spring-security/">Password Encoding with Spring Security</a>
     */
    // @Bean
    // fun passwordEncoder(): PasswordEncoder {
    //     return BCryptPasswordEncoder(securityProperties.passwordEncoderLength)
    // }

    /**
     * Token 认证过滤器 Bean
     */
    @Bean
    fun authenticationTokenFilter(authorizationService: IAuthorizationService<IAuthorizationEntity>): TokenAuthenticationFilter {
        return TokenAuthenticationFilter(securityProperties, authorizationService)
    }

    /**
     * 声明调用 SecurityContextHolder.setStrategyName 方法，
     * 设置使用 TransmittableThreadLocalSecurityContextHolderStrategy 作为 Security 的上下文策略
     * 
     * 注意：仅在非虚拟线程模式下启用
     * 当启用虚拟线程时（spring.threads.virtual.enabled=true），
     * 使用 Spring Security 默认的 ThreadLocal 策略配合 DelegatingSecurityContextAsyncTaskExecutor
     */
    @Bean
    @ConditionalOnProperty(
        prefix = "spring.threads.virtual",
        name = ["enabled"],
        havingValue = "false",
        matchIfMissing = true
    )
    fun securityContextHolderMethodInvokingFactoryBean(): MethodInvokingFactoryBean {
        val methodInvokingFactoryBean = MethodInvokingFactoryBean()
        methodInvokingFactoryBean.setTargetClass(SecurityContextHolder::class.java)
        methodInvokingFactoryBean.setTargetMethod("setStrategyName")

        methodInvokingFactoryBean.setArguments(TransmittableThreadLocalSecurityContextHolderStrategy::class.java.name)
        return methodInvokingFactoryBean
    }
}

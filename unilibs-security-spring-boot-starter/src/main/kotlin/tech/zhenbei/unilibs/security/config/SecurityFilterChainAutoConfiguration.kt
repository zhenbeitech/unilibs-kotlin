package tech.zhenbei.unilibs.security.config

import jakarta.annotation.Resource
import jakarta.annotation.security.PermitAll
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.context.ApplicationContext
import org.springframework.context.annotation.Bean
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.access.AccessDeniedHandler
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.web.bind.annotation.RequestMethod
import org.springframework.web.method.HandlerMethod
import org.springframework.web.servlet.mvc.method.RequestMappingInfo
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping
import tech.zhenbei.unilibs.security.context.AuthorizeRequestsCustomizer
import tech.zhenbei.unilibs.security.filter.TokenAuthenticationFilter
import tech.zhenbei.unilibs.security.property.SecurityProperties

/**
 * Kotlin 版与 Java 版等价的 SecurityFilterChain 自动配置
 */
@AutoConfiguration
// 同 SecurityAutoConfiguration：无 Spring Security 宿主结构性跳过（见其注释）。
@ConditionalOnClass(name = ["org.springframework.security.config.annotation.web.builders.HttpSecurity"])
@EnableMethodSecurity(securedEnabled = true)
class SecurityFilterChainAutoConfiguration {

    private val log = org.slf4j.LoggerFactory.getLogger(SecurityFilterChainAutoConfiguration::class.java)

    @Resource
    private lateinit var securityProperties: SecurityProperties

    @Resource
    private lateinit var applicationContext: ApplicationContext

    /**
     * 各项目自定义的权限规则
     */
    @Resource
    private lateinit var authorizeRequestsCustomizers: List<AuthorizeRequestsCustomizer>

    /**
     * 认证失败处理类
     */
    @Resource
    private lateinit var authenticationEntryPoint: AuthenticationEntryPoint

    /**
     * 权限不足处理器
     */
    @Resource
    private lateinit var accessDeniedHandler: AccessDeniedHandler

    /**
     * Token 认证过滤器
     */
    @Resource
    private lateinit var authenticationTokenFilter: TokenAuthenticationFilter

    @Bean
    @Throws(Exception::class)
    fun filterChain(httpSecurity: HttpSecurity): SecurityFilterChain {
        val t0 = System.currentTimeMillis()
        log.info("[UniSecurity] Building SecurityFilterChain - start")

        // 统一配置
        httpSecurity
            .cors { }
            .csrf { it.disable() }
            .formLogin { it.disable() } // Disable login form
            .httpBasic { it.disable() } // Disable HTTP Basic
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .headers { headers -> headers.frameOptions { it.disable() } }
            .exceptionHandling {
                it.authenticationEntryPoint(authenticationEntryPoint).accessDeniedHandler(accessDeniedHandler)
            }

        // 获得 @PermitAll 的 URL 列表
        val permitAllUrls = getPermitAllUrlsFromAnnotations()
        log.info("[UniSecurity] @PermitAll collected: GET=${permitAllUrls[HttpMethod.GET]?.size ?: 0}, POST=${permitAllUrls[HttpMethod.POST]?.size ?: 0}, PUT=${permitAllUrls[HttpMethod.PUT]?.size ?: 0}, DELETE=${permitAllUrls[HttpMethod.DELETE]?.size ?: 0}")

        // ① 全局共享规则
        httpSecurity.authorizeHttpRequests { c ->
            // 1.1 静态资源
            c.requestMatchers(HttpMethod.GET, "/*.htm", "/*.html", "/*.css", "/*.js", "/favicon.ico").permitAll()
            // 1.2 基于 @PermitAll
            c.requestMatchers(HttpMethod.GET, *permitAllUrls[HttpMethod.GET].orEmpty().toTypedArray()).permitAll()
            c.requestMatchers(HttpMethod.POST, *permitAllUrls[HttpMethod.POST].orEmpty().toTypedArray()).permitAll()
            c.requestMatchers(HttpMethod.PUT, *permitAllUrls[HttpMethod.PUT].orEmpty().toTypedArray()).permitAll()
            c.requestMatchers(HttpMethod.DELETE, *permitAllUrls[HttpMethod.DELETE].orEmpty().toTypedArray()).permitAll()
            c.requestMatchers(HttpMethod.HEAD, *permitAllUrls[HttpMethod.HEAD].orEmpty().toTypedArray()).permitAll()
            c.requestMatchers(HttpMethod.PATCH, *permitAllUrls[HttpMethod.PATCH].orEmpty().toTypedArray()).permitAll()
            // 1.3 基于配置的白名单
            c.requestMatchers(*securityProperties.permitAllUrls.toTypedArray()).permitAll()
        }

        // ② 每个项目的自定义规则
        httpSecurity.authorizeHttpRequests { c ->
            authorizeRequestsCustomizers.forEach { customizer -> customizer.customize(c) }
        }

        // ③ 兜底规则
        httpSecurity.authorizeHttpRequests { c -> c.anyRequest().authenticated() }

        // 添加 Token 过滤器
        httpSecurity.addFilterBefore(authenticationTokenFilter, UsernamePasswordAuthenticationFilter::class.java)

        val chain = httpSecurity.build()
        val t1 = System.currentTimeMillis()
        log.info("[UniSecurity] Building SecurityFilterChain - end, cost={} ms", (t1 - t0))
        return chain
    }

    private fun getPermitAllUrlsFromAnnotations(): Map<HttpMethod, List<String>> {
        val result = mutableMapOf<HttpMethod, MutableList<String>>()
        HttpMethod.values().forEach { result[it] = mutableListOf() }

        val handlerMapping = applicationContext.getBean("requestMappingHandlerMapping") as RequestMappingHandlerMapping
        val handlerMethodMap: Map<RequestMappingInfo, HandlerMethod> = handlerMapping.handlerMethods

        for ((info, handler) in handlerMethodMap) {
            if (!handler.hasMethodAnnotation(PermitAll::class.java)) continue

            val urls: Set<String> = info.patternValues

            // 如果未声明 method，则认为所有方法都免登录
            val methods: Set<RequestMethod> = info.methodsCondition.methods
            if (methods.isEmpty()) {
                result[HttpMethod.GET]!!.addAll(urls)
                result[HttpMethod.POST]!!.addAll(urls)
                result[HttpMethod.PUT]!!.addAll(urls)
                result[HttpMethod.DELETE]!!.addAll(urls)
                result[HttpMethod.HEAD]!!.addAll(urls)
                result[HttpMethod.PATCH]!!.addAll(urls)
                continue
            }

            methods.forEach { m ->
                when (m) {
                    RequestMethod.GET -> result[HttpMethod.GET]!!.addAll(urls)
                    RequestMethod.POST -> result[HttpMethod.POST]!!.addAll(urls)
                    RequestMethod.PUT -> result[HttpMethod.PUT]!!.addAll(urls)
                    RequestMethod.DELETE -> result[HttpMethod.DELETE]!!.addAll(urls)
                    RequestMethod.HEAD -> result[HttpMethod.HEAD]!!.addAll(urls)
                    RequestMethod.PATCH -> result[HttpMethod.PATCH]!!.addAll(urls)
                    else -> {}
                }
            }
        }

        // 返回不可变快照
        return result.mapValues { it.value.distinct() }
    }
}

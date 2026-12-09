package tech.zhenbei.unilibs.mybatis.property

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * MyBatis 配置属性
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@ConfigurationProperties(prefix = "unilibs.mybatis")
data class MybatisProperties(
    /**
     * 是否启用性能拦截器
     */
    var performanceInterceptorEnable: Boolean = false,

    /**
     * SQL格式化
     */
    var sqlFormat: Boolean = false,

    /**
     * SQL超时时间
     */
    var sqlTimeout: Long? = null
)
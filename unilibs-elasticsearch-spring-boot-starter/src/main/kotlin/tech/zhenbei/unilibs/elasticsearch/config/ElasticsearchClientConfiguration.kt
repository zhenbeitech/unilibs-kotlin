package tech.zhenbei.unilibs.elasticsearch.config

import co.elastic.clients.elasticsearch.ElasticsearchClient
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean
import org.springframework.context.annotation.Configuration

/**
 * Elasticsearch 客户端配置
 * 
 * 复用 Spring Boot 官方的 ElasticsearchClient
 * 不再自定义客户端创建逻辑，完全依赖官方自动配置
 * 
 * Spring Boot 会根据 spring.elasticsearch.uris 等配置自动创建：
 * - ElasticsearchClient
 * - ElasticsearchAsyncClient (可选)
 * - RestClient
 * 
 * 使用方式：
 * ```yaml
 * spring:
 *   elasticsearch:
 *     uris: http://localhost:9200
 *     username: elastic  # 可选
 *     password: password # 可选
 *     connection-timeout: 10s # 可选
 *     socket-timeout: 30s     # 可选
 * ```
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@AutoConfiguration(
    afterName = ["org.springframework.boot.autoconfigure.data.elasticsearch.ElasticsearchDataAutoConfiguration"]
)
@ConditionalOnBean(ElasticsearchClient::class)
@Configuration
class ElasticsearchClientConfiguration {

    // 不再需要自定义 @Bean 方法
    // Spring Boot 官方自动配置会根据 spring.elasticsearch.* 创建所有必要的 Bean

    // 如果需要自定义配置，可以通过以下方式：
    // 1. 使用 spring.elasticsearch.* 标准配置
    // 2. 提供自定义的 @Bean 覆盖默认配置
}

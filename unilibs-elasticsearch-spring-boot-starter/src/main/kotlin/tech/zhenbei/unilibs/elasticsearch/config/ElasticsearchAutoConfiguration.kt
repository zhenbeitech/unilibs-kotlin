package tech.zhenbei.unilibs.elasticsearch.config

import co.elastic.clients.elasticsearch.ElasticsearchClient
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingClass
import org.springframework.context.annotation.Bean
import tech.zhenbei.unilibs.elasticsearch.service.*

/**
 * Elasticsearch 自动配置
 * 
 * 提供基于官方 ElasticsearchClient 的工具服务
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@AutoConfiguration(
    afterName = [
        "org.springframework.boot.autoconfigure.data.elasticsearch.ElasticsearchDataAutoConfiguration",
        "tech.zhenbei.unilibs.elasticsearch.config.ElasticsearchClientConfiguration"
    ]
)
class ElasticsearchAutoConfiguration {

    /**
     * Elasticsearch 索引工具服务
     */
    @Bean(name = ["elasticsearchIndexUtils"])
    @ConditionalOnBean(ElasticsearchClient::class)
    @ConditionalOnMissingBean(IElasticsearchIndexService::class)
    fun elasticsearchIndexUtils(elasticsearchClient: ElasticsearchClient): IElasticsearchIndexService {
        return ElasticsearchIndexService(elasticsearchClient)
    }

    /**
     * Elasticsearch 查询工具服务
     */
    @Bean(name = ["elasticsearchQueryUtils"])
    @ConditionalOnBean(ElasticsearchClient::class)
    @ConditionalOnMissingBean(ElasticsearchQueryService::class)
    fun elasticsearchQueryUtils(elasticsearchClient: ElasticsearchClient): ElasticsearchQueryService {
        return ElasticsearchQueryService(elasticsearchClient)
    }

    /**
     * Elasticsearch 节点工具服务
     */
    @Bean(name = ["elasticsearchNodeUtils"])
    @ConditionalOnBean(ElasticsearchClient::class)
    @ConditionalOnMissingBean(ElasticsearchNodeService::class)
    fun elasticsearchNodeUtils(elasticsearchClient: ElasticsearchClient): ElasticsearchNodeService {
        return ElasticsearchNodeService(elasticsearchClient)
    }

    /**
     * 降级配置：当没有 ElasticsearchClient 时提供空实现
     */
    @Bean(name = ["elasticsearchIndexUtils"])
    @ConditionalOnMissingClass("co.elastic.clients.elasticsearch.ElasticsearchClient")
    @ConditionalOnMissingBean(IElasticsearchIndexService::class)
    fun elasticsearchIndexUtilsFallback(): IElasticsearchIndexService {
        return NoOpElasticsearchIndexService()
    }
}

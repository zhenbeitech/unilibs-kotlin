package tech.zhenbei.unilibs.elasticsearch.service

import co.elastic.clients.elasticsearch._types.mapping.Property
import co.elastic.clients.elasticsearch._types.mapping.TypeMapping
import co.elastic.clients.elasticsearch.cat.IndicesResponse
import co.elastic.clients.elasticsearch.indices.GetIndexResponse
import org.slf4j.LoggerFactory
import java.io.IOException

/**
 * 空操作的Elasticsearch服务实现
 * 用于没有ES配置时的降级处理
 */
class NoOpElasticsearchIndexService : IElasticsearchIndexService {

    private val logger = LoggerFactory.getLogger(NoOpElasticsearchIndexService::class.java)

    override fun getInstance(): Any {
        logger.debug("Elasticsearch not configured, returning null instance")
        return Any()
    }

    override fun indexExists(indexName: String): Boolean {
        logger.debug("Elasticsearch not configured, indexExists always returns false for: $indexName")
        return false
    }

    override fun indexQuery(indexName: String): GetIndexResponse {
        logger.debug("Elasticsearch not configured, indexQuery returns empty response for: $indexName")
        throw IOException("Elasticsearch not configured")
    }

    override fun indexQueryDetail(indexName: String): GetIndexResponse {
        logger.debug("Elasticsearch not configured, indexQueryDetail returns empty response for: $indexName")
        throw IOException("Elasticsearch not configured")
    }

    override fun getAllIndices(): IndicesResponse {
        logger.debug("Elasticsearch not configured, getAllIndices returns empty response")
        throw IOException("Elasticsearch not configured")
    }

    override fun indexCreate(indexName: String): Boolean {
        logger.debug("Elasticsearch not configured, indexCreate always returns false for: $indexName")
        return false
    }

    override fun indexCreate(indexName: String, properties: Map<String, Property>): Boolean {
        logger.debug("Elasticsearch not configured, indexCreate always returns false for: $indexName")
        return false
    }

    override fun createIndexWithMapping(indexName: String, typeMapping: TypeMapping): Boolean {
        logger.debug("Elasticsearch not configured, createIndexWithMapping always returns false for: $indexName")
        return false
    }

    override fun indexDel(indexName: String): Boolean {
        logger.debug("Elasticsearch not configured, indexDel always returns false for: $indexName")
        return false
    }

    override fun indexDelBatch(indexNameList: List<String>): Boolean {
        logger.debug("Elasticsearch not configured, indexDelBatch always returns false for indices: $indexNameList")
        return false
    }
}

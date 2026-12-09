package tech.zhenbei.unilibs.elasticsearch.service

import co.elastic.clients.elasticsearch.ElasticsearchClient
import co.elastic.clients.elasticsearch._types.mapping.Property
import co.elastic.clients.elasticsearch._types.mapping.TypeMapping
import co.elastic.clients.elasticsearch.cat.IndicesResponse
import co.elastic.clients.elasticsearch.indices.*
import co.elastic.clients.transport.endpoints.BooleanResponse
import org.slf4j.LoggerFactory
import java.io.IOException
import java.util.*

class ElasticsearchIndexService(private val elasticsearchClient: ElasticsearchClient) : IElasticsearchIndexService {

    private val log = LoggerFactory.getLogger(ElasticsearchIndexService::class.java)

    override fun getInstance(): Any = elasticsearchClient

    override fun indexExists(indexName: String): Boolean {
        return try {
            val request = ExistsRequest.Builder()
                .index(indexName)
                .local(false)
                .includeDefaults(false)
                .build()
            val response: BooleanResponse = elasticsearchClient.indices().exists(request)
            log.info("{} 索引是否存在: {}", indexName, response.value())
            response.value()
        } catch (ex: IOException) {
            ex.printStackTrace()
            false
        }
    }

    @Throws(IOException::class)
    override fun indexQuery(indexName: String): GetIndexResponse {
        val getIndexRequest = GetIndexRequest.Builder().index(indexName).build()
        val getIndexResponse = elasticsearchClient.indices().get(getIndexRequest)
        log.info("{} 索引信息: {}", indexName, getIndexResponse)
        return getIndexResponse
    }

    @Throws(IOException::class)
    override fun indexQueryDetail(indexName: String): GetIndexResponse {
        val getIndexResponse = elasticsearchClient.indices().get { it.index(indexName) }
        val indexState = getIndexResponse[indexName]
        val properties: Map<String, Property> = indexState?.mappings()?.properties() ?: emptyMap()
        for ((key, value) in properties) {
            log.info("{} 索引的详细信息为: key: {}, property: {}", indexName, key, value._kind())
        }
        return getIndexResponse
    }

    @Throws(IOException::class)
    override fun getAllIndices(): IndicesResponse {
        // Elasticsearch 9.x cat().indices() 返回 IndicesResponse
        return elasticsearchClient.cat().indices()
    }

    override fun indexCreate(indexName: String): Boolean {
        val createIndexRequest = CreateIndexRequest.Builder().index(indexName).build()
        return try {
            val response = elasticsearchClient.indices().create(createIndexRequest)
            Optional.ofNullable(response.acknowledged()).orElse(false)
        } catch (exception: IOException) {
            log.error("添加失败:${exception.message}")
            false
        }
    }

    @Throws(Exception::class)
    override fun indexCreate(indexName: String, properties: Map<String, Property>): Boolean {
        if (indexExists(indexName)) return false

        val typeMapping = TypeMapping.Builder().properties(properties).build()
        val numOfShards = 1
        val numberOfReplicas = 0
        val indexSettings = IndexSettings.Builder()
            .numberOfShards(numOfShards.toString())
            .numberOfReplicas(numberOfReplicas.toString())
            .build()
        val createIndexRequest = CreateIndexRequest.Builder()
            .index(indexName)
            .settings(indexSettings)
            .mappings(typeMapping)
            .build()
        return try {
            val response = elasticsearchClient.indices().create(createIndexRequest)
            Optional.ofNullable(response.acknowledged()).orElse(false)
        } catch (exception: IOException) {
            log.error("添加失败:${exception.message}")
            false
        }
    }

    @Throws(IOException::class)
    override fun createIndexWithMapping(indexName: String, typeMapping: TypeMapping): Boolean {
        if (indexExists(indexName)) return false
        val createIndexRequest = CreateIndexRequest.Builder()
            .index(indexName)
            .mappings(typeMapping)
            .build()
        return try {
            val response = elasticsearchClient.indices().create(createIndexRequest)
            log.info("{} 索引创建是否成功: {}", indexName, response.acknowledged())
            Optional.ofNullable(response.acknowledged()).orElse(false)
        } catch (exception: IOException) {
            log.error("添加失败:${exception.message}")
            false
        }
    }

    override fun indexDel(indexName: String): Boolean {
        val deleteIndexRequest = DeleteIndexRequest.Builder().index(indexName).build()
        return try {
            val response = elasticsearchClient.indices().delete(deleteIndexRequest)
            Optional.ofNullable(response.acknowledged()).orElse(false)
        } catch (e: IOException) {
            log.error("delete Index error:${e.message}", e)
            false
        }
    }

    override fun indexDelBatch(indexNameList: List<String>): Boolean {
        val deleteIndexRequest = DeleteIndexRequest.Builder().index(indexNameList).build()
        return try {
            val response = elasticsearchClient.indices().delete(deleteIndexRequest)
            Optional.ofNullable(response.acknowledged()).orElse(false)
        } catch (ex: IOException) {
            log.error("delete Index error", ex)
            false
        }
    }
}
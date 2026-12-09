package tech.zhenbei.unilibs.elasticsearch.service

import co.elastic.clients.elasticsearch._types.mapping.Property
import co.elastic.clients.elasticsearch._types.mapping.TypeMapping
import co.elastic.clients.elasticsearch.cat.IndicesResponse
import co.elastic.clients.elasticsearch.indices.GetIndexResponse
import java.io.IOException

/**
 * Elasticsearch索引服务接口
 */
interface IElasticsearchIndexService {

    fun getInstance(): Any

    fun indexExists(indexName: String): Boolean

    @Throws(IOException::class)
    fun indexQuery(indexName: String): GetIndexResponse

    @Throws(IOException::class)
    fun indexQueryDetail(indexName: String): GetIndexResponse

    @Throws(IOException::class)
    fun getAllIndices(): IndicesResponse

    fun indexCreate(indexName: String): Boolean

    @Throws(Exception::class)
    fun indexCreate(indexName: String, properties: Map<String, Property>): Boolean

    @Throws(IOException::class)
    fun createIndexWithMapping(indexName: String, typeMapping: TypeMapping): Boolean

    fun indexDel(indexName: String): Boolean

    fun indexDelBatch(indexNameList: List<String>): Boolean
}

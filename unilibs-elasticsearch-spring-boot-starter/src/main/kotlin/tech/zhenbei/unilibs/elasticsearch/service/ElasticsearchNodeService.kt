package tech.zhenbei.unilibs.elasticsearch.service

import co.elastic.clients.elasticsearch.ElasticsearchClient
import co.elastic.clients.elasticsearch.cat.NodesResponse
import org.slf4j.LoggerFactory
import java.io.IOException

class ElasticsearchNodeService(private val elasticsearchClient: ElasticsearchClient) {

    private val log = LoggerFactory.getLogger(ElasticsearchNodeService::class.java)

    fun getInstance(): ElasticsearchClient = elasticsearchClient

    @Throws(IOException::class)
    fun getAllNodes(): NodesResponse {
        // Elasticsearch 9.x cat().nodes() 返回 NodesResponse
        return elasticsearchClient.cat().nodes()
    }
}
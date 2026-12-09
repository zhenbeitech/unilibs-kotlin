package tech.zhenbei.unilibs.elasticsearch.service

import co.elastic.clients.elasticsearch.ElasticsearchClient
import co.elastic.clients.elasticsearch._types.query_dsl.QueryBuilders
import co.elastic.clients.elasticsearch.core.*
import co.elastic.clients.elasticsearch.core.bulk.BulkOperation
import co.elastic.clients.elasticsearch.core.bulk.BulkResponseItem
import co.elastic.clients.json.JsonData
import org.slf4j.LoggerFactory
import java.io.IOException


class ElasticsearchDocumentService(private val elasticsearchClient: ElasticsearchClient) {

    private val log = LoggerFactory.getLogger(this::class.java)


    fun getInstance(): ElasticsearchClient = elasticsearchClient

    @Throws(IOException::class)
    fun <T> getAllDocument(indexName: String, clazz: Class<T>): List<T> {
        val searchResponse = elasticsearchClient.search({ a -> a.index(indexName) }, clazz)
        val hitList = getHitList(searchResponse)

        return hitList.mapNotNull { it.source() }
    }

    @Throws(IOException::class)
    fun <T> getAllDocumentIds(indexName: String, clazz: Class<T>): List<String>? {
        val request = SearchRequest.Builder().index(indexName).build()

        return try {
            val searchResponse = elasticsearchClient.search(request, clazz)
            val hitList = getHitList(searchResponse)
            hitList.mapNotNull { it.id() }
        } catch (exception: IOException) {
            log.info("document source: {}", exception.message)
            null
        }
    }

    @Throws(IOException::class)
    fun <T> getDocument(indexName: String, id: String, clazz: Class<T>): GetResponse<T> {
        val response = elasticsearchClient.get({ getRequest -> getRequest.index(indexName).id(id) }, clazz)
        log.info("document source: {}, response: {}", response.source(), response)

        return response
    }

    fun <T> getById(indexName: String, id: String, clazz: Class<T>): T? {
        val getRequest = GetRequest.Builder().index(indexName).id(id).build()
        return try {
            val response = elasticsearchClient.get(getRequest, clazz)
            response.source()
        } catch (e: IOException) {
            log.error("get By Id error", e)
            null
        }
    }

    fun <T> getByIdList(indexName: String, idList: List<String>, clazz: Class<T>): List<T>? {
        return try {
            val tList = ArrayList<T>(idList.size)
            for (id in idList) {
                val getRequest = GetRequest.Builder().index(indexName).id(id).build()
                val source = elasticsearchClient.get(getRequest, clazz).source()
                if (source != null) tList.add(source)
            }
            tList
        } catch (e: IOException) {
            log.error("get By Id List error", e)
            null
        }
    }

    @Throws(IOException::class)
    fun <T> addDocument(indexName: String, doc: T): IndexResponse {
        return try {
            val indexResponse =
                elasticsearchClient.index { indexRequest -> indexRequest.index(indexName).document(doc) }
            log.info("response: {}", indexResponse)
            indexResponse
        } catch (exception: IOException) {
            log.error("saveOrUpdate error:${exception.message}", exception)
            throw exception
        }
    }

    @Throws(IOException::class)
    fun <T> addDocument(indexName: String, id: String, doc: T): IndexResponse {
        return try {
            val indexResponse =
                elasticsearchClient.index { indexRequest -> indexRequest.index(indexName).id(id).document(doc) }
            log.info("response: {}", indexResponse)
            indexResponse
        } catch (exception: IOException) {
            log.error("saveOrUpdate error:${exception.message}", exception)
            throw exception
        }
    }

    @Throws(IOException::class)
    fun <T> add(indexName: String, id: String, doc: T): Boolean {
        val request = IndexRequest.Builder<T>().index(indexName).id(id).document(doc).build()
        return try {
            elasticsearchClient.index(request)
            true
        } catch (exception: IOException) {
            log.error("saveOrUpdate error:${exception.message}", exception)
            false
        }
    }

    @Throws(IOException::class)
    fun <T> batchAddDocument(indexName: String, docList: List<T>): Boolean {
        val bulkRequestBuilder = BulkRequest.Builder()
        docList.forEach { item ->
            bulkRequestBuilder.operations { op -> op.index { idx -> idx.index(indexName).document(item) } }
        }
        return try {
            val request = bulkRequestBuilder.build()
            val bulkResponse = elasticsearchClient.bulk(request)
            if (bulkResponse.errors()) {
                log.error("Bulk had errors")
                for (item in bulkResponse.items()) {
                    val err = item.error()
                    if (err != null) {
                        log.error("{}", err.reason())
                    }
                }
                false
            } else {
                log.info("Bulk write success!")
                true
            }
        } catch (exception: IOException) {
            log.error("saveOrUpdate error:${exception.message}", exception)
            throw exception
        }
    }

    @Throws(IOException::class)
    fun <T> batchAdd(indexName: String, docList: List<T>): Boolean {
        val operations: MutableList<BulkOperation> = ArrayList(docList.size)
        for (doc in docList) {
            operations.add(BulkOperation.of { b -> b.create { c -> c.index(indexName).document(doc) } })
        }
        return try {
            val bulkResponse = elasticsearchClient.bulk { b -> b.index(indexName).operations(operations) }
            !bulkResponse.errors()
        } catch (exception: IOException) {
            log.error("saveOrUpdate error:${exception.message}", exception)
            false
        }
    }

    @Throws(IOException::class)
    fun <T> updateDocument(indexName: String, id: String, doc: T, clazz: Class<T>): UpdateResponse<T> {
        return elasticsearchClient.update({ u -> u.index(indexName).id(id).doc(doc) }, clazz)
    }

    @Throws(IOException::class)
    fun <T> update(indexName: String, id: String, doc: T, clazz: Class<T>): Boolean {
        return try {
            elasticsearchClient.update({ u -> u.index(indexName).id(id).doc(doc) }, clazz)
            true
        } catch (exception: IOException) {
            log.error("update error:${exception.message}", exception)
            false
        }
    }

    @Throws(IOException::class)
    fun <T> batchUpdateDocument(indexName: String, docList: List<T>, document: Map<String, Any>): Boolean {
        val bulkOperations = mutableListOf<BulkOperation>()
        for ((i, doc) in docList.withIndex()) {
            val params = document.mapValues { JsonData.of(it.value) }

            // bulkOperations.add(
            //     BulkOperation.of { o ->
            //         o.update { u: co.elastic.clients.elasticsearch.core.bulk.UpdateOperation.Builder<Any, Map<String, Any>> ->
            //             u.index(indexName)
            //                 .id(i.toString())
            //                 .action { a: co.elastic.clients.elasticsearch.core.bulk.UpdateAction.Builder<Any, Map<String, Any>> ->
            //                     a.script { s ->
            //                         s.inline { iScript ->
            //                             iScript.source("ctx._source.putAll(params)").params(params)
            //                         }
            //                     }
            //                 }
            //         }
            //     }
            // )
        }
        return try {
            val bulkResponse = elasticsearchClient.bulk { b -> b.index(indexName).operations(bulkOperations) }
            if (bulkResponse.errors()) {
                for (item in bulkResponse.items()) {
                    val error = item.error()
                    if (error != null) {
                        log.error("error: {}", error.reason())
                    }
                }
                false
            } else {
                true
            }
        } catch (exception: IOException) {
            log.error("batchUpdate error:${exception.message}", exception)
            false
        }
    }

    @Throws(IOException::class)
    fun deleteDocument(indexName: String, id: String): DeleteResponse {
        return elasticsearchClient.delete { d -> d.index(indexName).id(id) }
    }

    @Throws(IOException::class)
    fun delete(indexName: String, id: String): Boolean {
        return try {
            elasticsearchClient.delete { d -> d.index(indexName).id(id) }
            true
        } catch (exception: IOException) {
            log.error("delete error:${exception.message}", exception)
            false
        }
    }

    @Throws(IOException::class)
    fun <T> batchDeleteDocument(indexName: String, idList: List<T>): Boolean {
        val bulkOperations: MutableList<BulkOperation> = ArrayList(idList.size)
        for (id in idList) {
            bulkOperations.add(BulkOperation.of { o -> o.delete { d -> d.index(indexName).id(id.toString()) } })
        }
        val bulkResponse = elasticsearchClient.bulk { b -> b.index(indexName).operations(bulkOperations) }
        if (bulkResponse.errors()) {
            for (item: BulkResponseItem in bulkResponse.items()) {
                val error = item.error()
                if (error != null) log.error("error: {}", error.reason())
            }
            return false
        }
        return true
    }

    @Throws(IOException::class)
    fun <T> batchDelete(indexName: String, idList: List<T>): Boolean {
        val operations: MutableList<BulkOperation> = ArrayList(idList.size)
        for (id in idList) {
            operations.add(BulkOperation.of { b -> b.delete { d -> d.index(indexName).id(id.toString()) } })
        }
        val bulkResponse = elasticsearchClient.bulk { b -> b.index(indexName).operations(operations) }
        return !bulkResponse.errors()
    }

    @Throws(IOException::class)
    fun <T> deleteAllDocument(indexName: String, clazz: Class<T>): Boolean {
        val searchResponse = elasticsearchClient.search({ s -> s.index(indexName) }, clazz)
        val hitList = getHitList(searchResponse)
        val operations: MutableList<BulkOperation> = ArrayList(hitList.size)
        for (hit in hitList) {
            operations.add(BulkOperation.of { b -> b.delete { d -> d.index(indexName).id(hit.id()) } })
        }
        val bulkResponse = elasticsearchClient.bulk { b -> b.index(indexName).operations(operations) }
        return !bulkResponse.errors()
    }

    fun deleteByQuery(indexName: String, queryBuilder: QueryBuilders): Boolean {
        // Not implemented in original; keep stub behavior
        return false
    }

    private fun <T> getHitList(response: SearchResponse<T>): List<co.elastic.clients.elasticsearch.core.search.Hit<T>> {
        val hitList = response.hits().hits()
        return hitList ?: emptyList()
    }
}

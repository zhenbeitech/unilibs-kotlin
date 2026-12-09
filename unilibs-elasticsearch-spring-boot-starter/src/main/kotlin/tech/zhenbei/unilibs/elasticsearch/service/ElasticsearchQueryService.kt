package tech.zhenbei.unilibs.elasticsearch.service

import co.elastic.clients.elasticsearch.ElasticsearchClient
import co.elastic.clients.elasticsearch._types.SortOrder
import co.elastic.clients.elasticsearch._types.aggregations.HistogramBucket
import co.elastic.clients.elasticsearch._types.query_dsl.*
import co.elastic.clients.elasticsearch.core.GetResponse
import co.elastic.clients.elasticsearch.core.SearchResponse
import co.elastic.clients.elasticsearch.core.search.Hit
import org.slf4j.LoggerFactory
import java.io.IOException

/**
 * ElasticsearchQueryService
 */
class ElasticsearchQueryService(private val elasticsearchClient: ElasticsearchClient) {

    private val log = LoggerFactory.getLogger(ElasticsearchQueryService::class.java)


    fun getInstance(): ElasticsearchClient = elasticsearchClient

    private fun <T> getSources(response: SearchResponse<T>): List<T> {
        val result = mutableListOf<T>()
        for (hit in getHitList(response)) {
            hit.source()?.let { result.add(it) }
        }
        return result
    }

    private fun <T> getHighlights(response: SearchResponse<T>): List<Map<String, List<String>>> {
        return getHitList(response).mapNotNull { it.highlight() }
    }

    private fun <T> getHitList(response: SearchResponse<T>): List<Hit<T>> {
        log.info("consume times {} mill second", response.took())
        val hitList = response.hits().hits()
        return hitList ?: emptyList()
    }

    @Throws(IOException::class)
    fun <T> searchById(indexName: String, id: String, clazz: Class<T>): GetResponse<T>? {
        val response = elasticsearchClient.get({ g -> g.index(indexName).id(id) }, clazz)

        return if (response.found()) response else null
    }

    @Throws(IOException::class)
    fun aggsByHistogram(
        indexName: String, searchText: String, searchField: String,
        aggsField: String, aggsKey: String, intervalValue: Double
    ): List<HistogramBucket> {
        val query = MatchQuery.of { m -> m.field(searchField).query(searchText) }._toQuery()
        val response = elasticsearchClient.search({ b ->
            b.index(indexName).size(0).query(query)
                .aggregations(aggsKey) { a -> a.histogram { h -> h.field(aggsField).interval(intervalValue) } }
        }, Void::class.java)

        return response.aggregations()[aggsKey]?.histogram()?.buckets()?.array() ?: emptyList()
    }

    @Throws(IOException::class)
    fun <T> matchAllQuery(
        indexName: String,
        sortedField: String,
        fromIndex: Int,
        pageSize: Int,
        isDesc: Boolean,
        clazz: Class<T>
    ): List<T> {
        val response = elasticsearchClient.search({ s ->
            s.index(indexName)
                .query { q -> q.matchAll { t -> t } }
                .from(fromIndex).size(pageSize)
                .sort { f ->
                    f.field { o ->
                        o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc)
                    }
                }
        }, clazz)
        return getSources(response)
    }

    @Throws(IOException::class)
    fun <T> matchQuery(
        indexName: String, searchText: String, searchField: String, sortedField: String,
        fromIndex: Int, pageSize: Int, isDesc: Boolean, clazz: Class<T>
    ): List<T> {
        val response = elasticsearchClient.search({ s ->
            s.index(indexName)
                .query { q -> q.match { t -> t.field(searchField).query(searchText) } }
                .from(fromIndex).size(pageSize)
                .sort { f ->
                    f.field { o ->
                        o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc)
                    }
                }
        }, clazz)
        return getSources(response)
    }

    @Throws(IOException::class)
    fun <T> multiMatchQuery(
        indexName: String, searchText: String, searchFields: List<String>, sortedField: String,
        fromIndex: Int, pageSize: Int, isDesc: Boolean, clazz: Class<T>
    ): List<T> {
        val response = elasticsearchClient.search({ s ->
            s.index(indexName)
                .query { q -> q.multiMatch { t -> t.fields(searchFields).query(searchText) } }
                .from(fromIndex).size(pageSize)
                .sort { f ->
                    f.field { o ->
                        o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc)
                    }
                }
        }, clazz)
        return getSources(response)
    }

    @Throws(IOException::class)
    fun <T> matchPhrasePrefixQuery(
        indexName: String, searchText: String, searchField: String, sortedField: String,
        fromIndex: Int, pageSize: Int, isDesc: Boolean, clazz: Class<T>
    ): List<T> {
        val response = elasticsearchClient.search({ s ->
            s.index(indexName)
                .query { q -> q.matchPhrasePrefix { t -> t.field(searchField).query(searchText) } }
                .from(fromIndex).size(pageSize)
                .sort { f ->
                    f.field { o ->
                        o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc)
                    }
                }
        }, clazz)
        return getSources(response)
    }

    @Throws(IOException::class)
    fun <T> idsQuery(
        indexName: String, searchTexts: List<String>, sortedField: String, fromIndex: Int,
        pageSize: Int, isDesc: Boolean, clazz: Class<T>
    ): List<T> {
        val response = elasticsearchClient.search({ s ->
            s.index(indexName)
                .query { q -> q.ids { t -> t.values(searchTexts) } }
                .from(fromIndex).size(pageSize)
                .sort { f ->
                    f.field { o ->
                        o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc)
                    }
                }
        }, clazz)
        return getSources(response)
    }

    @Throws(IOException::class)
    fun <T> termQuery(
        indexName: String, searchText: String, searchField: String, sortedField: String,
        fromIndex: Int, pageSize: Int, isDesc: Boolean, clazz: Class<T>
    ): List<T> {
        val response = elasticsearchClient.search({ s ->
            s.index(indexName)
                .query { q -> q.term { t -> t.field(searchField).value(searchText) } }
                .from(fromIndex).size(pageSize)
                .sort { f ->
                    f.field { o ->
                        o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc)
                    }
                }
        }, clazz)
        return getSources(response)
    }

    @Throws(IOException::class)
    fun <T> fuzzyQuery(
        indexName: String, searchText: String, searchField: String, sortedField: String,
        fromIndex: Int, pageSize: Int, isDesc: Boolean, clazz: Class<T>
    ): List<T> {
        val response = elasticsearchClient.search({ s ->
            s.index(indexName)
                .query { q -> q.fuzzy { t -> t.field(searchField).value(searchText) } }
                .from(fromIndex).size(pageSize)
                .sort { f ->
                    f.field { o ->
                        o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc)
                    }
                }
        }, clazz)
        return getSources(response)
    }

    @Throws(IOException::class)
    fun <T> rangeQuery(
        indexName: String, searchField: String, gte: String?, lte: String?, sortedField: String,
        fromIndex: Int, pageSize: Int, isDesc: Boolean, clazz: Class<T>
    ): List<T> {
        // val response = elasticsearchClient.search({ s ->
        //     s.index(indexName)
        //         .query { q -> q.range { t ->
        //             t.field(searchField)
        //                 .gte(gte?.let { JsonData.of(it) })
        //                 .lte(lte?.let { JsonData.of(it) })
        //         } }
        //         .from(fromIndex).size(pageSize)
        //         .sort { f -> f.field { o -> o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc) } }
        // }, clazz)
        // return getSources(response)

        return listOf()
    }

    @Throws(IOException::class)
    fun <T> wildcardQuery(
        indexName: String, searchText: String, searchField: String, sortedField: String,
        fromIndex: Int, pageSize: Int, isDesc: Boolean, clazz: Class<T>
    ): List<T> {
        val response = elasticsearchClient.search({ s ->
            s.index(indexName)
                .query { q -> q.wildcard { t -> t.field(searchField).value(searchText) } }
                .from(fromIndex).size(pageSize)
                .sort { f ->
                    f.field { o ->
                        o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc)
                    }
                }
        }, clazz)
        return getSources(response)
    }

    @Throws(IOException::class)
    fun <T> constantScoreQuery(
        indexName: String, searchText: String, searchField: String, boost: Float,
        sortedField: String, fromIndex: Int, pageSize: Int, isDesc: Boolean, clazz: Class<T>
    ): List<T> {
        val query = ConstantScoreQuery.of { c ->
            c.filter(TermQuery.of { t -> t.field(searchField).value(searchText) }._toQuery()).boost(boost)
        }._toQuery()
        val response = elasticsearchClient.search({ s ->
            s.index(indexName).query(query)
                .from(fromIndex).size(pageSize)
                .sort { f ->
                    f.field { o ->
                        o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc)
                    }
                }
        }, clazz)
        return getSources(response)
    }

    @Throws(IOException::class)
    fun <T> disMaxQuery(
        indexName: String, queries: List<Query>, boost: Float, tieBreaker: Double,
        sortedField: String, fromIndex: Int, pageSize: Int, isDesc: Boolean, clazz: Class<T>
    ): List<T> {
        val response = elasticsearchClient.search({ s ->
            s.index(indexName)
                .query { q -> q.disMax { d -> d.queries(queries).boost(boost).tieBreaker(tieBreaker) } }
                .from(fromIndex).size(pageSize)
                .sort { f ->
                    f.field { o ->
                        o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc)
                    }
                }
        }, clazz)
        return getSources(response)
    }

    @Throws(IOException::class)
    fun <T> queryStringQuery(
        indexName: String, searchText: String, sortedField: String, fromIndex: Int,
        pageSize: Int, isDesc: Boolean, clazz: Class<T>
    ): List<T> {
        val response = elasticsearchClient.search({ s ->
            s.index(indexName)
                .query { q -> q.queryString { qs -> qs.query(searchText) } }
                .from(fromIndex).size(pageSize)
                .sort { f ->
                    f.field { o ->
                        o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc)
                    }
                }
        }, clazz)
        return getSources(response)
    }

    @Throws(IOException::class)
    fun <T> spanFirstQuery(
        indexName: String, searchText: String, searchField: String, end: Int,
        sortedField: String, fromIndex: Int, pageSize: Int, isDesc: Boolean, clazz: Class<T>
    ): List<T> {
        val response = elasticsearchClient.search({ s ->
            s.index(indexName).query { q ->
                q.spanFirst { sf ->
                    sf.match { m ->
                        m.spanTerm { st ->
                            st.field(searchField).value(searchText)
                        }
                    }.end(end)
                }
            }
                .from(fromIndex).size(pageSize)
                .sort { f ->
                    f.field { o ->
                        o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc)
                    }
                }
        }, clazz)
        return getSources(response)
    }

    @Throws(IOException::class)
    fun <T> spanTermQuery(
        indexName: String, searchText: String, searchField: String, sortedField: String,
        fromIndex: Int, pageSize: Int, isDesc: Boolean, clazz: Class<T>
    ): List<T> {
        val response = elasticsearchClient.search({ s ->
            s.index(indexName).query { q -> q.spanTerm { st -> st.field(searchField).value(searchText) } }
                .from(fromIndex).size(pageSize)
                .sort { f ->
                    f.field { o ->
                        o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc)
                    }
                }
        }, clazz)
        return getSources(response)
    }

    @Throws(IOException::class)
    fun <T> boolQuery(
        indexName: String, queries: List<Query>, sortedField: String, fromIndex: Int,
        pageSize: Int, isDesc: Boolean, clazz: Class<T>
    ): List<T> {
        val response = elasticsearchClient.search({ s ->
            s.index(indexName).query { q -> q.bool { b -> b.must(queries) } }
                .from(fromIndex).size(pageSize)
                .sort { f ->
                    f.field { o ->
                        o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc)
                    }
                }
        }, clazz)
        return getSources(response)
    }

    @Throws(IOException::class)
    fun <T> nestedQuery(
        indexName: String, path: String, query: Query, childScoreMode: ChildScoreMode,
        sortedField: String, fromIndex: Int, pageSize: Int, isDesc: Boolean, clazz: Class<T>
    ): List<T> {
        val response = elasticsearchClient.search({ s ->
            s.index(indexName).query { q -> q.nested { n -> n.path(path).query(query).scoreMode(childScoreMode) } }
                .from(fromIndex).size(pageSize)
                .sort { f ->
                    f.field { o ->
                        o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc)
                    }
                }
        }, clazz)
        return getSources(response)
    }

    @Throws(IOException::class)
    fun <T> highlightQuery(
        indexName: String, query: Query, highlightField: String, preTags: String, postTags: String,
        sortedField: String, fromIndex: Int, pageSize: Int, isDesc: Boolean, clazz: Class<T>
    ): List<Map<String, List<String>>> {
        val response = elasticsearchClient.search({ s ->
            s.index(indexName)
                .query(query)
                .highlight { h ->
                    // Elasticsearch 9.x highlight fields API - 使用 NamedValue
                    h.fields(
                        co.elastic.clients.util.NamedValue.of(
                            highlightField,
                            co.elastic.clients.elasticsearch.core.search.HighlightField.of { hf ->
                                hf.preTags(listOf(preTags)).postTags(listOf(postTags))
                            }
                        )
                    )
                }
                .from(fromIndex).size(pageSize)
                .sort { f ->
                    f.field { o ->
                        o.field(sortedField).order(if (isDesc) SortOrder.Desc else SortOrder.Asc)
                    }
                }
        }, clazz)
        return getHighlights(response)
    }
}

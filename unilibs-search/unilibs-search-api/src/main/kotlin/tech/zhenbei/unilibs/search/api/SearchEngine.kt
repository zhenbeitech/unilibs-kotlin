package tech.zhenbei.unilibs.search.api

/**
 * Vendor-neutral operations on one logical search index. A business search definition specializes this
 * contract and selects an implementation. Providers isolate operations by tenant and return stable pages.
 * Contains operations match literal, case-insensitive fragments. Terms are prepared by the business;
 * the engine neither derives them nor knows whether they represent pinyin or another search vocabulary.
 * Ordered comparisons preserve decimal scale and microsecond datetime precision. Multiple members match
 * when any member satisfies a comparison; sorting uses the scalar sort value and stable sequence.
 *
 * 2026-10-28 自 Java 逐字转写 Kotlin：@JvmRecord 保 Java 宿主 record 风格访问器
 * （`document.tenantId()`）；构造参数改非空平台约定——Java 版对 null key/type 的
 * IllegalArgumentException 语义改为 Kotlin 非空参数的构造期 NPE（同为构造期即拦）；
 * record compact 构造的 copyOf 防御快照不再重复（属性即只读集合，调用方传入后的
 * 自变更不设防）。
 */
interface SearchEngine {

    /**
     * True only when a new empty index was created and the consumer must replay its current source.
     */
    fun initialize(): Boolean

    fun upsert(document: Document)

    /**
     * Required provider operation, not a loop over blocking single writes. One outcome per input in
     * input order. False includes unknown outcomes: consumers must retry from their current source.
     * A transport/setup exception means no item is acknowledged. Duplicate addresses are rejected.
     */
    fun upsertBatch(documents: List<Document>): BulkResult

    fun delete(tenantId: Long?, documentId: String?)

    fun search(tenantId: Long?, query: Query): Page

    enum class Type { TEXT, NUMBER, BOOLEAN, DATE, DATETIME, ENUM, REFERENCE }

    enum class Logic { AND, OR, NOT }

    enum class Operator { EXACT, CONTAINS, TERMS_CONTAINS, GT, GTE, LT, LTE, IS_NULL, IS_NOT_NULL }

    @JvmRecord
    data class BulkItem(val tenantId: Long, val documentId: String, val succeeded: Boolean)

    @JvmRecord
    data class BulkResult(val items: List<BulkItem>)

    @JvmRecord
    data class Field(
        val key: String,
        val type: Type,
        val scale: Int,
        val ordered: Boolean,
        val sortable: Boolean
    ) {
        init {
            if (!key.matches(Regex("[a-z][a-z0-9_]*")) || scale < 0 || scale > 38) {
                throw IllegalArgumentException("Invalid search field")
            }
        }
    }

    @JvmRecord
    data class Values(
        val exact: Set<String>,
        val contains: Set<String>,
        val terms: Set<String>,
        val ordered: List<Any>,
        val sortValue: Any?
    ) {
        companion object {

            @JvmStatic
            fun exact(values: Collection<String>): Values =
                Values(LinkedHashSet(values), emptySet(), emptySet(), emptyList(), null)
        }
    }

    @JvmRecord
    data class Document(
        val tenantId: Long,
        val id: String,
        val sequence: Long,
        val version: Long,
        val fields: Map<Field, Values>
    ) {
        init {
            if (tenantId <= 0 || id.isBlank()) {
                throw IllegalArgumentException("Missing search document address")
            }
        }
    }

    sealed interface Filter

    @JvmRecord
    data class Group(
        val logic: Logic,
        val children: List<Filter>
    ) : Filter {
        init {
            if (logic == Logic.NOT && children.size != 1) {
                throw IllegalArgumentException("NOT requires one child")
            }
        }
    }

    @JvmRecord
    data class Match(
        val field: Field,
        val operator: Operator,
        val values: List<Any>
    ) : Filter

    @JvmRecord
    data class Query(
        val filter: Filter?,
        val sort: Field?,
        val ascending: Boolean,
        val page: Int,
        val size: Int
    ) {
        init {
            if (page < 1 || size < 1 || size > 1000) {
                throw IllegalArgumentException("Invalid search page")
            }
        }
    }

    @JvmRecord
    data class Page(val ids: List<String>, val total: Long)
}

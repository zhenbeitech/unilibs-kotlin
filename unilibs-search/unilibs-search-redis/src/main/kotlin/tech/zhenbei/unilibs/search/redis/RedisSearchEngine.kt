package tech.zhenbei.unilibs.search.redis

import tech.zhenbei.unilibs.search.api.SearchEngine
import tech.zhenbei.unilibs.search.api.SearchEngine.BulkItem
import tech.zhenbei.unilibs.search.api.SearchEngine.BulkResult
import tech.zhenbei.unilibs.search.api.SearchEngine.Document
import tech.zhenbei.unilibs.search.api.SearchEngine.Field
import tech.zhenbei.unilibs.search.api.SearchEngine.Filter
import tech.zhenbei.unilibs.search.api.SearchEngine.Group
import tech.zhenbei.unilibs.search.api.SearchEngine.Logic
import tech.zhenbei.unilibs.search.api.SearchEngine.Match
import tech.zhenbei.unilibs.search.api.SearchEngine.Operator
import tech.zhenbei.unilibs.search.api.SearchEngine.Page
import tech.zhenbei.unilibs.search.api.SearchEngine.Query
import tech.zhenbei.unilibs.search.api.SearchEngine.Type

import io.lettuce.core.RedisFuture
import io.lettuce.core.cluster.api.async.RedisClusterAsyncCommands
import io.lettuce.core.codec.ByteArrayCodec
import io.lettuce.core.output.CommandOutput
import io.lettuce.core.output.IntegerOutput
import io.lettuce.core.output.NestedMultiOutput
import io.lettuce.core.output.StatusOutput
import io.lettuce.core.protocol.CommandArgs
import org.springframework.data.redis.core.RedisCallback
import org.springframework.data.redis.core.StringRedisTemplate
import tools.jackson.core.JacksonException
import tools.jackson.databind.json.JsonMapper
import java.math.BigDecimal
import java.math.BigInteger
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.ArrayList
import java.util.Collections
import java.util.HashSet
import java.util.LinkedHashMap
import java.util.Locale
import java.util.concurrent.CancellationException
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.function.Supplier

/**
 * Redis Search + JSON adapter. One namespace per business index; no source repositories, cryptography or domain policies.
 *
 * 2026-10-28 自 Java 逐字转写 Kotlin（@JvmStatic literal 保 Java 宿主静态调用；
 * command/expression 原 package-private 改 internal，同模块测试可覆写/直调）。
 */
open class RedisSearchEngine(
    // 供应方可空：未接 Redis 的宿主（如纯表达式测试桩）可供应 null，取用点统一拦
    private val redis: Supplier<StringRedisTemplate?>,
    namespace: String
) : SearchEngine {

    init {
        if (!namespace.matches(Regex("[a-zA-Z0-9:_-]+"))) {
            throw IllegalArgumentException("Invalid search namespace")
        }
    }

    private val index: String = namespace + ":search:v1"

    private val documentPrefix: String = namespace + ":document:v1:"

    private val schema = HashSet<String>()

    @Synchronized
    override fun initialize(): Boolean {
        try {
            command("FT.INFO", listOf(index))
            return false
        } catch (ex: RuntimeException) {
            if (!message(ex).contains("unknown index") && !message(ex).contains("no such index") &&
                !message(ex).contains("index not found")
            ) throw ex
        }

        schema.clear()

        try {
            command(
                "FT.CREATE", listOf(
                    index, "ON", "JSON", "PREFIX", "1", documentPrefix, "SCHEMA",
                    "$.tenant", "AS", "tenant", "TAG",
                    "$.present[*]", "AS", "present", "TAG",
                    "$.entity_sort", "AS", "entity_sort", "TAG", "SORTABLE", "UNF"
                )
            )

            return true
        } catch (ex: RuntimeException) {
            if (!message(ex).contains("index already exists")) throw ex
            return false
        }
    }

    override fun delete(tenant: Long?, documentId: String?) {
        command("DEL", listOf(key(tenant, documentId)))
    }

    override fun upsert(source: Document) {
        val result = upsertBatch(listOf(source))
        if (!result.items.first().succeeded) throw IllegalStateException("Search document write was not acknowledged")
    }

    override fun upsertBatch(documents: List<Document>): BulkResult {
        val inputs = documents.toList()
        if (inputs.isEmpty()) return BulkResult(emptyList())
        val addresses = HashSet<String>()
        val payloads = ArrayList<List<String>>()
        for (document in inputs) {
            val address = key(document.tenantId, document.id)
            if (!addresses.add(address)) throw IllegalArgumentException("Duplicate search document address")
            payloads.add(listOf(address, "$", encode(document)))
        }
        val template = redis.get()
            ?: throw IllegalStateException("Redis Search is required for search operations")
        return try {
            template.execute(RedisCallback<BulkResult> { connection ->
                val nativeCommands = connection.nativeConnection as? RedisClusterAsyncCommands<*, *>
                    ?: throw IllegalStateException("Search requires the configured Lettuce Redis client")

                @Suppress("UNCHECKED_CAST")
                val commands = nativeCommands as RedisClusterAsyncCommands<ByteArray, ByteArray>
                val codec = ByteArrayCodec.INSTANCE
                val pending = ArrayList<RedisFuture<String>>()
                // Pipeline: dispatch the entire batch before waiting for any response. Never change
                // autoFlushCommands on Spring's shared native connection.
                for (payload in payloads) {
                    val args = CommandArgs(codec)
                    payload.forEach { value -> args.add(value.toByteArray(StandardCharsets.UTF_8)) }
                    pending.add(
                        commands.dispatch(
                            { "JSON.SET".toByteArray(StandardCharsets.US_ASCII) },
                            StatusOutput(codec), args
                        )
                    )
                }
                val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
                val outcomes = ArrayList<BulkItem>()
                for (i in pending.indices) {
                    var succeeded = false
                    try {
                        val future = pending[i]
                        succeeded = "OK" == (
                            if (future.isDone) future.get()
                            else future.get(maxOf(1L, deadline - System.nanoTime()), TimeUnit.NANOSECONDS)
                            )
                    } catch (ex: InterruptedException) {
                        Thread.currentThread().interrupt()
                    } catch (ex: ExecutionException) {
                        // A rejected/unknown item remains independently retryable; subsequent replies
                        // must still be inspected so successful writes can be acknowledged.
                    } catch (ex: TimeoutException) {
                    } catch (ex: CancellationException) {
                    }
                    val source = inputs[i]
                    outcomes.add(BulkItem(source.tenantId, source.id, succeeded))
                }
                BulkResult(outcomes)
            })
        } catch (ex: RuntimeException) {
            throw unavailable(ex)
        }
    }

    private fun encode(source: Document): String {
        val document = LinkedHashMap<String, Any>()
        document["tenant"] = source.tenantId.toString()
        document["version"] = source.version
        document["entity_sort"] = "%020d".format(Locale.ROOT, source.sequence)
        document["present"] = source.fields.keys.map { it.key }
        source.fields.forEach { (field, values) ->
            ensureField(field)
            val f = field.key
            document[f + "e"] = values.exact.map { literal(it) }
            document[f + "c"] = values.contains.map { literal(it) }
            document[f + "t"] = values.terms.map { literal(it) }
            if (values.ordered.isNotEmpty()) {
                val ordered = values.ordered.map { orderKey(it, field) }
                val min = Collections.min(ordered)
                val max = Collections.max(ordered)
                for (part in 0 until 3) {
                    document[f + "min" + part] = min.substring(part * 13, (part + 1) * 13).toLong()
                    document[f + "max" + part] = max.substring(part * 13, (part + 1) * 13).toLong()
                }
            }
            val sortValue = values.sortValue
            if (field.sortable && sortValue != null) document[f + "s"] =
                (if (field.ordered) orderKey(sortValue, field) else sortValue.toString().lowercase(Locale.ROOT)) +
                    "\u0001" + "%020d".format(Locale.ROOT, source.sequence)
        }
        return try {
            JSON.writeValueAsString(document)
        } catch (ex: JacksonException) {
            throw IllegalStateException("Cannot encode search document", ex)
        }
    }

    override fun search(tenant: Long?, query: Query): Page {
        if (tenant == null || tenant <= 0) throw IllegalArgumentException("Missing search tenant")
        val filter = expression(query.filter)
        val expr = "@tenant:{$tenant}" + if (filter == "*") "" else " ($filter)"

        val sort = query.sort
        sort?.let { ensureField(it) }

        val args = ArrayList(
            listOf(
                index, expr, "NOCONTENT", "SORTBY",
                if (sort == null) "entity_sort" else sort.key + "s",
                if (query.ascending) "ASC" else "DESC",
                "LIMIT", ((query.page - 1).toLong() * query.size).toString(),
                query.size.toString(), "DIALECT", "2"
            )
        )

        val raw = command("FT.SEARCH", args)
        val ids = ArrayList<String>()
        val total: Long

        val response = raw as? List<*>
        if (response != null && response.isNotEmpty() && string(response.first()).matches(DIGITS)) {
            total = string(response.first()).toLong()
            for (i in 1 until response.size) ids.add(documentId(tenant, string(response[i])))
        } else {
            // Lettuce negotiates RESP3 with current Redis; Search returns a map in that protocol.
            val mapResponse = map(raw)
            total = string(mapResponse["total_results"]).toLong()
            val warning = mapResponse["warning"]

            if (warning is List<*> && warning.isNotEmpty()) {
                throw IllegalStateException("Redis Search returned incomplete results")
            }

            val results = mapResponse["results"] as? List<*>
                ?: throw IllegalStateException("Invalid Redis Search results")

            for (item in results) ids.add(documentId(tenant, string(map(item)["id"])))
        }

        return Page(ids, total)
    }

    private fun documentId(tenant: Long, key: String): String {
        val prefix = documentPrefix + tenant + ":"

        if (!key.startsWith(prefix) || key.length == prefix.length) {
            throw IllegalStateException("Invalid search document address")
        }

        return key.substring(prefix.length)
    }

    private fun map(value: Any?): LinkedHashMap<String, Any?> {
        val result = LinkedHashMap<String, Any?>()

        if (value is Map<*, *>) {
            for (entry in value) result[string(entry.key)] = entry.value
            return result
        }

        val entries = value as? List<*> ?: throw IllegalStateException("Invalid Redis Search response")
        if (entries.size % 2 != 0) throw IllegalStateException("Invalid Redis Search response")

        var i = 0
        while (i < entries.size) {
            result[string(entries[i])] = entries[i + 1]
            i += 2
        }

        return result
    }

    internal fun expression(filter: Filter?): String {
        if (filter == null) return "*"
        if (filter is Group) {
            if (filter.children.isEmpty()) return "*"
            val expressions = filter.children.map { expression(it) }

            if (filter.logic == Logic.NOT) {
                return if (expressions.first() == "*") "@tenant:{__none__}" else "-(${expressions.first()})"
            }

            if (filter.logic == Logic.OR && expressions.contains("*")) return "*"

            val parts = expressions.filter { it != "*" }.map { "($it)" }

            return if (parts.isEmpty()) "*" else parts.joinToString(if (filter.logic == Logic.OR) " | " else " ")
        }

        val match = filter as Match
        val field = match.field
        ensureField(field)
        val f = field.key

        return when (match.operator) {
            Operator.IS_NULL -> "-@present:{$f}"
            Operator.IS_NOT_NULL -> "@present:{$f}"
            Operator.EXACT ->
                "@${f}e:{" + match.values.map { literal(it) }.joinToString("|") + "}"

            Operator.CONTAINS -> "@${f}c:{*${literal(match.values.first())}*}"

            Operator.TERMS_CONTAINS ->
                "@${f}t:{" + match.values.joinToString("|") { "*${literal(it)}*" } + "}"

            Operator.GT, Operator.GTE, Operator.LT, Operator.LTE -> range(match)
        }
    }

    private fun range(match: Match): String {
        val greater = match.operator == Operator.GT || match.operator == Operator.GTE
        val inclusive = match.operator == Operator.GTE || match.operator == Operator.LTE

        val ordered = orderKey(match.values.first(), match.field)
        val prefix = match.field.key + if (greater) "max" else "min"

        val alternatives = ArrayList<String>()
        val equal = ArrayList<String>()

        for (i in 0 until 3) {
            val v = ordered.substring(i * 13, (i + 1) * 13).toLong().toString()
            val f = "@$prefix$i"
            val includeEqual = inclusive && i == 2
            val comparison =
                if (greater) (if (includeEqual) v else "($v") + " +inf" else "-inf " + (if (includeEqual) v else "($v")
            val branch = ArrayList(equal)
            branch.add("$f:[$comparison]")
            alternatives.add("(" + branch.joinToString(" ") + ")")
            equal.add("$f:[$v $v]")
        }

        return "(" + alternatives.joinToString(" | ") + ")"
    }

    @Synchronized
    private fun ensureField(field: Field) {
        val f = field.key
        addField(f + "e", "TAG", true, false)
        addField(f + "c", "TAG", true, false)
        addField(f + "t", "TAG", true, false)

        if (field.ordered) for (part in 0 until 3) {
            addField(f + "min" + part, "NUMERIC", false, false)
            addField(f + "max" + part, "NUMERIC", false, false)
        }

        if (field.sortable) addField(f + "s", "TAG", false, true)
    }

    private fun addField(field: String, type: String, array: Boolean, sortable: Boolean) {
        if (!field.matches(FIELD_KEY)) throw IllegalArgumentException("Invalid search field")
        if (schema.contains(field)) return
        val args = ArrayList(
            listOf(index, "SCHEMA", "ADD", "$.$field" + if (array) "[*]" else "", "AS", field, type)
        )

        if (sortable) {
            args.add("SORTABLE")
            args.add("UNF")
        }

        try {
            command("FT.ALTER", args)
        } catch (ex: RuntimeException) {
            if (!message(ex).contains("duplicate") && !message(ex).contains("already exists")) throw ex
        }

        schema.add(field)
    }

    private fun key(tenant: Long?, documentId: String?): String {
        if (tenant == null || tenant <= 0 || documentId == null || documentId.isBlank()) {
            throw IllegalArgumentException("Missing search document address")
        }

        return documentPrefix + tenant + ":" + documentId
    }

    internal open fun command(name: String, args: List<String>): Any? {
        val template = redis.get()
            ?: throw IllegalStateException("Redis Search is required for search operations")

        return try {
            template.execute(RedisCallback<Any?> { connection ->
                // Module commands need explicit response decoders; a generic raw command defaults to a scalar.
                val nativeCommands = connection.nativeConnection as? RedisClusterAsyncCommands<*, *>
                    ?: throw IllegalStateException("Search requires the configured Lettuce Redis client")

                @Suppress("UNCHECKED_CAST")
                val commands = nativeCommands as RedisClusterAsyncCommands<ByteArray, ByteArray>
                val codec = ByteArrayCodec.INSTANCE
                val arguments = CommandArgs(codec)
                args.forEach { value -> arguments.add(value.toByteArray(StandardCharsets.UTF_8)) }
                val output: CommandOutput<ByteArray, ByteArray, *> = when (name) {
                    "FT.SEARCH", "FT.INFO" -> NestedMultiOutput(codec)
                    "DEL" -> IntegerOutput(codec)
                    else -> StatusOutput(codec)
                }

                try {
                    commands.dispatch({ name.toByteArray(StandardCharsets.US_ASCII) }, output, arguments)
                        .get(5, TimeUnit.SECONDS)
                } catch (ex: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw IllegalStateException("Search interrupted", ex)
                } catch (ex: Exception) {
                    throw IllegalStateException("Search command failed", ex)
                }
            })
        } catch (ex: RuntimeException) {
            throw unavailable(ex)
        }
    }

    companion object {

        private val JSON = JsonMapper.builder().findAndAddModules().build()

        private val DIGITS = Regex("[0-9]+")

        private val FIELD_KEY = Regex("[a-z][a-z0-9_]*")

        @JvmStatic
        fun literal(value: Any): String {
            val encoded = StringBuilder()
            value.toString().lowercase(Locale.ROOT).codePoints().forEach { c ->
                encoded.append('x').append("%06x".format(Locale.ROOT, c))
            }

            return encoded.toString()
        }

        internal fun orderKey(value: Any, field: Field): String {
            val integer: BigInteger = when (field.type) {
                Type.DATE -> BigInteger.valueOf(LocalDate.parse(value.toString()).toEpochDay())

                Type.DATETIME -> {
                    val time = LocalDateTime.parse(value.toString())
                    BigInteger.valueOf(time.toEpochSecond(ZoneOffset.UTC))
                        .multiply(BigInteger.valueOf(1_000_000L))
                        .add(BigInteger.valueOf((time.nano / 1000).toLong()))
                }

                Type.NUMBER -> BigDecimal(value.toString()).movePointRight(field.scale)
                    .toBigIntegerExact()

                else -> throw IllegalArgumentException("Search field has no numeric order")
            }

            val offset = BigInteger.TEN.pow(38)

            if (integer.abs().compareTo(offset) >= 0) {
                throw IllegalArgumentException("Search value exceeds numeric bounds")
            }

            return "%039d".format(Locale.ROOT, integer.add(offset))
        }

        private fun unavailable(cause: Exception): IllegalStateException =
            IllegalStateException("Redis Search unavailable; requires Redis Search and JSON capabilities", cause)

        private fun message(ex: Throwable): String {
            val s = StringBuilder()
            var e: Throwable? = ex
            while (e != null) {
                s.append(' ').append(e.message)
                e = e.cause
            }

            return s.toString().lowercase(Locale.ROOT)
        }

        private fun string(value: Any?): String =
            if (value is ByteArray) String(value, StandardCharsets.UTF_8) else value?.toString() ?: ""
    }
}

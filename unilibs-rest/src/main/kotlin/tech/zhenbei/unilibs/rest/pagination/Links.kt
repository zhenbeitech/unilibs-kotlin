package tech.zhenbei.unilibs.rest.pagination

import java.net.URI
import java.net.URLEncoder
import kotlin.math.ceil

/**
 * Link 头生成（RFC 8288 Web Linking，REST 标准 §四.4 可选叠加件；对齐
 * unilibs-go/rest pagination 的 Links/CursorLink）：信封照常出网、仍是权威
 * 分页元数据，Link 头由出网方在 HTTP 边界自选注入——客户端可免拼 URL 直接
 * 沿 rel 导航。本件零宿主耦合：base 必须是当前请求的完整 URL（含既有 query；
 * 其中的 page/size（或 cursor）参数被替换，其余参数原样保留），外部地址由
 * 出网方按 X-Forwarded-* 重组后传入。
 */
object Links {

    private const val REL_NEXT = "next"

    /**
     * 生成 offset 形态的 Link 头值：rel 全套 first/prev/next/last（顺序即导
     * 航序），各 rel 仅在目标页存在且 ≠ 当前页时输出——首页无 first/prev、
     * 末页无 next/last；单页结果、total ≤ 0、page 越界或 base 非法 → 空串
     * （= 不注入，与 Go 形态对齐）。
     */
    @JvmStatic
    fun of(base: String, page: Int, size: Int, total: Long): String {
        if (size <= 0) return ""
        val pages = ceil(total.toDouble() / size).toLong()
        val current = page.toLong()
        if (pages <= 1 || current < 1 || current > pages) return ""
        val targets = buildList {
            if (current != 1L) {
                add("first" to 1L)
                add("prev" to current - 1)
            }
            if (current != pages) {
                add("next" to current + 1)
                add("last" to pages)
            }
        }
        if (targets.isEmpty()) return ""
        val rendered = targets.map { (rel, target) -> linkOf(base, size, rel, target) }
        // base 非法任一 rel 重组失败 → 整体不注入（避免出「,,」残串）
        return if (rendered.any { it == null }) "" else rendered.joinToString(", ") { it!! }
    }

    /**
     * 生成 cursor 形态的 Link 头值（仅 rel="next"——游标无 first/prev/last
     * 语义，历史向导航由客户端自理）；nextCursor 为空（已到底）或 base 非法
     * → 空串（= 不注入）。
     */
    @JvmStatic
    fun cursor(base: String, nextCursor: String): String {
        if (nextCursor.isBlank()) return ""
        val url = withReplacedQuery(base) { it["cursor"] = nextCursor } ?: return ""
        return "<$url>; rel=\"$REL_NEXT\""
    }

    private fun linkOf(base: String, size: Int, rel: String, target: Long): String? {
        val url = withReplacedQuery(base) {
            it["page"] = target.toString()
            it["size"] = size.toString()
        } ?: return null
        return "<$url>; rel=\"$rel\""
    }

    /**
     * base 的 query 参数表替换（保留其余参数，键序按编码规范重排——与 Go
     * url.Values.Encode 同为字典序）。base 非 URL 可解析形态返回 null。
     */
    private inline fun withReplacedQuery(base: String, transform: (MutableMap<String, String>) -> Unit): String? {
        return try {
            val uri = URI(base)
            val params = LinkedHashMap<String, String>()
            uri.rawQuery?.takeIf { it.isNotBlank() }
                ?.split('&')
                ?.filter { it.isNotEmpty() }
                ?.forEach { pair ->
                    val i = pair.indexOf('=')
                    if (i > 0) {
                        params[decode(pair.substring(0, i))] = decode(pair.substring(i + 1))
                    }
                }
            transform(params)
            val query = params.entries
                .sortedBy { it.key }
                .joinToString("&") { (k, v) -> "${encode(k)}=${encode(v)}" }
            val sb = StringBuilder()
            uri.scheme?.let { sb.append(it).append(':') }
            uri.rawAuthority?.let { sb.append("//").append(it) }
            sb.append(uri.rawPath ?: "")
            if (query.isNotEmpty()) {
                sb.append('?').append(query)
            }
            uri.rawFragment?.let { sb.append('#').append(it) }
            sb.toString()
        } catch (_: Exception) {
            null
        }
    }

    /** query 值编解码（空格与 Go url.QueryEscape 同为 + 形态）。 */
    private fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8)

    private fun decode(value: String): String =
        java.net.URLDecoder.decode(value, Charsets.UTF_8)
}

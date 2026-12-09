package tech.zhenbei.unilibs.rest.pagination

import tools.jackson.databind.json.JsonMapper
import java.util.Base64

/**
 * cursor 过期/非法（标准 §四.5 定标 400 invalid cursor 的错误形态——
 * [CursorCodec.decode] 一切失败归一到这里，HTTP 边界映射 400：不自动降级、
 * 不静默回首页，客户端重新拉首页）。
 */
class InvalidCursorException : RuntimeException("invalid cursor")

/**
 * 不透明 cursor 的版本化编解码（标准 §四.5；对齐 unilibs-go/rest pagination
 * 的 EncodeCursor/DecodeCursor）：JSON + URL-safe base64 无填充，可直接进
 * query。生成/取值语义（排序键从当前页末行取）由资源端点接线；客户端禁止
 * 解析 cursor。
 *
 * 载荷 `{v: 版本号, k: 排序键取值序列}`——V 变更即破坏 cursor 兼容，解码侧
 * 拒识旧版（过期即 400 invalid cursor，正是 §四.5 的最小语义）。键值可为
 * 字符串/数值/布尔；解码后数值回读为 Number（资源侧按自身排序键型重定型后
 * 使用，本件只管往返不丢形状）。
 */
object CursorCodec {

    private const val VERSION = 1

    private val mapper: JsonMapper = JsonMapper.builder().build()

    /** 把排序键取值序列编码为不透明 cursor。 */
    @JvmStatic
    fun encode(keyValues: List<Any?>): String {
        val payload = linkedMapOf<String, Any?>("v" to VERSION, "k" to keyValues)
        val bytes = mapper.writeValueAsBytes(payload)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    /**
     * 把不透明 cursor 解回排序键取值序列。一切失败（非 base64/内容损坏/版本
     * 不识/空串/键序列缺失）归一为 [InvalidCursorException]（400 invalid
     * cursor，不降级不回首页）。
     */
    @JvmStatic
    fun decode(cursor: String): List<Any?> {
        if (cursor.isBlank()) throw InvalidCursorException()
        val bytes = try {
            Base64.getUrlDecoder().decode(cursor)
        } catch (_: IllegalArgumentException) {
            throw InvalidCursorException()
        }
        val payload = try {
            @Suppress("UNCHECKED_CAST")
            mapper.readValue(bytes, Map::class.java) as Map<String, Any?>
        } catch (_: Exception) {
            throw InvalidCursorException()
        }
        if (payload["v"] != VERSION) throw InvalidCursorException()
        @Suppress("UNCHECKED_CAST")
        val keys = payload["k"] as? List<Any?> ?: throw InvalidCursorException()
        return keys
    }
}

/**
 * 守卫标准 §四.5 MUST（R5 定标）：排序 selector 列表必须含唯一列兜底（如
 * `sort=created_at,-id`——纯并列键翻页丢/重记录）。[selectors] 是端点生效的
 * 排序 selector 序列；[unique] 是该资源的唯一列 selector（如 "id"）。命中任
 * 一唯一列即通过；未命中或 selectors 为空 → IllegalArgumentException（400
 * 语义，端点接线期即拦，不带病出网）。
 */
fun ensureUniqueSortKey(selectors: Collection<String>, vararg unique: String) {
    if (selectors.isEmpty()) {
        throw IllegalArgumentException("sort is required for cursor pagination")
    }
    val present = selectors.toSet()
    if (unique.any { it in present }) return
    if (unique.isEmpty()) {
        throw IllegalArgumentException("sort must include a unique tiebreaker column")
    }
    throw IllegalArgumentException(
        "sort must include a unique tiebreaker column (one of: ${unique.joinToString(", ")})"
    )
}

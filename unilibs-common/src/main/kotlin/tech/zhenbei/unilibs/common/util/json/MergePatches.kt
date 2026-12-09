package tech.zhenbei.unilibs.common.util.json

import tools.jackson.databind.JsonNode
import tools.jackson.databind.ObjectMapper
import tools.jackson.databind.node.JsonNodeFactory
import tools.jackson.databind.node.ObjectNode

/**
 * RFC 7386 JSON Merge Patch 公共助手。
 *
 * REST 标准（PATCH = merge-patch）：请求体缺失字段 = 不改；
 * 显式 `"field": null` = 置空；对象字段递归合并，其余字段整体替换。
 *
 * 用法（controller 层）：
 * ```
 * fun update(@PathVariable id: String, @RequestBody patch: JsonNode): XxxResp {
 *     val existing = mapper.valueToTree<JsonNode>(service.getByUuid(id))
 *     val merged = MergePatches.apply(existing, patch)
 *     val req = mapper.convertValue(merged, UpdateXxxReq::class.java)
 *     ...
 * }
 * ```
 *
 * 注：合并后 Req 全字段 present，`null` 置空语义要落到持久层还需要 service 侧
 * 三态（absent/present-null/value）支持——当前各 Update Req 的 null 均表"不改"，
 * 显式 null 置空需资源 service 显式迁移（见 uiam 计划文档 B11 登记）。
 *
 * @author UIAM Team
 * @since 2026-10-03
 */
object MergePatches {

    /**
     * 对 [base] 应用 RFC 7386 merge-patch，返回合并后的新文档（不修改入参）。
     *
     * 规则：
     * - patch 非 Object → 整体替换为 patch；
     * - patch 为 Object → 浅拷贝 base（非 Object base 视为空对象）；
     *   对每个 patch 字段：null → 删除该字段；Object → 与 base 同名字段递归合并；
     *   其余 → 覆盖 base 同名字段。
     */
    fun apply(base: JsonNode, patch: JsonNode): JsonNode {
        if (!patch.isObject) return patch
        val out: ObjectNode =
            (if (base.isObject) base.deepCopy() as ObjectNode else JsonNodeFactory.instance.objectNode())
        for ((name, value) in patch.properties()) {
            if (value.isNull) {
                out.remove(name)
            } else if (value.isObject) {
                out.set(name, apply(out.get(name) ?: JsonNodeFactory.instance.objectNode(), value))
            } else {
                out.set(name, value)
            }
        }
        return out
    }

    /**
     * 便捷重载：把实体/Resp 与 patch 合并后转换为目标类型。
     */
    fun <T : Any> applyTo(existing: Any, patch: JsonNode, mapper: ObjectMapper, type: Class<T>): T =
        mapper.convertValue(apply(mapper.valueToTree(existing), patch), type)

    /**
     * patch 中显式出现的字段名（含显式 null——置空语义由调用方决定如何落库）。
     */
    fun explicitFields(patch: JsonNode): Set<String> =
        if (patch.isObject) patch.properties().map { it.key }.toSet() else emptySet()

    /** 显式 null 字段名集合（RFC 7386 置空语义入口）。 */
    fun explicitNullFields(patch: JsonNode): Set<String> =
        if (patch.isObject) patch.properties().filter { it.value.isNull }.map { it.key }.toSet() else emptySet()
}

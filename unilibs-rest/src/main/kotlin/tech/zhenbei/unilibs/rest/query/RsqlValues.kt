package tech.zhenbei.unilibs.rest.query

/**
 * RSQL filter 里单个 selector 的编译产物：
 * `==/=in=` → [include]，`!=/=out=` → [exclude]。
 * 仓储层 wire 为 `in(include)` + `notIn(exclude)`，对开放值域
 * （字符串列）与封闭值域（枚举列）均精确。
 *
 * @JvmRecord 保 Java 宿主 record 风格访问器（`values.include()`）——
 * 2026-10-28 自 Java record 逐字转写。
 */
@JvmRecord
data class RsqlValues<T>(val include: Set<T>, val exclude: Set<T>) {

    fun isEmpty(): Boolean = include.isEmpty() && exclude.isEmpty()

    /**
     * 与另一个取值集合合并（同 selector 多次约束 AND 语义下的并集归并；
     * null/空集返回自身——沿用 Java 版对 null 的宽容语义）。
     */
    fun merge(other: RsqlValues<T>?): RsqlValues<T> {
        if (other == null || other.isEmpty()) {
            return this
        }

        val mergedInclude = LinkedHashSet(include)
        val mergedExclude = LinkedHashSet(exclude)
        mergedInclude.addAll(other.include)
        mergedExclude.addAll(other.exclude)

        return RsqlValues(mergedInclude, mergedExclude)
    }

    companion object {

        @JvmStatic
        fun <T> none(): RsqlValues<T> = RsqlValues(emptySet(), emptySet())
    }
}

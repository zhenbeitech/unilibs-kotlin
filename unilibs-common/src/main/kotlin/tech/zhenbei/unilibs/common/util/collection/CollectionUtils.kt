package tech.zhenbei.unilibs.common.util.collection

import java.util.*
import java.util.function.BinaryOperator
import java.util.function.Function
import java.util.function.Predicate
import java.util.function.Supplier
import java.util.stream.Collectors

/**
 * CollectionUtils - 集合工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码依赖Hutool的CollUtil，增加外部依赖
 * 2. ❌ 原Java代码依赖StringUtils，形成循环依赖
 * 3. ❌ 接口设计复杂，有很多自定义接口
 * 4. ❌ 使用了过时的断言方式
 * 5. ✅ 改进：使用Kotlin标准库函数替代外部依赖
 * 6. ✅ 改进：使用Kotlin函数类型替代自定义接口
 * 7. ✅ 改进：提供更符合Kotlin习惯的API
 * 8. ✅ 改进：使用require()替代断言
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object CollectionUtils {

    // ================================ 基础判断方法 ================================

    /**
     * 判断集合是否为空
     */
    @JvmStatic
    fun isEmpty(collection: Collection<*>?): Boolean {
        return collection.isNullOrEmpty()
    }

    /**
     * 判断集合是否非空
     */
    @JvmStatic
    fun isNotEmpty(collection: Collection<*>?): Boolean {
        return !isEmpty(collection)
    }

    /**
     * 判断是否有任何一个集合为空
     */
    @JvmStatic
    fun isAnyEmpty(vararg collections: Collection<*>?): Boolean {
        return collections.any { isEmpty(it) }
    }

    // ================================ 连接与字符串操作 ================================

    /**
     * 使用逗号连接集合元素
     */
    @JvmStatic
    fun <T> join(list: List<T>): String {
        return join(list, ",")
    }

    /**
     * 使用指定分隔符连接集合元素
     */
    @JvmStatic
    fun <T> join(list: List<T>, split: String): String {
        return list.joinToString(split)
    }

    /**
     * 使用自定义处理器连接集合元素
     */
    @JvmStatic
    fun <T> join(list: List<T>, processor: (T, Int, List<T>) -> String): String {
        return list.mapIndexed { index, item -> processor(item, index, list) }.joinToString("")
    }

    // ================================ 集合遍历与处理 ================================

    /**
     * 遍历集合元素
     */
    @JvmStatic
    fun <T> each(list: List<T>, processor: (T, Int, List<T>) -> Unit) {
        list.forEachIndexed { index, item -> processor(item, index, list) }
    }

    /**
     * 映射集合元素
     */
    @JvmStatic
    fun <T, P> map(list: List<T>, processor: (T, Int, List<T>) -> P): List<P> {
        return list.mapIndexed { index, item -> processor(item, index, list) }
    }

    /**
     * 过滤集合元素
     */
    @JvmStatic
    fun <T> filter(list: List<T>, processor: (T, Int, List<T>) -> Boolean): List<T> {
        return list.filterIndexed { index, item -> processor(item, index, list) }
    }

    /**
     * 判断集合中是否有任何元素满足条件
     */
    @JvmStatic
    fun <T> some(list: List<T>, processor: (T, Int, List<T>) -> Boolean): Boolean {
        return list.any { item ->
            val index = list.indexOf(item)
            processor(item, index, list)
        }
    }

    /**
     * 判断集合中所有元素都满足条件
     */
    @JvmStatic
    fun <T> every(list: List<T>, processor: (T, Int, List<T>) -> Boolean): Boolean {
        return list.all { item ->
            val index = list.indexOf(item)
            processor(item, index, list)
        }
    }

    // ================================ 去重与分组 ================================

    /**
     * 根据自定义key去重
     */
    @JvmStatic
    fun <T> distinct(list: List<T>, processor: (T, Int, List<T>) -> String): List<T> {
        if (list.isEmpty()) return list

        val seen = mutableSetOf<String>()
        return list.filterIndexed { index, item ->
            val key = processor(item, index, list)
            seen.add(key)
        }
    }

    /**
     * 根据keyMapper去重
     */
    @JvmStatic
    fun <T, R> distinct(from: Collection<T>, keyMapper: Function<T, R>): List<T> {
        if (from.isEmpty()) return emptyList()
        return distinct(from, keyMapper) { t1, _ -> t1 }
    }

    /**
     * 根据keyMapper去重，支持覆盖策略
     */
    @JvmStatic
    fun <T, R> distinct(from: Collection<T>, keyMapper: Function<T, R>, cover: BinaryOperator<T>): List<T> {
        if (from.isEmpty()) return emptyList()
        return convertMap(from, keyMapper, Function.identity(), cover).values.toList()
    }

    // ================================ 集合转换 ================================

    /**
     * 过滤集合
     */
    @JvmStatic
    fun <T> filterList(from: Collection<T>?, predicate: Predicate<T>): List<T> {
        if (from.isNullOrEmpty()) return emptyList()
        return from.stream().filter(predicate).collect(Collectors.toList())
    }

    /**
     * 转换为List
     */
    @JvmStatic
    fun <T, U> convertList(from: Collection<T>?, func: Function<T, U>): List<U> {
        if (from.isNullOrEmpty()) return emptyList()
        return from.stream().map(func).filter(Objects::nonNull).collect(Collectors.toList())
    }

    /**
     * 转换为List（带过滤）
     */
    @JvmStatic
    fun <T, U> convertList(from: Collection<T>?, func: Function<T, U>, filter: Predicate<T>): List<U> {
        if (from.isNullOrEmpty()) return emptyList()
        return from.stream().filter(filter).map(func).filter(Objects::nonNull).collect(Collectors.toList())
    }

    /**
     * 转换为Set
     */
    @JvmStatic
    fun <T, U> convertSet(from: Collection<T>?, func: Function<T, U>): Set<U> {
        if (from.isNullOrEmpty()) return emptySet()
        return from.stream().map(func).filter(Objects::nonNull).collect(Collectors.toSet())
    }

    /**
     * 转换为Set（带过滤）
     */
    @JvmStatic
    fun <T, U> convertSet(from: Collection<T>?, func: Function<T, U>, filter: Predicate<T>): Set<U> {
        if (from.isNullOrEmpty()) return emptySet()
        return from.stream().filter(filter).map(func).filter(Objects::nonNull).collect(Collectors.toSet())
    }

    // ================================ Map转换 ================================

    /**
     * 转换为Map
     */
    @JvmStatic
    fun <T, K> convertMap(from: Collection<T>?, keyFunc: Function<T, K>): Map<K, T> {
        if (from.isNullOrEmpty()) return emptyMap()
        return convertMap(from, keyFunc, Function.identity())
    }

    /**
     * 转换为Map（指定supplier）
     */
    @JvmStatic
    fun <T, K> convertMap(
        from: Collection<T>?,
        keyFunc: Function<T, K>,
        supplier: Supplier<out MutableMap<K, T>>
    ): Map<K, T> {
        if (from.isNullOrEmpty()) return supplier.get()
        return convertMap(from, keyFunc, Function.identity(), supplier)
    }

    /**
     * 转换为Map（指定key和value函数）
     */
    @JvmStatic
    fun <T, K, V> convertMap(from: Collection<T>?, keyFunc: Function<T, K>, valueFunc: Function<T, V>): Map<K, V> {
        if (from.isNullOrEmpty()) return emptyMap()
        return convertMap(from, keyFunc, valueFunc) { v1, _ -> v1 }
    }

    /**
     * 转换为Map（支持冲突合并）
     */
    @JvmStatic
    fun <T, K, V> convertMap(
        from: Collection<T>?,
        keyFunc: Function<T, K>,
        valueFunc: Function<T, V>,
        mergeFunction: BinaryOperator<V>
    ): Map<K, V> {
        if (from.isNullOrEmpty()) return emptyMap()
        return convertMap(from, keyFunc, valueFunc, mergeFunction) { HashMap() }
    }

    /**
     * 转换为Map（指定supplier和合并函数）
     */
    @JvmStatic
    fun <T, K, V> convertMap(
        from: Collection<T>?,
        keyFunc: Function<T, K>,
        valueFunc: Function<T, V>,
        supplier: Supplier<out MutableMap<K, V>>
    ): Map<K, V> {
        if (from.isNullOrEmpty()) return supplier.get()
        return convertMap(from, keyFunc, valueFunc, { v1, _ -> v1 }, supplier)
    }

    /**
     * 转换为Map（完整版本）
     */
    @JvmStatic
    fun <T, K, V> convertMap(
        from: Collection<T>?,
        keyFunc: Function<T, K>,
        valueFunc: Function<T, V>,
        mergeFunction: BinaryOperator<V>,
        supplier: Supplier<out MutableMap<K, V>>
    ): Map<K, V> {
        if (from.isNullOrEmpty()) return HashMap()
        return from.stream().collect(Collectors.toMap(keyFunc, valueFunc, mergeFunction, supplier))
    }

    /**
     * 转换为MultiMap（一对多映射）
     */
    @JvmStatic
    fun <T, K> convertMultiMap(from: Collection<T>?, keyFunc: Function<T, K>): Map<K, List<T>> {
        if (from.isNullOrEmpty()) return emptyMap()
        return from.stream()
            .collect(Collectors.groupingBy(keyFunc, Collectors.mapping(Function.identity(), Collectors.toList())))
    }

    /**
     * 转换为MultiMap（指定value函数）
     */
    @JvmStatic
    fun <T, K, V> convertMultiMap(
        from: Collection<T>?,
        keyFunc: Function<T, K>,
        valueFunc: Function<T, V>
    ): Map<K, List<V>> {
        if (from.isNullOrEmpty()) return emptyMap()
        return from.stream().collect(Collectors.groupingBy(keyFunc, Collectors.mapping(valueFunc, Collectors.toList())))
    }

    /**
     * 转换为MultiMap（Set版本）
     */
    @JvmStatic
    fun <T, K, V> convertMultiMapSet(
        from: Collection<T>?,
        keyFunc: Function<T, K>,
        valueFunc: Function<T, V>
    ): Map<K, Set<V>> {
        if (from.isNullOrEmpty()) return emptyMap()
        return from.stream().collect(Collectors.groupingBy(keyFunc, Collectors.mapping(valueFunc, Collectors.toSet())))
    }

    // ================================ 查找与比较 ================================

    /**
     * 判断是否包含任何一个目标元素
     */
    @JvmStatic
    fun containsAny(source: Any?, vararg targets: Any?): Boolean {
        return targets.contains(source)
    }

    /**
     * 判断两个集合是否有交集
     */
    @JvmStatic
    fun containsAny(source: Collection<*>?, candidates: Collection<*>?): Boolean {
        if (source.isNullOrEmpty() || candidates.isNullOrEmpty()) return false
        return source.any { candidates.contains(it) }
    }

    /**
     * 获取集合第一个元素
     */
    @JvmStatic
    fun <T> getFirst(from: List<T>?): T? {
        return if (from.isNullOrEmpty()) null else from[0]
    }

    /**
     * 查找第一个满足条件的元素
     */
    @JvmStatic
    fun <T> findFirst(from: List<T>?, predicate: Predicate<T>): T? {
        if (from.isNullOrEmpty()) return null
        return from.stream().filter(predicate).findFirst().orElse(null)
    }

    // ================================ 统计操作 ================================

    /**
     * 获取最大值
     */
    @JvmStatic
    fun <T, V : Comparable<V>> getMaxValue(from: List<T>?, valueFunc: Function<T, V>): V? {
        if (from.isNullOrEmpty()) return null
        require(from.isNotEmpty()) { "集合不能为空" }
        val t = from.stream().max(Comparator.comparing(valueFunc)).get()
        return valueFunc.apply(t)
    }

    /**
     * 获取最小值
     */
    @JvmStatic
    fun <T, V : Comparable<V>> getMinValue(from: List<T>?, valueFunc: Function<T, V>): V? {
        if (from.isNullOrEmpty()) return null
        require(from.isNotEmpty()) { "集合不能为空" }
        val t = from.stream().min(Comparator.comparing(valueFunc)).get()
        return valueFunc.apply(t)
    }

    /**
     * 计算累计值
     */
    @JvmStatic
    fun <T, V : Comparable<V>> getSumValue(
        from: List<T>?,
        valueFunc: Function<T, V>,
        accumulator: BinaryOperator<V>
    ): V? {
        if (from.isNullOrEmpty()) return null
        require(from.isNotEmpty()) { "集合不能为空" }
        return from.stream().map(valueFunc).reduce(accumulator).get()
    }

    // ================================ 辅助操作 ================================

    /**
     * 添加非空元素
     */
    @JvmStatic
    fun <T> addIfNotNull(coll: MutableCollection<T>, item: T?) {
        item?.let { coll.add(it) }
    }

    /**
     * 单例集合
     */
    @JvmStatic
    fun <T> singleton(item: T?): Collection<T> {
        return if (item == null) emptyList() else listOf(item)
    }

    // ================================ 分类合并操作 ================================

    /**
     * 分类合并两个列表
     */
    @JvmStatic
    fun <T, P> classifyMerge(
        mainList: List<T>?,
        followList: List<P>?,
        mainProcessor: ClassifyMergeMainProcessor<T, P>,
        followProcessor: ClassifyMergeFollowProcessor<P>
    ): List<T> {
        if (mainList.isNullOrEmpty() || followList.isNullOrEmpty()) {
            return mainList ?: emptyList()
        }

        val mainMap = mutableMapOf<String, MutableList<T>>()
        val followMap = mutableMapOf<String, MutableList<P>>()

        // 分组主列表
        mainList.forEach { main ->
            val followKey = mainProcessor.getFollowKey(main)
            if (followKey.isNotBlank()) {
                mainMap.getOrPut(followKey) { mutableListOf() }.add(main)
                followMap.getOrPut(followKey) { mutableListOf() }
            }
        }

        // 分组从列表
        followList.forEach { follow ->
            val followKey = followProcessor.getKey(follow)
            followMap[followKey]?.add(follow)
        }

        // 合并数据
        followMap.forEach { (followKey, classifyFollowList) ->
            mainMap[followKey]?.forEach { main ->
                mainProcessor.setFollowList(main, classifyFollowList)
            }
        }

        return mainList
    }

    /**
     * 分类合并主处理器接口
     */
    interface ClassifyMergeMainProcessor<T, P> {
        fun getFollowKey(main: T): String
        fun setFollowList(main: T, followList: List<P>)
    }

    /**
     * 分类合并从处理器接口
     */
    interface ClassifyMergeFollowProcessor<P> {
        fun getKey(follow: P): String
    }
}

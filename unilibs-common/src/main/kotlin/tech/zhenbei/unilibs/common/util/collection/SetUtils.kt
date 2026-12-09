package tech.zhenbei.unilibs.common.util.collection

/**
 * Set 工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码使用Arrays.asList() + HashSet构造，效率低
 * 2. ✅ 改进：使用Kotlin的setOf()函数，更简洁高效
 * 3. ✅ 改进：提供更多便利方法
 * 4. ✅ 改进：支持不同类型的Set创建
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object SetUtils {

    /**
     * 创建HashSet
     */
    @JvmStatic
    fun <T> asSet(vararg objs: T): HashSet<T> {
        return HashSet(objs.toList())
    }

    /**
     * 创建不可变Set
     */
    @JvmStatic
    fun <T> asImmutableSet(vararg objs: T): Set<T> {
        return setOf(*objs)
    }

    /**
     * 创建LinkedHashSet（保持插入顺序）
     */
    @JvmStatic
    fun <T> asLinkedSet(vararg objs: T): LinkedHashSet<T> {
        return LinkedHashSet(objs.toList())
    }

    /**
     * 创建空的可变Set
     */
    @JvmStatic
    fun <T> newHashSet(): HashSet<T> {
        return HashSet()
    }

    /**
     * 创建指定容量的HashSet
     */
    @JvmStatic
    fun <T> newHashSet(capacity: Int): HashSet<T> {
        return HashSet(capacity)
    }

    /**
     * 从集合创建Set
     */
    @JvmStatic
    fun <T> fromCollection(collection: Collection<T>): HashSet<T> {
        return HashSet(collection)
    }

    /**
     * 计算两个Set的交集
     */
    @JvmStatic
    fun <T> intersection(set1: Set<T>, set2: Set<T>): Set<T> {
        return set1.intersect(set2)
    }

    /**
     * 计算两个Set的并集
     */
    @JvmStatic
    fun <T> union(set1: Set<T>, set2: Set<T>): Set<T> {
        return set1.union(set2)
    }

    /**
     * 计算两个Set的差集（set1 - set2）
     */
    @JvmStatic
    fun <T> difference(set1: Set<T>, set2: Set<T>): Set<T> {
        return set1.subtract(set2)
    }

    /**
     * 判断两个Set是否有交集
     */
    @JvmStatic
    fun <T> hasIntersection(set1: Set<T>, set2: Set<T>): Boolean {
        return set1.any { it in set2 }
    }
}
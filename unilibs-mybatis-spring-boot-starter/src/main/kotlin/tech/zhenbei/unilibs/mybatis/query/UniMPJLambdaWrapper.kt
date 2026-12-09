package tech.zhenbei.unilibs.mybatis.query

import com.baomidou.mybatisplus.core.toolkit.support.SFunction
import com.github.yulichang.wrapper.MPJLambdaWrapper
import java.util.function.Consumer

/**
 * 拓展 MyBatis Plus Join QueryWrapper 类，主要增加如下功能：
 * 
 * 1. 拼接条件的方法，增加 xxxIfPresent 方法，用于判断值不存在的时候，不要拼接到条件中。
 *
 * @param T 数据类型
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class UniMPJLambdaWrapper<T> : MPJLambdaWrapper<T> {

    constructor()

    constructor(clazz: Class<T>) : super(clazz)

    constructor(entity: T) : super(entity)

    constructor(alias: String) : super(alias)

    constructor(clazz: Class<T>, alias: String) : super(clazz, alias)

    constructor(entity: T, alias: String) : super(entity, alias)

    // ============================== xxxIfPresent ============================== //

    fun likeIfPresent(column: SFunction<T, *>, value: String?): UniMPJLambdaWrapper<T> {
        if (!value.isNullOrBlank()) {
            super.like(column, value)
        }
        return this
    }

    fun inIfPresent(column: SFunction<T, *>, values: Collection<*>?): UniMPJLambdaWrapper<T> {
        if (!values.isNullOrEmpty() && values.all { it != null }) {
            super.`in`(column, values)
        }
        return this
    }

    fun inIfPresent(column: SFunction<T, *>, vararg values: Any?): UniMPJLambdaWrapper<T> {
        if (values.isNotEmpty() && values.all { it != null }) {
            super.`in`(column, *values)
        }
        return this
    }

    fun eqIfPresent(column: SFunction<T, *>, value: Any?): UniMPJLambdaWrapper<T> {
        if (value != null) {
            super.eq(column, value)
        }
        return this
    }

    fun neIfPresent(column: SFunction<T, *>, value: Any?): UniMPJLambdaWrapper<T> {
        if (value != null) {
            super.ne(column, value)
        }
        return this
    }

    fun gtIfPresent(column: SFunction<T, *>, value: Any?): UniMPJLambdaWrapper<T> {
        if (value != null) {
            super.gt(column, value)
        }
        return this
    }

    fun geIfPresent(column: SFunction<T, *>, value: Any?): UniMPJLambdaWrapper<T> {
        if (value != null) {
            super.ge(column, value)
        }
        return this
    }

    fun ltIfPresent(column: SFunction<T, *>, value: Any?): UniMPJLambdaWrapper<T> {
        if (value != null) {
            super.lt(column, value)
        }
        return this
    }

    fun leIfPresent(column: SFunction<T, *>, value: Any?): UniMPJLambdaWrapper<T> {
        if (value != null) {
            super.le(column, value)
        }
        return this
    }

    fun betweenIfPresent(column: SFunction<T, *>, val1: Any?, val2: Any?): UniMPJLambdaWrapper<T> {
        when {
            val1 != null && val2 != null -> super.between(column, val1, val2)
            val1 != null -> super.ge(column, val1)
            val2 != null -> super.le(column, val2)
        }
        return this
    }

    fun betweenIfPresent(column: SFunction<T, *>, values: Array<Any?>?): UniMPJLambdaWrapper<T> {
        if (values != null && values.size >= 2) {
            return betweenIfPresent(column, values[0], values[1])
        }
        return this
    }

    // ============================== 重写父类方法，方便链式调用 ============================== //

    override fun <X> eq(condition: Boolean, column: SFunction<X, *>, value: Any?): UniMPJLambdaWrapper<T> {
        super.eq(condition, column, value)
        return this
    }

    override fun <X> eq(column: SFunction<X, *>, value: Any?): UniMPJLambdaWrapper<T> {
        super.eq(column, value)
        return this
    }

    override fun <X> orderByDesc(column: SFunction<X, *>): UniMPJLambdaWrapper<T> {
        super.orderByDesc(true, column)
        return this
    }

    override fun last(lastSql: String): UniMPJLambdaWrapper<T> {
        super.last(lastSql)
        return this
    }

    override fun <X> `in`(column: SFunction<X, *>, coll: Collection<*>): UniMPJLambdaWrapper<T> {
        super.`in`(column, coll)
        return this
    }

    override fun selectAll(clazz: Class<*>): UniMPJLambdaWrapper<T> {
        super.selectAll(clazz)
        return this
    }

    override fun selectAll(clazz: Class<*>, prefix: String): UniMPJLambdaWrapper<T> {
        super.selectAll(clazz, prefix)
        return this
    }

    override fun <S> selectAs(column: SFunction<S, *>, alias: String): UniMPJLambdaWrapper<T> {
        super.selectAs(column, alias)
        return this
    }

    override fun <E> selectAs(column: String, alias: SFunction<E, *>): UniMPJLambdaWrapper<T> {
        super.selectAs(column, alias)
        return this
    }

    override fun <S, X> selectAs(column: SFunction<S, *>, alias: SFunction<X, *>): UniMPJLambdaWrapper<T> {
        super.selectAs(column, alias)
        return this
    }

    override fun <E> selectAsClass(source: Class<E>, tag: Class<*>): UniMPJLambdaWrapper<T> {
        super.selectAsClass(source, tag)
        return this
    }

    override fun <E, F> selectSub(
        clazz: Class<E>,
        consumer: Consumer<MPJLambdaWrapper<E>>,
        alias: SFunction<F, *>
    ): UniMPJLambdaWrapper<T> {
        super.selectSub(clazz, consumer, alias)
        return this
    }

    override fun <S> selectCount(column: SFunction<S, *>): UniMPJLambdaWrapper<T> {
        super.selectCount(column)
        return this
    }

    override fun <S> selectCount(column: SFunction<S, *>, alias: String): UniMPJLambdaWrapper<T> {
        super.selectCount(column, alias)
        return this
    }

    override fun <S, X> selectCount(column: SFunction<S, *>, alias: SFunction<X, *>): UniMPJLambdaWrapper<T> {
        super.selectCount(column, alias)
        return this
    }

    override fun <S> selectSum(column: SFunction<S, *>): UniMPJLambdaWrapper<T> {
        super.selectSum(column)
        return this
    }

    override fun <S> selectSum(column: SFunction<S, *>, alias: String): UniMPJLambdaWrapper<T> {
        super.selectSum(column, alias)
        return this
    }

    override fun <S, X> selectSum(column: SFunction<S, *>, alias: SFunction<X, *>): UniMPJLambdaWrapper<T> {
        super.selectSum(column, alias)
        return this
    }

    override fun <S> selectMax(column: SFunction<S, *>): UniMPJLambdaWrapper<T> {
        super.selectMax(column)
        return this
    }

    override fun <S> selectMax(column: SFunction<S, *>, alias: String): UniMPJLambdaWrapper<T> {
        super.selectMax(column, alias)
        return this
    }

    override fun <S, X> selectMax(column: SFunction<S, *>, alias: SFunction<X, *>): UniMPJLambdaWrapper<T> {
        super.selectMax(column, alias)
        return this
    }

    override fun <S> selectMin(column: SFunction<S, *>): UniMPJLambdaWrapper<T> {
        super.selectMin(column)
        return this
    }

    override fun <S> selectMin(column: SFunction<S, *>, alias: String): UniMPJLambdaWrapper<T> {
        super.selectMin(column, alias)
        return this
    }

    override fun <S, X> selectMin(column: SFunction<S, *>, alias: SFunction<X, *>): UniMPJLambdaWrapper<T> {
        super.selectMin(column, alias)
        return this
    }

    override fun <S> selectAvg(column: SFunction<S, *>): UniMPJLambdaWrapper<T> {
        super.selectAvg(column)
        return this
    }

    override fun <S> selectAvg(column: SFunction<S, *>, alias: String): UniMPJLambdaWrapper<T> {
        super.selectAvg(column, alias)
        return this
    }

    override fun <S, X> selectAvg(column: SFunction<S, *>, alias: SFunction<X, *>): UniMPJLambdaWrapper<T> {
        super.selectAvg(column, alias)
        return this
    }

    override fun <S> selectLen(column: SFunction<S, *>): UniMPJLambdaWrapper<T> {
        super.selectLen(column)
        return this
    }

    override fun <S> selectLen(column: SFunction<S, *>, alias: String): UniMPJLambdaWrapper<T> {
        super.selectLen(column, alias)
        return this
    }

    override fun <S, X> selectLen(column: SFunction<S, *>, alias: SFunction<X, *>): UniMPJLambdaWrapper<T> {
        super.selectLen(column, alias)
        return this
    }
}

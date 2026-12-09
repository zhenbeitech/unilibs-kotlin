package tech.zhenbei.unilibs.mybatis.query

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper
import com.baomidou.mybatisplus.core.toolkit.support.SFunction

/**
 * 拓展 MyBatis Plus QueryWrapper 类，主要增加如下功能：
 * 
 * 1. 拼接条件的方法，增加 xxxIfPresent 方法，用于判断值不存在的时候，不要拼接到条件中。
 *
 * @param T 数据类型
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class UniLambdaQueryWrapper<T> : LambdaQueryWrapper<T> {

    constructor() : super(null as T?)

    constructor(entity: T) : super() {
        setEntity(entity)
        initNeed()
    }

    constructor(entityClass: Class<T>) : super() {
        setEntityClass(entityClass)
        initNeed()
    }

    // ============================== 条件判断方法 ============================== //

    fun likeIfPresent(column: SFunction<T, *>, value: String?): UniLambdaQueryWrapper<T> {
        if (!value.isNullOrBlank()) {
            super.like(column, value)
        }
        return this
    }

    fun inIfPresent(column: SFunction<T, *>, values: Collection<*>?): UniLambdaQueryWrapper<T> {
        if (!values.isNullOrEmpty() && values.all { it != null }) {
            super.`in`(column, values)
        }
        return this
    }

    fun inIfPresent(column: SFunction<T, *>, vararg values: Any?): UniLambdaQueryWrapper<T> {
        if (values.isNotEmpty() && values.all { it != null }) {
            super.`in`(column, *values)
        }
        return this
    }

    fun eqIfPresent(column: SFunction<T, *>, value: Any?): UniLambdaQueryWrapper<T> {
        if (value != null) {
            super.eq(column, value)
        }
        return this
    }

    fun neIfPresent(column: SFunction<T, *>, value: Any?): UniLambdaQueryWrapper<T> {
        if (value != null) {
            super.ne(column, value)
        }
        return this
    }

    fun gtIfPresent(column: SFunction<T, *>, value: Any?): UniLambdaQueryWrapper<T> {
        if (value != null) {
            super.gt(column, value)
        }
        return this
    }

    fun geIfPresent(column: SFunction<T, *>, value: Any?): UniLambdaQueryWrapper<T> {
        if (value != null) {
            super.ge(column, value)
        }
        return this
    }

    fun ltIfPresent(column: SFunction<T, *>, value: Any?): UniLambdaQueryWrapper<T> {
        if (value != null) {
            super.lt(column, value)
        }
        return this
    }

    fun leIfPresent(column: SFunction<T, *>, value: Any?): UniLambdaQueryWrapper<T> {
        if (value != null) {
            super.le(column, value)
        }
        return this
    }

    fun betweenIfPresent(column: SFunction<T, *>, val1: Any?, val2: Any?): UniLambdaQueryWrapper<T> {
        when {
            val1 != null && val2 != null -> super.between(column, val1, val2)
            val1 != null -> super.ge(column, val1)
            val2 != null -> super.le(column, val2)
        }
        return this
    }

    fun betweenIfPresent(column: SFunction<T, *>, values: Array<Any?>?): UniLambdaQueryWrapper<T> {
        if (values != null && values.size >= 2) {
            return betweenIfPresent(column, values[0], values[1])
        }
        return this
    }

    // ========== 重写父类方法，方便链式调用 ==========

    override fun eq(condition: Boolean, column: SFunction<T, *>, value: Any?): UniLambdaQueryWrapper<T> {
        super.eq(condition, column, value)
        return this
    }

    override fun eq(column: SFunction<T, *>, value: Any?): UniLambdaQueryWrapper<T> {
        super.eq(column, value)
        return this
    }

    override fun orderByDesc(column: SFunction<T, *>): UniLambdaQueryWrapper<T> {
        super.orderByDesc(true, column)
        return this
    }

    override fun last(lastSql: String): UniLambdaQueryWrapper<T> {
        super.last(lastSql)
        return this
    }

    override fun `in`(column: SFunction<T, *>, coll: Collection<*>): UniLambdaQueryWrapper<T> {
        super.`in`(column, coll)
        return this
    }
}
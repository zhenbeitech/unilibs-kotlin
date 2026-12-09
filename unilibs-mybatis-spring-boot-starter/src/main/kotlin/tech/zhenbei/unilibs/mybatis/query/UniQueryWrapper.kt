package tech.zhenbei.unilibs.mybatis.query

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper

/**
 * 拓展 MyBatisPlus QueryWrapper 类，主要增加如下功能：
 * 
 * 1. 拼接条件的方法，增加 xxxIfPresent 方法，用于判断值不存在的时候，不要拼接到条件中。
 *
 * @param T 数据类型
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class UniQueryWrapper<T> : QueryWrapper<T> {

    constructor() : super(null as T?)

    constructor(entity: T) : super() {
        setEntity(entity)
        initNeed()
    }

    constructor(entityClass: Class<T>) : super() {
        setEntityClass(entityClass)
        initNeed()
    }

    constructor(entity: T, vararg columns: String) : super() {
        setEntity(entity)
        initNeed()
        select(*columns)
    }

    // ============================== 条件判断方法 ============================== //

    fun likeIfPresent(column: String, value: String?): UniQueryWrapper<T> {
        if (!value.isNullOrBlank()) {
            super.like(column, value)
        }
        return this
    }

    fun inIfPresent(column: String, values: Collection<*>?): UniQueryWrapper<T> {
        if (!values.isNullOrEmpty()) {
            super.`in`(column, values)
        }
        return this
    }

    fun inIfPresent(column: String, vararg values: Any?): UniQueryWrapper<T> {
        if (values.isNotEmpty() && values.any { it != null }) {
            super.`in`(column, *values)
        }
        return this
    }

    fun eqIfPresent(column: String, value: Any?): UniQueryWrapper<T> {
        if (value != null) {
            super.eq(column, value)
        }
        return this
    }

    fun neIfPresent(column: String, value: Any?): UniQueryWrapper<T> {
        if (value != null) {
            super.ne(column, value)
        }
        return this
    }

    fun gtIfPresent(column: String, value: Any?): UniQueryWrapper<T> {
        if (value != null) {
            super.gt(column, value)
        }
        return this
    }

    fun geIfPresent(column: String, value: Any?): UniQueryWrapper<T> {
        if (value != null) {
            super.ge(column, value)
        }
        return this
    }

    fun ltIfPresent(column: String, value: Any?): UniQueryWrapper<T> {
        if (value != null) {
            super.lt(column, value)
        }
        return this
    }

    fun leIfPresent(column: String, value: Any?): UniQueryWrapper<T> {
        if (value != null) {
            super.le(column, value)
        }
        return this
    }

    fun betweenIfPresent(column: String, val1: Any?, val2: Any?): UniQueryWrapper<T> {
        when {
            val1 != null && val2 != null -> super.between(column, val1, val2)
            val1 != null -> super.ge(column, val1)
            val2 != null -> super.le(column, val2)
        }
        return this
    }

    fun betweenIfPresent(column: String, values: Array<Any?>?): UniQueryWrapper<T> {
        if (values != null && values.size >= 2) {
            return betweenIfPresent(column, values[0], values[1])
        }
        return this
    }

    // ============================== 重写父类方法，方便链式调用 ============================== //

    override fun eq(condition: Boolean, column: String, value: Any?): UniQueryWrapper<T> {
        super.eq(condition, column, value)
        return this
    }

    override fun eq(column: String, value: Any?): UniQueryWrapper<T> {
        super.eq(column, value)
        return this
    }

    override fun orderByDesc(column: String): UniQueryWrapper<T> {
        super.orderByDesc(true, column)
        return this
    }

    override fun last(lastSql: String): UniQueryWrapper<T> {
        super.last(lastSql)
        return this
    }

    override fun `in`(column: String, coll: Collection<*>): UniQueryWrapper<T> {
        super.`in`(column, coll)
        return this
    }

    /**
     * 设置只返回最后N条
     * 
     * 不是完美解，需要在思考下。如果使用多数据源，并且数据源是多种类型时，可能会存在问题：实现之返回一条的语法不同
     *
     * @return this
     */
    // fun limitN(n: Int): UniQueryWrapper<T> {
    //     val dbType = JdbcUtils.getDbType()
    //
    //     when (dbType) {
    //         DbType.ORACLE, DbType.ORACLE_12C -> {
    //             super.le("ROWNUM", n)
    //         }
    //         DbType.SQL_SERVER, DbType.SQL_SERVER2005 -> {
    //             super.select("TOP $n *") // 由于 SQL Server 是通过 SELECT TOP 1 实现限制一条，所以只好使用 * 查询剩余字段
    //         }
    //         else -> { // MySQL、PostgreSQL、DM 达梦、KingbaseES 大金都是采用 LIMIT 实现
    //             super.last("LIMIT $n")
    //         }
    //     }
    //
    //     return this
    // }
}

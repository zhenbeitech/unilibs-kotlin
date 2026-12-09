package tech.zhenbei.unilibs.mybatis.domain

import com.baomidou.mybatisplus.core.metadata.IPage
import com.baomidou.mybatisplus.core.metadata.OrderItem
import com.fasterxml.jackson.annotation.JsonProperty
import java.util.function.Predicate

/**
 * MyBatis-Plus 运行时 [IPage] 适配器（内部实现细节）。
 *
 * 本类**不是**对外响应类型——它存在的唯一原因是承载 MyBatis-Plus 分页拦截器在执行 SQL 时
 * 需要读写的 `IPage` 状态（size/offset/orders/optimizeCountSql 等）。对外分页响应统一使用
 * 共享类型 `tech.zhenbei.unilibs.rest.pagination.PageResult`，由公共方法（IBaseMapperX/
 * BaseController 等）在边界处通过 `PageResult.of(records, total, page, size)` 映射产出。
 *
 * wire 形状以 `PageResult` 为准（R5 定标：`pagination{total,size,page,pages}`，2026-10-28
 * 起 `current` 退役）——本类类名的 `current` 只是 MyBatis-Plus `IPage` 接口的 API 名
 * （内存态分页游标），**禁止把本类直接作为 controller 返回值出网**（其类上历史遗留的
 * `@JsonProperty` wire 面仍是 `current`，与标准信封不一致）。
 *
 * @param T
 * @author zhenbei.tech
 * @since 2020-11-04
 */
open class PageResp<T> : IPage<T> {

    /** 查询数据列表 */
    @JsonProperty("data")
    private var _records: List<T> = emptyList()

    /** 分页 Meta */
    @JsonProperty("pagination")
    var pagination: Pagination = Pagination()

    /** 总数 */
    private var _total: Long = 0

    /** 每页显示条数 */
    private var _size: Long = 10

    /** 当前页 */
    private var _current: Long = 1

    /** 是否进行 count 查询 */
    var searchCount: Boolean = true

    /** 排序字段信息 */
    var orders: MutableList<OrderItem> = mutableListOf()

    data class Pagination(
        var total: Long = 0,
        var size: Long = 10,
        var current: Long = 1,
        var pages: Long = 1
    )

    constructor() : super()

    constructor(page: IPage<*>) : this() {
        this._current = page.current
        this._size = page.size
        this._total = page.total
    }

    constructor(current: Long, size: Long) : this(current, size, 0)

    constructor(current: Long, size: Long, total: Long) : this(current, size, total, true)

    constructor(current: Long, size: Long, searchCount: Boolean) : this(current, size, 0, searchCount)

    constructor(current: Long, size: Long, total: Long, searchCount: Boolean) : this() {
        if (current > 1) {
            this._current = current
        }
        this._size = size
        this._total = total
        this.searchCount = searchCount
    }

    constructor(records: List<T>, total: Long) : this() {
        this._records = records
        this._total = total
    }

    override fun getRecords(): List<T> = this._records

    override fun setRecords(records: MutableList<T>): IPage<T> {
        this._records = records
        return this
    }

    override fun getTotal(): Long = this._total

    override fun getSize(): Long = this._size

    override fun getCurrent(): Long = this._current

    override fun setTotal(total: Long): IPage<T> {
        this._total = total
        return this
    }

    override fun setSize(size: Long): IPage<T> {
        this._size = size
        return this
    }

    override fun setCurrent(current: Long): IPage<T> {
        this._current = current
        return this
    }

    override fun getPages(): Long {
        return if (this._size == 0L) 0L else (this._total + this._size - 1) / this._size
    }

    // IPage.setPages 已被 MyBatis-Plus 标记为 @Deprecated；这里是有意保留的 no-op
    // （pages 是计算字段，实际值由 getPages() 推导），故抑制该诊断
    @Suppress("OVERRIDE_DEPRECATION")
    override fun setPages(pages: Long): IPage<T> {
        return this
    }

    override fun optimizeCountSql(): Boolean = true

    override fun optimizeJoinOfCountSql(): Boolean = true

    override fun countId(): String? = null

    override fun maxLimit(): Long? = null

    override fun offset(): Long {
        return if (this._current > 0) (this._current - 1) * this._size else 0
    }

    /**
     * 查找 order 中正序排序的字段数组
     *
     * @param filter 过滤器
     * @return 返回正序排列的字段数组
     */
    private fun mapOrderToArray(filter: Predicate<OrderItem>): Array<String> {
        val columns = mutableListOf<String>()
        orders.forEach { item ->
            if (filter.test(item)) {
                columns.add(item.column)
            }
        }
        return columns.toTypedArray()
    }

    /**
     * 移除符合条件的条件
     *
     * @param filter 条件判断
     */
    private fun removeOrder(filter: Predicate<OrderItem>) {
        for (i in orders.indices.reversed()) {
            if (filter.test(orders[i])) {
                orders.removeAt(i)
            }
        }
    }

    /**
     * 添加新的排序条件，构造条件可以使用工厂：OrderItem.build(String, boolean)
     *
     * @param items 条件
     * @return 返回分页参数本身
     */
    fun addOrder(vararg items: OrderItem): PageResp<T> {
        orders.addAll(items)
        return this
    }

    /**
     * 添加新的排序条件，构造条件可以使用工厂：OrderItem.build(String, boolean)
     *
     * @param items 条件
     * @return 返回分页参数本身
     */
    fun addOrder(items: List<OrderItem>): PageResp<T> {
        orders.addAll(items)
        return this
    }

    override fun orders(): List<OrderItem> = this.orders
}

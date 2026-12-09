package tech.zhenbei.unilibs.mybatis.util

import com.baomidou.mybatisplus.core.metadata.OrderItem
import com.baomidou.mybatisplus.core.toolkit.StringPool
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor
import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor
import net.sf.jsqlparser.expression.Alias
import net.sf.jsqlparser.schema.Column
import net.sf.jsqlparser.schema.Table
import tech.zhenbei.unilibs.mybatis.domain.PageParam
import tech.zhenbei.unilibs.mybatis.domain.PageResp
import tech.zhenbei.unilibs.mybatis.domain.SortingField

/**
 * MyBatis 工具类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object MyBatisUtils {

    private const val MYSQL_ESCAPE_CHARACTER = "`"

    fun <T> buildPage(pageParam: PageParam): PageResp<T> {
        return buildPage(pageParam, null)
    }

    fun <T> buildPage(pageParam: PageParam, sortingFields: Collection<SortingField>?): PageResp<T> {
        // 页码 + 数量
        val page = PageResp<T>(pageParam.pageNo.toLong(), pageParam.pageSize.toLong())

        // 排序字段
        if (!sortingFields.isNullOrEmpty()) {
            val orderItems = sortingFields.map { sortingField ->
                if (SortingField.ORDER_ASC == sortingField.order) {
                    OrderItem.asc(sortingField.field)
                } else {
                    OrderItem.desc(sortingField.field)
                }
            }
            page.addOrder(orderItems)
        }

        return page
    }

    /**
     * 将拦截器添加到链中
     * 由于 MybatisPlusInterceptor 不支持添加拦截器，所以只能全量设置
     *
     * @param interceptor 链
     * @param inner 拦截器
     * @param index 位置
     */
    fun addInterceptor(interceptor: MybatisPlusInterceptor, inner: InnerInterceptor, index: Int) {
        val inners = ArrayList(interceptor.interceptors)
        inners.add(index, inner)
        interceptor.interceptors = inners
    }

    /**
     * 获得 Table 对应的表名
     * 兼容 MySQL 转义表名 `t_xxx`
     *
     * @param table 表
     * @return 去除转移字符后的表名
     */
    fun getTableName(table: Table): String {
        var tableName = table.name

        if (tableName.startsWith(MYSQL_ESCAPE_CHARACTER) && tableName.endsWith(MYSQL_ESCAPE_CHARACTER)) {
            tableName = tableName.substring(1, tableName.length - 1)
        }

        return tableName
    }

    /**
     * 构建 Column 对象
     *
     * @param tableName 表名
     * @param tableAlias 别名
     * @param column 字段名
     * @return Column 对象
     */
    fun buildColumn(tableName: String, tableAlias: Alias?, column: String): Column {
        val actualTableName = tableAlias?.name ?: tableName
        return Column(actualTableName + StringPool.DOT + column)
    }

    /**
     * 跨数据库的 find_in_set 实现
     *
     * @param column 字段名称
     * @param value 查询值(不带单引号)
     * @return sql
     */
    // fun findInSet(column: String, value: Any): String {
    //     val dbType = JdbcUtils.getDbType() ?: return ""
    //
    //     return DbTypeEnum.getFindInSetTemplate(dbType)
    //         .replace("#{column}", column)
    //         .replace("#{value}", value.toString())
    // }
}

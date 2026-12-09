package tech.zhenbei.unilibs.mybatis.base

import com.baomidou.mybatisplus.core.conditions.Wrapper
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper
import com.baomidou.mybatisplus.core.toolkit.support.SFunction
import com.baomidou.mybatisplus.extension.toolkit.Db
import com.github.yulichang.base.MPJBaseMapper
import com.github.yulichang.interfaces.MPJBaseJoin
import com.github.yulichang.wrapper.MPJLambdaWrapper
import org.apache.ibatis.annotations.Param
import tech.zhenbei.unilibs.mybatis.domain.PageParam
import tech.zhenbei.unilibs.mybatis.domain.SortablePageParam
import tech.zhenbei.unilibs.mybatis.domain.SortingField
import tech.zhenbei.unilibs.mybatis.util.MyBatisUtils
import tech.zhenbei.unilibs.rest.pagination.PageResult

/**
 * 在 MyBatis Plus 的 BaseMapper 的基础上拓展，提供更多的能力
 *
 * 1. BaseMapper 为 MyBatis Plus 的基础接口，提供基础的 CRUD 能力
 * 2. MPJBaseMapper 为 MyBatis Plus Join 的基础接口，提供连表 Join 能力
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
interface IBaseMapperX<T> : MPJBaseMapper<T> {

    fun selectPage(pageParam: SortablePageParam, @Param("ew") queryWrapper: Wrapper<T>): PageResult<T> {
        return selectPage(pageParam, pageParam.sortingFields, queryWrapper)
    }

    fun selectPage(pageParam: PageParam, @Param("ew") queryWrapper: Wrapper<T>): PageResult<T> {
        return selectPage(pageParam, null, queryWrapper)
    }

    fun selectPage(
        pageParam: PageParam,
        sortingFields: Collection<SortingField>?,
        @Param("ew") queryWrapper: Wrapper<T>
    ): PageResult<T> {
        // 特殊：不分页，直接查询全部
        if (PageParam.PAGE_SIZE_NONE == pageParam.pageSize) {
            val list = selectList(queryWrapper)
            return PageResult.of(list, list.size.toLong(), pageParam.pageNo.toLong(), list.size.toLong())
        }

        // MyBatis Plus 查询（mpPage 是内部 IPage 适配器，被拦截器填充）
        val mpPage = MyBatisUtils.buildPage<T>(pageParam, sortingFields)
        selectPage(mpPage, queryWrapper)

        // 边界映射：内部 IPage -> 对外共享 PageResult
        return PageResult.of(mpPage.records, mpPage.total, mpPage.current, mpPage.size)
    }

    fun <D> selectJoinPage(
        pageParam: PageParam,
        clazz: Class<D>,
        lambdaWrapper: MPJLambdaWrapper<T>
    ): PageResult<D> {
        // 特殊：不分页，直接查询全部
        if (PageParam.PAGE_SIZE_NONE == pageParam.pageSize) {
            val list = selectJoinList(clazz, lambdaWrapper)
            return PageResult.of(list, list.size.toLong(), pageParam.pageNo.toLong(), list.size.toLong())
        }

        // MyBatis Plus Join 查询
        val mpPage = MyBatisUtils.buildPage<D>(pageParam)
        selectJoinPage(mpPage, clazz, lambdaWrapper)

        // 边界映射
        return PageResult.of(mpPage.records, mpPage.total, mpPage.current, mpPage.size)
    }

    fun <DTO> selectJoinPage(
        pageParam: PageParam,
        resultTypeClass: Class<DTO>,
        joinQueryWrapper: MPJBaseJoin<T>
    ): PageResult<DTO> {
        val mpPage = MyBatisUtils.buildPage<DTO>(pageParam)
        selectJoinPage(mpPage, resultTypeClass, joinQueryWrapper)

        // 边界映射
        return PageResult.of(mpPage.records, mpPage.total, mpPage.current, mpPage.size)
    }

    fun selectOne(field: String, value: Any?): T? {
        return selectOne(QueryWrapper<T>().eq(field, value))
    }

    fun selectOne(field: SFunction<T, *>, value: Any?): T? {
        return selectOne(LambdaQueryWrapper<T>().eq(field, value))
    }

    fun selectOne(field1: String, value1: Any?, field2: String, value2: Any?): T? {
        return selectOne(QueryWrapper<T>().eq(field1, value1).eq(field2, value2))
    }

    fun selectOne(field1: SFunction<T, *>, value1: Any?, field2: SFunction<T, *>, value2: Any?): T? {
        return selectOne(LambdaQueryWrapper<T>().eq(field1, value1).eq(field2, value2))
    }

    fun selectOne(
        field1: SFunction<T, *>,
        value1: Any?,
        field2: SFunction<T, *>,
        value2: Any?,
        field3: SFunction<T, *>,
        value3: Any?
    ): T? {
        return selectOne(LambdaQueryWrapper<T>().eq(field1, value1).eq(field2, value2).eq(field3, value3))
    }

    fun selectCount(): Long {
        return selectCount(QueryWrapper<T>())
    }

    fun selectCount(field: String, value: Any?): Long {
        return selectCount(QueryWrapper<T>().eq(field, value))
    }

    fun selectCount(field: SFunction<T, *>, value: Any?): Long {
        return selectCount(LambdaQueryWrapper<T>().eq(field, value))
    }

    fun selectList(): List<T> {
        return selectList(QueryWrapper<T>())
    }

    fun selectList(field: String, value: Any?): List<T> {
        return selectList(QueryWrapper<T>().eq(field, value))
    }

    fun selectList(field: SFunction<T, *>, value: Any?): List<T> {
        return selectList(LambdaQueryWrapper<T>().eq(field, value))
    }

    fun selectList(field: String, values: Collection<*>?): List<T> {
        if (values.isNullOrEmpty()) {
            return emptyList()
        }
        return selectList(QueryWrapper<T>().`in`(field, values))
    }

    fun selectList(field: SFunction<T, *>, values: Collection<*>?): List<T> {
        if (values.isNullOrEmpty()) {
            return emptyList()
        }
        return selectList(LambdaQueryWrapper<T>().`in`(field, values))
    }

    fun selectList(field1: SFunction<T, *>, value1: Any?, field2: SFunction<T, *>, value2: Any?): List<T> {
        return selectList(LambdaQueryWrapper<T>().eq(field1, value1).eq(field2, value2))
    }

    // /**
    //  * 批量插入，适合大量数据插入
    //  *
    //  * @param entities 实体们
    //  */
    // fun insertBatch(entities: Collection<T>): Boolean {
    //     // 特殊：SQL Server 批量插入后，获取 id 会报错，因此通过循环处理
    //     val dbType = JdbcUtils.getDbType()
    //
    //     if (JdbcUtils.isSQLServer(dbType)) {
    //         entities.forEach { insert(it) }
    //         return entities.isNotEmpty()
    //     }
    //
    //     return Db.saveBatch(entities)
    // }

    /**
     * 批量插入，适合大量数据插入
     *
     * @param entities 实体们
     * @param size 插入数量 Db.saveBatch 默认为 1000
     */
    // fun insertBatch(entities: Collection<T>, size: Int): Boolean {
    //     // 特殊：SQL Server 批量插入后，获取 id 会报错，因此通过循环处理
    //     val dbType = JdbcUtils.getDbType()
    //
    //     if (JdbcUtils.isSQLServer(dbType)) {
    //         entities.forEach { insert(it) }
    //         return entities.isNotEmpty()
    //     }
    //
    //     return Db.saveBatch(entities, size)
    // }

    fun updateBatch(update: T): Int {
        return update(update, QueryWrapper<T>())
    }

    fun updateBatch(entities: Collection<T>): Boolean {
        return Db.updateBatchById(entities)
    }

    fun updateBatch(entities: Collection<T>, size: Int): Boolean {
        return Db.updateBatchById(entities, size)
    }

    fun delete(field: String, value: String): Int {
        return delete(QueryWrapper<T>().eq(field, value))
    }

    fun delete(field: SFunction<T, *>, value: Any?): Int {
        return delete(LambdaQueryWrapper<T>().eq(field, value))
    }
}

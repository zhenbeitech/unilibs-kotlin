package tech.zhenbei.unilibs.mybatis.base

import com.baomidou.mybatisplus.core.conditions.Wrapper
import com.baomidou.mybatisplus.extension.repository.IRepository
import tech.zhenbei.unilibs.mybatis.domain.PageParam
import tech.zhenbei.unilibs.rest.pagination.PageResult
import java.io.Serializable

/**
 * 基础仓储接口
 *
 * 继承 MyBatis-Plus 的 IRepository，提供通用 CRUD 能力，并扩展基于对象拷贝的便捷方法。
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
interface IBaseRepository<T> : IRepository<T> {

    fun insertByBobj(obj: Any): Boolean

    fun insertBatchByBobj(objList: List<Any>): Boolean

    fun insertBatchByBobj(objList: List<Any>, batchSize: Int): Boolean

    fun insertOrUpdateByBobj(obj: Any): Boolean

    fun insertOrUpdateBatchByBobj(objList: List<Any>): Boolean

    fun insertOrUpdateBatchByBobj(objList: List<Any>, batchSize: Int): Boolean


    fun updateByIdByBobj(obj: Any): Boolean

    fun updateByBobj(obj: Any, wrapper: Wrapper<T>): Boolean

    fun updateBatchByIdByBobj(objList: List<Any>): Boolean

    fun updateBatchByIdByBobj(objList: List<Any>, batchSize: Int): Boolean


    fun <B> selectByIdToBobj(id: Serializable, bClass: Class<B>): B?

    fun <B> selectToBobj(wrapper: Wrapper<T>, bClass: Class<B>): B?


    fun <B> selectListToBobj(wrapper: Wrapper<T>, bClass: Class<B>): List<B>

    fun <B> selectListByIdsToBobj(idList: Collection<Serializable>, bClass: Class<B>): List<B>

    fun <B> selectListByMapToBobj(columnMap: Map<String, Any>, bClass: Class<B>): List<B>

    fun <B> selectListByBojbToBojb(b: B, bClass: Class<B>): List<B>

    fun <B> selectPageToBobj(page: PageParam, bClass: Class<B>): PageResult<B>

    fun <B> selectPageByToBobj(page: PageParam, wrapper: Wrapper<T>, bClass: Class<B>): PageResult<B>
}

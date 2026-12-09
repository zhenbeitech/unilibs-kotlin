package tech.zhenbei.unilibs.mybatis.base

import com.baomidou.mybatisplus.core.conditions.Wrapper
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl
import tech.zhenbei.unilibs.mybatis.domain.PageParam
import tech.zhenbei.unilibs.rest.pagination.PageResult

abstract class BaseServiceImpl<M : IBaseMapperX<T>, T> : ServiceImpl<M, T>(), IBaseService<T> {

    override fun insertBatchByBobj(objList: List<Any>): Boolean {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }

    override fun insertBatchByBobj(objList: List<Any>, batchSize: Int): Boolean {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }

    override fun insertOrUpdateByBobj(obj: Any): Boolean {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }

    override fun insertOrUpdateBatchByBobj(objList: List<Any>): Boolean {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }

    override fun insertOrUpdateBatchByBobj(objList: List<Any>, batchSize: Int): Boolean {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }

    override fun updateByIdByBobj(obj: Any): Boolean {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }

    override fun updateByBobj(obj: Any, wrapper: Wrapper<T>): Boolean {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }

    override fun updateBatchByIdByBobj(objList: List<Any>): Boolean {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }

    override fun updateBatchByIdByBobj(objList: List<Any>, batchSize: Int): Boolean {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }

    override fun <B> selectByIdToBobj(id: java.io.Serializable, bClass: Class<B>): B? {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }

    override fun <B> selectToBobj(wrapper: Wrapper<T>, bClass: Class<B>): B? {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }

    override fun <B> selectListToBobj(wrapper: Wrapper<T>, bClass: Class<B>): List<B> {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }

    override fun <B> selectListByIdsToBobj(idList: Collection<java.io.Serializable>, bClass: Class<B>): List<B> {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }

    override fun <B> selectListByMapToBobj(columnMap: Map<String, Any>, bClass: Class<B>): List<B> {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }

    override fun <B> selectListByBojbToBojb(b: B, bClass: Class<B>): List<B> {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }

    override fun <B> selectPageToBobj(page: PageParam, bClass: Class<B>): PageResult<B> {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }

    override fun <B> selectPageByToBobj(page: PageParam, wrapper: Wrapper<T>, bClass: Class<B>): PageResult<B> {
        throw UnsupportedOperationException("需要在具体实现中提供Bean拷贝逻辑")
    }
}

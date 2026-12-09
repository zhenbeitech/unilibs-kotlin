package tech.zhenbei.unilibs.mybatis.base

import cn.hutool.v7.core.bean.BeanUtil
import cn.hutool.v7.core.convert.ConvertUtil
import cn.hutool.v7.core.reflect.ConstructorUtil
import com.baomidou.mybatisplus.core.conditions.Wrapper
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper
import com.baomidou.mybatisplus.spring.repository.CrudRepository
import org.slf4j.LoggerFactory
import tech.zhenbei.unilibs.mybatis.domain.PageParam
import tech.zhenbei.unilibs.mybatis.util.MyBatisUtils
import tech.zhenbei.unilibs.rest.pagination.PageResult
import java.io.Serializable
import java.lang.reflect.ParameterizedType

/**
 * 基础仓储实现类
 *
 * 继承 MyBatis-Plus 的 CrudRepository，提供通用 CRUD 能力，并扩展基于对象拷贝的便捷方法。
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
open class BaseRepositoryImpl<M : IBaseMapperX<T>, T> : CrudRepository<M, T>(), IBaseRepository<T> {

    companion object {
        private val logger = LoggerFactory.getLogger(BaseRepositoryImpl::class.java)
    }

    /**
     * 获取实体类型
     */
    @Suppress("UNCHECKED_CAST")
    private fun getModelClass(): Class<T> {
        val parameterizedType = this.javaClass.genericSuperclass as ParameterizedType
        return parameterizedType.actualTypeArguments[1] as Class<T>
    }

    /**
     * 创建实体实例
     */
    protected fun createModel(): T {
        val clazz = getModelClass()
        return try {
            clazz.getDeclaredConstructor().newInstance()
        } catch (ex: Exception) {
            logger.error("Failed to create model instance", ex)
            throw RuntimeException("Failed to create model instance: ${ex.message}")
        }
    }

    /**
     * 拷贝属性
     */
    protected fun <B, S> copyProperties(source: S, bClass: Class<B>): B {
        val target: B = ConstructorUtil.newInstance(bClass)
        BeanUtil.copyProperties(source, target)
        return target
    }

    /**
     * 拷贝列表
     */
    protected fun <B, S> copyList(list: List<S>, bClass: Class<B>): List<B> {
        return ConvertUtil.toList(bClass, list)
    }

    // ======================== insert & update ========================

    override fun insertByBobj(obj: Any): Boolean {
        val t = createModel()
        BeanUtil.copyProperties(obj, t)
        return super<CrudRepository>.save(t)
    }

    override fun insertBatchByBobj(objList: List<Any>): Boolean {
        val entityList: List<T> = ConvertUtil.toList(getModelClass(), objList)
        // MyBatis-Plus CrudRepository.saveBatch 默认 size = list.size
        return super<CrudRepository>.saveBatch(entityList, entityList.size)
    }

    override fun insertBatchByBobj(objList: List<Any>, batchSize: Int): Boolean {
        val entityList: List<T> = ConvertUtil.toList(getModelClass(), objList)
        return super<CrudRepository>.saveBatch(entityList, batchSize)
    }

    override fun insertOrUpdateBatchByBobj(objList: List<Any>): Boolean {
        val entityList: List<T> = ConvertUtil.toList(getModelClass(), objList)
        return super<CrudRepository>.saveOrUpdateBatch(entityList, entityList.size)
    }

    override fun insertOrUpdateBatchByBobj(objList: List<Any>, batchSize: Int): Boolean {
        val entityList: List<T> = ConvertUtil.toList(getModelClass(), objList)
        return super<CrudRepository>.saveOrUpdateBatch(entityList, batchSize)
    }

    override fun insertOrUpdateByBobj(obj: Any): Boolean {
        val t = createModel()
        BeanUtil.copyProperties(obj, t)
        return super<CrudRepository>.saveOrUpdate(t)
    }

    override fun updateByIdByBobj(obj: Any): Boolean {
        val t = createModel()
        BeanUtil.copyProperties(obj, t)
        return super<CrudRepository>.updateById(t)
    }

    override fun updateByBobj(obj: Any, wrapper: Wrapper<T>): Boolean {
        val t = createModel()
        BeanUtil.copyProperties(obj, t)
        return super<CrudRepository>.update(t, wrapper)
    }

    override fun updateBatchByIdByBobj(objList: List<Any>): Boolean {
        val entityList: List<T> = ConvertUtil.toList(getModelClass(), objList)
        return super<CrudRepository>.updateBatchById(entityList, entityList.size)
    }

    override fun updateBatchByIdByBobj(objList: List<Any>, batchSize: Int): Boolean {
        val entityList: List<T> = ConvertUtil.toList(getModelClass(), objList)
        return super<CrudRepository>.updateBatchById(entityList, batchSize)
    }

    // ======================== select ========================

    override fun <B> selectByIdToBobj(id: Serializable, bClass: Class<B>): B? {
        val t = super<CrudRepository>.getById(id)
        return t?.let { copyProperties(it, bClass) }
    }

    override fun <B> selectToBobj(wrapper: Wrapper<T>, bClass: Class<B>): B? {
        val t = this.getOne(wrapper)
        return t?.let { copyProperties(it, bClass) }
    }

    // ======================== selectList ========================

    override fun <B> selectListToBobj(wrapper: Wrapper<T>, bClass: Class<B>): List<B> {
        return copyList(baseMapper.selectList(wrapper), bClass)
    }

    override fun <B> selectListByIdsToBobj(idList: Collection<Serializable>, bClass: Class<B>): List<B> {
        return copyList(super<CrudRepository>.listByIds(idList), bClass)
    }

    override fun <B> selectListByMapToBobj(columnMap: Map<String, Any>, bClass: Class<B>): List<B> {
        return copyList(super<CrudRepository>.listByMap(columnMap), bClass)
    }

    override fun <B> selectListByBojbToBojb(b: B, bClass: Class<B>): List<B> {
        val t = createModel()
        BeanUtil.copyProperties(b as Any, t)
        val queryWrapper = QueryWrapper(t)
        return copyList(baseMapper.selectList(queryWrapper), bClass)
    }

    // ======================== selectPage ========================

    override fun <B> selectPageToBobj(page: PageParam, bClass: Class<B>): PageResult<B> {
        val queryWrapper = QueryWrapper<T>()
        return selectPageByToBobj(page, queryWrapper, bClass)
    }

    override fun <B> selectPageByToBobj(
        page: PageParam,
        wrapper: Wrapper<T>,
        bClass: Class<B>
    ): PageResult<B> {
        // 由 PageParam 重建内部 IPage 适配器（被拦截器填充），再喂给 MyBatis-Plus 的 page()
        val mpPage = MyBatisUtils.buildPage<T>(page)

        @Suppress("UNCHECKED_CAST")
        val result = super<CrudRepository>.page(mpPage as com.baomidou.mybatisplus.core.metadata.IPage<T>, wrapper)
        // 行映射到业务对象 + 边界映射到对外共享 PageResult
        val bRecords = copyList(result.records, bClass)
        return PageResult.of(bRecords, result.total, result.current, result.size)
    }
}

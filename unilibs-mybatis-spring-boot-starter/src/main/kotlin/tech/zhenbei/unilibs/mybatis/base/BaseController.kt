package tech.zhenbei.unilibs.mybatis.base

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.web.bind.annotation.*
import tech.zhenbei.unilibs.mybatis.domain.PageResp
import tech.zhenbei.unilibs.rest.pagination.PageResult
import java.io.Serializable

/**
 * 基础控制器
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
abstract class BaseController<S : IBaseService<T>, T> {

    @Autowired
    protected lateinit var service: S

    @GetMapping(value = ["page"], produces = ["application/json"])
    fun selectPage(
        entity: T,
        @RequestParam("page_no") pageNo: Int?,
        @RequestParam(value = "page_size", defaultValue = "10") pageSize: Int
    ): PageResult<T> {
        requireNotNull(pageNo) { "page_no不能为空" }

        // 内部仍用 PageResp（IPage 适配器）让 MP 拦截器填充，边界映射为对外共享 PageResult
        val mpPage = service.page(PageResp(pageNo.toLong(), pageSize.toLong()), QueryWrapper(entity))
        return PageResult.of(mpPage.records, mpPage.total, mpPage.current, mpPage.size)
    }

    @GetMapping(produces = ["application/json"])
    fun selectList(entity: T): List<T> {
        return service.list(QueryWrapper(entity))
    }

    @GetMapping(value = ["get"], produces = ["application/json"])
    fun get(entity: T): T? {
        return service.getOne(QueryWrapper(entity))
    }

    @GetMapping("/{id}")
    fun get(@PathVariable("id") id: Serializable): T? {
        return service.getById(id)
    }

    @PutMapping
    fun save(@RequestBody entity: T) {
        check(service.save(entity)) { "新增失败" }
    }

    @PutMapping("batch")
    fun batchSave(@RequestBody list: List<T>) {
        check(service.saveBatch(list)) { "批量新增失败" }
    }

    @PostMapping
    fun update(@RequestBody entity: T) {
        check(service.updateById(entity)) { "更新失败" }
    }

    @PostMapping("batch")
    fun batchUpdate(@RequestBody list: List<T>) {
        check(service.updateBatchById(list)) { "批量更新失败" }
    }

    @DeleteMapping("{ids}")
    fun delete(@PathVariable("ids") ids: Array<Serializable>) {
        require(ids.isNotEmpty()) { "id不能为空" }
        check(service.removeByIds(ids.toList())) { "删除失败" }
    }
}

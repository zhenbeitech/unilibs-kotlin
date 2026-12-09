package tech.zhenbei.unilibs.mybatis.interceptor

import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor
import org.apache.ibatis.executor.Executor
import org.apache.ibatis.mapping.BoundSql
import org.apache.ibatis.mapping.MappedStatement
import org.apache.ibatis.session.ResultHandler
import org.apache.ibatis.session.RowBounds
import tech.zhenbei.unilibs.mybatis.util.ParameterUtils

/**
 * 分页拦截器
 * 重构分页插件, 当 size 小于 0 时, 直接设置为 0, 防止错误查询全表
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class UniPaginationInnerInterceptor : PaginationInnerInterceptor() {

    /**
     * 查询前处理
     *
     * @param executor 执行器
     * @param ms 映射语句
     * @param parameter 参数
     * @param rowBounds 行边界
     * @param resultHandler 结果处理器
     * @param boundSql 绑定SQL
     */
    override fun beforeQuery(
        executor: Executor,
        ms: MappedStatement,
        parameter: Any?,
        rowBounds: RowBounds,
        resultHandler: ResultHandler<*>?,
        boundSql: BoundSql
    ) {
        val page = ParameterUtils.findPage(parameter).orElse(null)

        // size 小于 0 直接设置为 0 , 即不查询任何数据
        if (page != null && page.size < 0) {
            page.size = 0
        }

        super.beforeQuery(executor, ms, page, rowBounds, resultHandler, boundSql)
    }
}

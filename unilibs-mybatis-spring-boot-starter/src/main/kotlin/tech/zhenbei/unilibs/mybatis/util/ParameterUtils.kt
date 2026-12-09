package tech.zhenbei.unilibs.mybatis.util

import com.baomidou.mybatisplus.core.metadata.IPage
import java.util.*

/**
 * 参数工具类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object ParameterUtils {

    /**
     * 查找分页参数。
     *
     * 识别任意 MyBatis-Plus [IPage]（包括内部 `PageResp` 适配器），供分页拦截器发现
     * 本次查询要填充的 page 对象。原实现只认 `IPageResp`，现已收敛为更宽的 [IPage]，
     * 与 MyBatis-Plus 自身 `PaginationInnerInterceptor` 的发现语义一致，不会漏识别。
     *
     * @param parameterObject 参数对象
     * @return 分页参数
     */
    fun findPage(parameterObject: Any?): Optional<IPage<*>> {
        if (parameterObject != null) {
            when (parameterObject) {
                is Map<*, *> -> {
                    for (entry in parameterObject.entries) {
                        if (entry.value != null && entry.value is IPage<*>) {
                            return Optional.of(entry.value as IPage<*>)
                        }
                    }
                }

                is IPage<*> -> {
                    return Optional.of(parameterObject)
                }
            }
        }

        return Optional.empty()
    }
}

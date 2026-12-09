package tech.zhenbei.unilibs.mybatis.base

import com.baomidou.mybatisplus.annotation.TableField
import java.io.Serializable
import java.time.LocalDateTime

/**
 * 带时间戳和用户字段的基础模型
 *
 * @param T 实体类型
 * @param ID_TYPE ID类型
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
abstract class BaseTsModel<T : BaseTsModel<T, ID_TYPE>, ID_TYPE : Serializable> : BaseModel<T, ID_TYPE>() {

    @TableField(value = "created_by")
    var createdBy: Long? = null

    @TableField(value = "updated_by")
    var updatedBy: Long? = null

    @TableField(value = "deleted_by")
    var deletedBy: Long? = null

    @TableField(value = "deleted_at")
    var deletedAt: LocalDateTime? = null
}

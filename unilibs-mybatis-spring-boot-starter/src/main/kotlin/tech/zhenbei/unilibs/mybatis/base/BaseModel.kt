package tech.zhenbei.unilibs.mybatis.base

import com.baomidou.mybatisplus.annotation.FieldFill
import com.baomidou.mybatisplus.annotation.IdType
import com.baomidou.mybatisplus.annotation.TableField
import com.baomidou.mybatisplus.annotation.TableId
import com.baomidou.mybatisplus.spring.activerecord.Model
import java.io.Serializable
import java.time.LocalDateTime

/**
 * BaseModel 基础实体模型
 *
 * @param T 实体类型
 * @param ID_TYPE ID类型
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
abstract class BaseModel<T : BaseModel<T, ID_TYPE>, ID_TYPE : Serializable> : Model<T>() {

    @TableId(value = "id", type = IdType.AUTO)
    var id: ID_TYPE? = null

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    var createdAt: LocalDateTime? = null

    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    var updatedAt: LocalDateTime? = null

    override fun pkVal(): Serializable? {
        return this.id
    }
}

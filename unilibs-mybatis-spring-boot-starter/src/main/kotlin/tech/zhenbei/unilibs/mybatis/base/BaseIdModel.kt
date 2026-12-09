package tech.zhenbei.unilibs.mybatis.base

import com.baomidou.mybatisplus.annotation.IdType
import com.baomidou.mybatisplus.annotation.TableId
import com.baomidou.mybatisplus.spring.activerecord.Model
import java.io.Serializable

/**
 * 基础ID模型
 *
 * @param T 实体类型
 * @param ID_TYPE ID类型
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
abstract class BaseIdModel<T : BaseIdModel<T, ID_TYPE>, ID_TYPE : Serializable> : Model<T>() {

    @TableId(value = "id", type = IdType.AUTO)
    var id: ID_TYPE? = null

    override fun pkVal(): Serializable? {
        return this.id
    }
}

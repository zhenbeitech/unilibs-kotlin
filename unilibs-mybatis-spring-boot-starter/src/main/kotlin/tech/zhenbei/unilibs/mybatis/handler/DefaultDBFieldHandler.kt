package tech.zhenbei.unilibs.mybatis.handler

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler
import org.apache.ibatis.reflection.MetaObject
import org.slf4j.LoggerFactory
import java.time.LocalDateTime

/**
 * MybatisPlus 自动填充配置
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class DefaultDBFieldHandler : MetaObjectHandler {

    companion object {
        private val log = LoggerFactory.getLogger(DefaultDBFieldHandler::class.java)
    }

    override fun insertFill(metaObject: MetaObject) {
        log.debug("mybatisplus start insert fill ....")

        // 使用正确的语法调用 strictInsertFill
        this.strictInsertFill(metaObject, "createdAt", LocalDateTime::class.java, LocalDateTime.now())
        this.strictInsertFill(metaObject, "updatedAt", LocalDateTime::class.java, LocalDateTime.now())
    }

    override fun updateFill(metaObject: MetaObject) {
        log.debug("mybatisplus start update fill ....")

        this.strictUpdateFill(metaObject, "updatedAt", LocalDateTime::class.java, LocalDateTime.now())
    }
}
package tech.zhenbei.unilibs.logger.config

import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import tech.zhenbei.unilibs.logger.aop.ControllerLogAspect
import tech.zhenbei.unilibs.logger.aop.MethodLogAspect

/**
 * UniLoggerAutoConfigure
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@AutoConfiguration
class UniLoggerAutoConfiguration {

    @Bean
    @ConditionalOnProperty(prefix = "zhenbei.elk", name = ["enable"], havingValue = "true", matchIfMissing = false)
    fun controllerLoggerByElkAop(): ControllerLogAspect {
        return ControllerLogAspect()
    }

    @Bean
    @ConditionalOnProperty(prefix = "zhenbei.elk", name = ["enable"], havingValue = "true", matchIfMissing = true)
    fun methodLogElkAop(): MethodLogAspect {
        return MethodLogAspect()
    }
}

package tech.zhenbei.unilibs.security.context

import com.alibaba.ttl.TransmittableThreadLocal
import org.springframework.security.core.context.SecurityContext
import org.springframework.security.core.context.SecurityContextHolderStrategy
import org.springframework.security.core.context.SecurityContextImpl
import org.springframework.util.Assert

/**
 * 基于 TransmittableThreadLocal 实现的 Security Context 持有者策略
 * 
 * 目的：避免 @Async 等异步场景下 ThreadLocal 丢失（平台线程池模式）
 * 
 * 注意：
 * - 仅在非虚拟线程模式下使用（spring.threads.virtual.enabled=false 或未配置）
 * - 虚拟线程模式下，Spring Security 使用默认 ThreadLocal 策略配合 DelegatingSecurityContextAsyncTaskExecutor
 * 
 * @see tech.zhenbei.unilibs.security.config.SecurityAutoConfiguration
 * @see tech.zhenbei.unilibs.security.config.VirtualThreadSecurityConfiguration
 */
class TransmittableThreadLocalSecurityContextHolderStrategy : SecurityContextHolderStrategy {

    companion object {
        private val CONTEXT_HOLDER: ThreadLocal<SecurityContext> = TransmittableThreadLocal()
    }

    override fun clearContext() {
        CONTEXT_HOLDER.remove()
    }

    override fun getContext(): SecurityContext {
        var ctx = CONTEXT_HOLDER.get()
        if (ctx == null) {
            ctx = createEmptyContext()
            CONTEXT_HOLDER.set(ctx)
        }
        return ctx
    }

    override fun setContext(context: SecurityContext) {
        Assert.notNull(context, "Only non-null SecurityContext instances are permitted")
        CONTEXT_HOLDER.set(context)
    }

    override fun createEmptyContext(): SecurityContext {
        return SecurityContextImpl()
    }
}

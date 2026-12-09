package tech.zhenbei.unilibs.security.aop

import org.aspectj.lang.ProceedingJoinPoint
import org.aspectj.lang.annotation.Around
import org.aspectj.lang.annotation.Aspect
import org.springframework.http.HttpStatus
import tech.zhenbei.unilibs.common.exception.UniExceptionUtils
import tech.zhenbei.unilibs.security.annotation.PreAuthenticated
import tech.zhenbei.unilibs.security.util.SecurityFrameworkUtils

/**
 * 与 Java 版等价的切面：检查是否已登录
 */
@Aspect
class PreAuthenticatedAspect {

    @Around("@annotation(preAuthenticated)")
    @Throws(Throwable::class)
    fun around(joinPoint: ProceedingJoinPoint, preAuthenticated: PreAuthenticated): Any? {
        if (SecurityFrameworkUtils.getLoginEntity() == null) {
            throw UniExceptionUtils.exception(HttpStatus.UNAUTHORIZED)
        }

        return joinPoint.proceed()
    }
}

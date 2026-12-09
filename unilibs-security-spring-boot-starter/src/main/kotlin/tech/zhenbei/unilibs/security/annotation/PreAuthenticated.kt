package tech.zhenbei.unilibs.security.annotation

/**
 * 声明用户需要登录
 * 
 * 为什么不使用 @PreAuthorize 注解，原因是不通过时，抛出的是认证不通过，而不是未登录
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
annotation class PreAuthenticated
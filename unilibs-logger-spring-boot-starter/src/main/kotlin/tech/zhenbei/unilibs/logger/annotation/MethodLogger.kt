package tech.zhenbei.unilibs.logger.annotation

import kotlin.annotation.AnnotationRetention.RUNTIME
import kotlin.annotation.AnnotationTarget.CLASS
import kotlin.annotation.AnnotationTarget.FUNCTION

/**
 * MethodLogger
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@MustBeDocumented
@Retention(RUNTIME)
@Target(CLASS, FUNCTION)
annotation class MethodLogger(
    val value: String = ""
)

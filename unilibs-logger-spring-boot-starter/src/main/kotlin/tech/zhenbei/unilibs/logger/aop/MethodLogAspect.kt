package tech.zhenbei.unilibs.logger.aop

import cn.hutool.v7.core.annotation.AnnotationUtil
import cn.hutool.v7.core.date.TimeUtil
import cn.hutool.v7.core.text.StrUtil
import org.aspectj.lang.ProceedingJoinPoint
import org.aspectj.lang.annotation.Around
import org.aspectj.lang.annotation.Aspect
import org.aspectj.lang.annotation.Pointcut
import org.aspectj.lang.reflect.MethodSignature
import org.slf4j.LoggerFactory
import tech.zhenbei.unilibs.common.exception.UniBusinessException
import tech.zhenbei.unilibs.common.util.json.JacksonUtils
import tech.zhenbei.unilibs.common.util.lang.ObjectUtils
import tech.zhenbei.unilibs.logger.annotation.MethodLogger
import tech.zhenbei.unilibs.logger.domain.CommonLog
import tech.zhenbei.unilibs.logger.domain.ErrorDetail
import tech.zhenbei.unilibs.logger.enums.LogTypeEnum
import tech.zhenbei.unilibs.logger.enums.ResponseResult
import tech.zhenbei.unilibs.logger.util.LoggerUtils

/**
 * MethodLogAspect
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Aspect
class MethodLogAspect {

    companion object {
        private val log = LoggerFactory.getLogger(MethodLogAspect::class.java)
    }

    @Pointcut("@annotation(tech.zhenbei.unilibs.logger.annotation.MethodLogger)")
    fun point() {
    }

    @Around("point()")
    @Throws(Throwable::class)
    fun around(joinPoint: ProceedingJoinPoint): Any? {
        val methodSignature = joinPoint.signature as MethodSignature
        val method = methodSignature.method

        val methodLogger = AnnotationUtil.getAnnotation(method, MethodLogger::class.java)

        val args = joinPoint.args
        val desc = methodLogger?.value ?: ""
        val className = joinPoint.target.javaClass.name

        val commonElkLog = CommonLog(
            LogTypeEnum.METHOD,
            TimeUtil.now(),
            Thread.currentThread().toString(),
            desc,
            method.name,
            className,
            "UniThreadCustomParam.getParam()",
            args
        )

        return try {
            try {
                val result = joinPoint.proceed(args)

                if (ObjectUtils.isNotEmpty(result)) {
                    commonElkLog.rspParam = JacksonUtils.convertJsonStr(result)
                }

                commonElkLog.responseResult = ResponseResult.SUCCESS

                result
            } catch (ex: UniBusinessException) {
                commonElkLog.responseResult = ResponseResult.BUSINESS_ERROR
                val errorDetail = ErrorDetail(
                    StrUtil.removeAllLineBreaks(ex.message),
                    ex.javaClass.toString(),
                    LoggerUtils.getErrorLog(ex)
                )
                commonElkLog.errorDetail = errorDetail

                throw ex
            } catch (ex: Exception) {
                commonElkLog.responseResult = ResponseResult.SYS_ERROR
                val errorDetail = ErrorDetail(
                    StrUtil.removeAllLineBreaks(ex.message),
                    ex.javaClass.toString(),
                    LoggerUtils.getErrorLog(ex)
                )
                commonElkLog.errorDetail = errorDetail

                throw ex
            }
        } finally {
            commonElkLog.opsEndTime = TimeUtil.now()
            commonElkLog.methodLog()
            // UniThreadCustomParam.removeParam()
        }
    }
}

package tech.zhenbei.unilibs.logger.aop

import cn.hutool.v7.core.date.TimeUtil
import cn.hutool.v7.core.text.StrUtil
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.aspectj.lang.ProceedingJoinPoint
import org.aspectj.lang.annotation.Around
import org.aspectj.lang.annotation.Aspect
import org.aspectj.lang.annotation.Pointcut
import org.aspectj.lang.reflect.MethodSignature
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes
import org.springframework.web.multipart.MultipartFile
import tech.zhenbei.unilibs.common.constant.HttpHeaderConstant
import tech.zhenbei.unilibs.common.exception.UniBusinessException
import tech.zhenbei.unilibs.common.util.ip.IPUtils
import tech.zhenbei.unilibs.common.util.json.JacksonUtils
import tech.zhenbei.unilibs.logger.domain.CommonLog
import tech.zhenbei.unilibs.logger.domain.ErrorDetail
import tech.zhenbei.unilibs.logger.enums.LogTypeEnum
import tech.zhenbei.unilibs.logger.enums.ResponseResult
import tech.zhenbei.unilibs.logger.util.LoggerUtils

/**
 * ControllerLogElkAspect
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Aspect
class ControllerLogAspect {

    @Pointcut("@within(org.springframework.web.bind.annotation.RestController))")
    fun point() {
    }

    @Around("point()")
    @Throws(Throwable::class)
    fun around(joinPoint: ProceedingJoinPoint): Any? {
        val methodSignature = joinPoint.signature as MethodSignature
        val method = methodSignature.method

        val args = joinPoint.args
        val argNames = methodSignature.parameterNames
        val reqParam = arrayOfNulls<Any>(args.size)

        val sb = StringBuilder()

        for (i in args.indices) {
            val arg = args[i]
            val argName = argNames[i]

            if (arg != null && arg !is HttpServletResponse && arg !is HttpServletRequest) {
                when (arg) {
                    is MultipartFile -> {
                        sb.append(String.format("请求参数[%s]为文件: ", argName))
                            .append(arg.originalFilename)
                            .append(", 大小为: ")
                            .append(arg.size)
                        reqParam[i] = sb.toString()
                    }

                    else -> {
                        reqParam[i] = arg
                    }
                }
            }
        }

        val attributes = RequestContextHolder.getRequestAttributes() as ServletRequestAttributes
        val request = attributes.request
        val authHeader = request.getHeader(HttpHeaderConstant.AUTHORIZATION)

        val className = joinPoint.target.javaClass.name
        val ipAddr = IPUtils.getIPAddr(request)

        val commonLog = CommonLog(
            LogTypeEnum.CONTROLLER,
            TimeUtil.now(),
            Thread.currentThread().toString(),
            request.serverName,
            ipAddr,
            "",
            request.requestURI,
            request.method,
            authHeader,
            method.name,
            className,
            "getParam()",
            reqParam.filterNotNull().toTypedArray()
        )

        return try {
            try {
                val result = joinPoint.proceed(args)

                commonLog.responseResult = ResponseResult.SUCCESS
                commonLog.rspParam = JacksonUtils.convertJsonStr(result)
                commonLog.opsEndTime = TimeUtil.now()

                result
            } catch (businessException: UniBusinessException) {
                commonLog.responseResult = ResponseResult.BUSINESS_ERROR

                val errorDetail = ErrorDetail(
                    StrUtil.removeAllLineBreaks(businessException.message),
                    businessException.javaClass.toString(),
                    LoggerUtils.getErrorLog(businessException)
                )
                commonLog.errorDetail = errorDetail

                throw businessException
            } catch (exception: Exception) {
                commonLog.responseResult = ResponseResult.SYS_ERROR

                val errorDetail = ErrorDetail(
                    StrUtil.removeAllLineBreaks(exception.message),
                    exception.javaClass.toString(),
                    LoggerUtils.getErrorLog(exception)
                )
                commonLog.errorDetail = errorDetail

                throw exception
            }
        } finally {
            commonLog.opsEndTime = TimeUtil.now()
            commonLog.controllerLog()
            // UniThreadCustomParam.removeParam()
        }
    }
}

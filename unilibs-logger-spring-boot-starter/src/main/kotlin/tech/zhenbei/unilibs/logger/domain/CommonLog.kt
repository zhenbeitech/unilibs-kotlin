package tech.zhenbei.unilibs.logger.domain

import cn.hutool.v7.core.date.TimeUtil
import org.slf4j.LoggerFactory
import tech.zhenbei.unilibs.common.util.json.JacksonUtils
import tech.zhenbei.unilibs.common.util.lang.ObjectUtils
import tech.zhenbei.unilibs.common.util.string.StringUtils
import tech.zhenbei.unilibs.logger.enums.LogTypeEnum
import tech.zhenbei.unilibs.logger.enums.ResponseResult
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * CommonLog
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
data class CommonLog(
    var logType: LogTypeEnum? = null,
    var responseResult: ResponseResult? = null,
    var opsStartTime: LocalDateTime? = null,
    var opsEndTime: LocalDateTime? = null,
    var thread: String? = null,
    var domain: String? = null,
    var ipAddr: String? = null,
    var desc: String? = null,
    var uri: String? = null,
    var requestMethod: String? = null,
    var token: String? = null,
    var methodName: String? = null,
    var className: String? = null,
    var customParam: String? = null,
    var reqParam: Array<Any>? = null,
    var rspParam: Any? = null,
    var errorDetail: ErrorDetail? = null
) {

    companion object {
        private val log = LoggerFactory.getLogger(CommonLog::class.java)
    }

    constructor(
        logType: LogTypeEnum,
        opsStartTime: LocalDateTime,
        thread: String,
        domain: String,
        ipAddr: String,
        desc: String,
        uri: String,
        requestMethod: String,
        token: String,
        methodName: String,
        className: String,
        customParam: String,
        reqParam: Array<Any>
    ) : this(
        logType = logType,
        responseResult = null,
        opsStartTime = opsStartTime,
        opsEndTime = null,
        thread = thread,
        domain = domain,
        ipAddr = ipAddr,
        desc = desc,
        uri = uri,
        requestMethod = requestMethod,
        token = token,
        methodName = methodName,
        className = className,
        customParam = customParam,
        reqParam = reqParam,
        rspParam = null,
        errorDetail = null
    )

    constructor(
        logType: LogTypeEnum,
        opsStartTime: LocalDateTime,
        thread: String,
        desc: String,
        methodName: String,
        className: String,
        customParam: String,
        reqParam: Array<Any>
    ) : this(
        logType = logType,
        responseResult = null,
        opsStartTime = opsStartTime,
        opsEndTime = null,
        thread = thread,
        domain = null,
        ipAddr = null,
        desc = desc,
        uri = null,
        requestMethod = null,
        token = null,
        methodName = methodName,
        className = className,
        customParam = customParam,
        reqParam = reqParam,
        rspParam = null,
        errorDetail = null
    )

    fun controllerLog() {
        val reqParamStr = if (ObjectUtils.isNotEmpty(reqParam) && StringUtils.isNotEmpty(reqParam.toString())) {
            JacksonUtils.convertJsonStr(reqParam as Any)
        } else ""

        val respParamStr = if (ObjectUtils.isNotEmpty(rspParam) && StringUtils.isNotEmpty(rspParam.toString())) {
            JacksonUtils.convertJsonStr(rspParam!!)
        } else ""

        val responseResultName = responseResult?.getName() ?: ResponseResult.NONE.getName()
        val opsStartTimeStr = opsStartTime?.let { TimeUtil.formatNormal(it) } ?: ""
        val opsEndTimeStr = opsEndTime?.let { TimeUtil.formatNormal(it) } ?: ""
        val duration = if (opsStartTime != null && opsEndTime != null) {
            TimeUtil.between(opsStartTime, opsEndTime, ChronoUnit.MILLIS).toString()
        } else "0"

        if (errorDetail == null) {
            log.info(
                "日志类型:{},返回结果:{},操作开始时间:{},操作结束时间:{},操作持续时间:{},线程信息:{},域名:{},IP地址:{},描述:{}," +
                        "请求路径:{},请求方式:{},Token值:{},类名:{},方法名:{},自定义记录参数:{},请求参数:{},返回参数:{}",
                logType?.getName(),
                responseResultName,
                opsStartTimeStr,
                opsEndTimeStr,
                duration,
                thread,
                domain,
                ipAddr,
                desc,
                uri,
                requestMethod,
                token,
                className,
                methodName,
                customParam,
                reqParamStr,
                respParamStr
            )
        } else {
            log.info(
                "日志类型:{},返回结果:{},操作开始时间:{},操作结束时间:{},操作持续时间:{},线程信息:{},域名:{},IP地址:{},描述:{}," +
                        "请求路径:{},请求方式:{},Token值:{},类名:{},方法名:{},自定义记录参数:{},请求参数:{},异常类:{},异常内容:{},异常详情:{}",
                logType?.getName(),
                responseResultName,
                opsStartTimeStr,
                opsEndTimeStr,
                duration,
                thread,
                domain,
                ipAddr,
                desc,
                uri,
                requestMethod,
                token,
                className,
                methodName,
                customParam,
                reqParamStr,
                errorDetail!!.errClass,
                errorDetail!!.content,
                JacksonUtils.convertJsonStr(errorDetail!!.errDetails ?: emptyList<String>())
            )
        }
    }

    fun methodLog() {
        val reqParamStr = if (ObjectUtils.isNotEmpty(reqParam) && StringUtils.isNotEmpty(reqParam.toString())) {
            JacksonUtils.convertJsonStr(reqParam as Any)
        } else ""

        val respParamStr = if (ObjectUtils.isNotEmpty(rspParam) && StringUtils.isNotEmpty(rspParam.toString())) {
            JacksonUtils.convertJsonStr(rspParam!!)
        } else ""

        val responseResultName = responseResult?.getName() ?: ResponseResult.NONE.getName()
        val opsStartTimeStr = opsStartTime?.let { TimeUtil.formatNormal(it) } ?: ""
        val opsEndTimeStr = opsEndTime?.let { TimeUtil.formatNormal(it) } ?: ""
        val duration = if (opsStartTime != null && opsEndTime != null) {
            TimeUtil.between(opsStartTime, opsEndTime, ChronoUnit.MILLIS).toString()
        } else "0"

        if (errorDetail == null) {
            log.info(
                "日志类型:{},返回结果:{},操作开始时间:{},操作结束时间:{},操作持续时间:{},线程信息:{},描述:{},类名:{},方法名:{}," +
                        "自定义记录参数:{},请求参数:{},返回参数:{}",
                logType?.getName(),
                responseResultName,
                opsStartTimeStr,
                opsEndTimeStr,
                duration,
                thread,
                desc,
                className,
                methodName,
                customParam,
                reqParamStr,
                respParamStr
            )
        } else {
            log.info(
                "日志类型:{},返回结果:{},操作开始时间:{},操作结束时间:{},操作持续时间:{},线程信息:{},描述:{},类名:{},方法名:{}," +
                        "自定义记录参数:{},请求参数:{},异常类:{},异常内容:{},异常详情:{}",
                logType?.getName(),
                responseResultName,
                opsStartTimeStr,
                opsEndTimeStr,
                duration,
                thread,
                desc,
                className,
                methodName,
                customParam,
                reqParamStr,
                errorDetail!!.errClass,
                errorDetail!!.content,
                JacksonUtils.convertJsonStr(errorDetail!!.errDetails ?: emptyList<String>())
            )
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as CommonLog

        if (logType != other.logType) return false
        if (responseResult != other.responseResult) return false
        if (opsStartTime != other.opsStartTime) return false
        if (opsEndTime != other.opsEndTime) return false
        if (thread != other.thread) return false
        if (domain != other.domain) return false
        if (ipAddr != other.ipAddr) return false
        if (desc != other.desc) return false
        if (uri != other.uri) return false
        if (requestMethod != other.requestMethod) return false
        if (token != other.token) return false
        if (methodName != other.methodName) return false
        if (className != other.className) return false
        if (customParam != other.customParam) return false
        if (reqParam != null) {
            if (other.reqParam == null) return false
            if (!reqParam.contentEquals(other.reqParam)) return false
        } else if (other.reqParam != null) return false
        if (rspParam != other.rspParam) return false
        if (errorDetail != other.errorDetail) return false

        return true
    }

    override fun hashCode(): Int {
        var result = logType?.hashCode() ?: 0
        result = 31 * result + (responseResult?.hashCode() ?: 0)
        result = 31 * result + (opsStartTime?.hashCode() ?: 0)
        result = 31 * result + (opsEndTime?.hashCode() ?: 0)
        result = 31 * result + (thread?.hashCode() ?: 0)
        result = 31 * result + (domain?.hashCode() ?: 0)
        result = 31 * result + (ipAddr?.hashCode() ?: 0)
        result = 31 * result + (desc?.hashCode() ?: 0)
        result = 31 * result + (uri?.hashCode() ?: 0)
        result = 31 * result + (requestMethod?.hashCode() ?: 0)
        result = 31 * result + (token?.hashCode() ?: 0)
        result = 31 * result + (methodName?.hashCode() ?: 0)
        result = 31 * result + (className?.hashCode() ?: 0)
        result = 31 * result + (customParam?.hashCode() ?: 0)
        result = 31 * result + (reqParam?.contentHashCode() ?: 0)
        result = 31 * result + (rspParam?.hashCode() ?: 0)
        result = 31 * result + (errorDetail?.hashCode() ?: 0)
        return result
    }
}

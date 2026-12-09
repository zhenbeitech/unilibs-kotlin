package tech.zhenbei.unilibs.web.util

import cn.hutool.v7.core.io.IORuntimeException
import cn.hutool.v7.core.io.IoUtil
import cn.hutool.v7.core.text.StrUtil
import jakarta.servlet.ServletRequest
import org.springframework.http.MediaType
import java.io.IOException

/**
 * JakartaServletUtils
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object JakartaServletUtils {

    /**
     * 获取请求体
     * 调用该方法后，getParam方法将失效
     *
     * @param request [ServletRequest]
     * @return 获得请求体
     */
    fun getBody(request: ServletRequest): String {
        try {
            request.reader.use { reader ->
                return IoUtil.read(reader)
            }
        } catch (e: IOException) {
            throw IORuntimeException(e)
        }
    }

    /**
     * 获取请求体byte[]
     * 调用该方法后，getParam方法将失效
     *
     * @param request [ServletRequest]
     * @return 获得请求体byte[]
     */
    fun getBodyBytes(request: ServletRequest): ByteArray {
        try {
            return IoUtil.readBytes(request.inputStream)
        } catch (e: IOException) {
            throw IORuntimeException(e)
        }
    }

    /**
     * 判断是否为JSON请求
     *
     * @param request 请求对象
     * @return 是否为JSON请求
     */
    fun isJsonRequest(request: ServletRequest): Boolean {
        return StrUtil.startWithIgnoreCase(request.contentType, MediaType.APPLICATION_JSON_VALUE)
    }

    /**
     * 返回 TEXT_HTML 字符串
     */
    @JvmStatic
    fun writeText(response: jakarta.servlet.http.HttpServletResponse, data: String) {
        write(response, data, MediaType.TEXT_HTML)
    }

    /**
     * 写入响应内容
     */
    @JvmStatic
    fun write(response: jakarta.servlet.http.HttpServletResponse, text: String, contentType: MediaType) {
        response.contentType = contentType.toString()
        response.characterEncoding = "UTF-8"
        try {
            response.writer.use { writer ->
                writer.write(text)
                writer.flush()
            }
        } catch (e: IOException) {
            throw IORuntimeException(e)
        }
    }
}

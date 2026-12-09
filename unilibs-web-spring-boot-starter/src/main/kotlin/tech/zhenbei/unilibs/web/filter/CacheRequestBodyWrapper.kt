package tech.zhenbei.unilibs.web.filter

import jakarta.servlet.ReadListener
import jakarta.servlet.ServletInputStream
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletRequestWrapper
import tech.zhenbei.unilibs.web.util.JakartaServletUtils
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStreamReader

/**
 * Request Body 缓存 Wrapper
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class CacheRequestBodyWrapper(request: HttpServletRequest) : HttpServletRequestWrapper(request) {

    /**
     * 缓存的内容
     */
    private val body: ByteArray = JakartaServletUtils.getBodyBytes(request)

    @Throws(IOException::class)
    override fun getReader(): BufferedReader {
        return BufferedReader(InputStreamReader(this.inputStream))
    }

    @Throws(IOException::class)
    override fun getInputStream(): ServletInputStream {
        val inputStream = ByteArrayInputStream(body)
        // 返回 ServletInputStream
        return object : ServletInputStream() {
            @Throws(IOException::class)
            override fun read(): Int {
                return inputStream.read()
            }

            override fun isFinished(): Boolean {
                return false
            }

            override fun isReady(): Boolean {
                return false
            }

            override fun setReadListener(readListener: ReadListener) {
                // 空实现
            }
        }
    }
}

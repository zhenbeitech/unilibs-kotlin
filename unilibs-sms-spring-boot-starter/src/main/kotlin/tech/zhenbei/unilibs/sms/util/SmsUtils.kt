package tech.zhenbei.unilibs.sms.util

import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.slf4j.LoggerFactory

/**
 * SmsUtils
 *
 * 第三方短信验证码发送工具（示例实现）
 */
object SmsUtils {

    private val log = LoggerFactory.getLogger(SmsUtils::class.java)
    private val client = OkHttpClient()

    /**
     * 发送短信验证码
     *
     * @param mobile 手机号
     * @param code 验证码
     * @return 返回第三方服务的响应字符串
     */
    @JvmStatic
    fun send(mobile: String, code: String): String {
        var result = "{\"code\":\"error\",\"msg\":\"系统繁忙,发送短信失败\",\"smUuid\":\"\"}"

        return try {
            val httpUrl = HttpUrl.Builder()
                .scheme("http")
                .host("sms.xxx.com")
                .addPathSegments("api/sms/send")
                .addQueryParameter("pid", "1742")
                .addQueryParameter("password", "youpin")
                .addQueryParameter("sign", "【优易】")
                .addQueryParameter("content", "尊敬的用户,$code")
                .addQueryParameter("mobile", mobile)
                .build()

            val request = Request.Builder()
                .url(httpUrl)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    log.error("发送短信失败，HTTP状态码: {}", response.code)
                    result
                } else {
                    // okhttp 4.x 的 body 可空；成功响应体为 null（实际不可达）时回落错误 JSON，
                    // 与本函数其余失败路径同值
                    response.body?.string() ?: result
                }
            }
        } catch (e: Exception) {
            log.error("发送短信失败", e)
            result
        }
    }
}

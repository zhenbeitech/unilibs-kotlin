package tech.zhenbei.unilibs.common.util.http

import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * URL工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码依赖StringUtils，形成循环依赖
 * 2. ❌ URL参数拼接逻辑不够完善
 * 3. ❌ 缺乏URL编码解码功能
 * 4. ❌ isChildOf方法逻辑有问题（应该是startsWith不是indexOf）
 * 5. ✅ 改进：使用Kotlin标准库替代外部依赖
 * 6. ✅ 改进：提供完整的URL操作功能
 * 7. ✅ 改进：修复逻辑错误
 * 8. ✅ 改进：添加URL编码解码支持
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object UrlUtils {

    const val URL_QUERY_SPLIT = "?"
    const val URL_QUERY_CONNECTOR = "&"
    const val URL_PARAM_SEPARATOR = "="

    // ================================ URL匹配检查 ================================

    /**
     * 检查当前URL是否是父URL的子路径
     * 修复原版逻辑错误：应该检查是否以父URL开头
     */
    @JvmStatic
    fun isChildOf(currentUrl: String?, parentUrls: Array<String>, excludeUrls: Array<String> = emptyArray()): Boolean {
        if (currentUrl.isNullOrBlank()) return false

        // 先检查排除列表
        for (excludeUrl in excludeUrls) {
            if (currentUrl.startsWith(excludeUrl)) {
                return false
            }
        }

        // 再检查父URL列表
        for (parentUrl in parentUrls) {
            if (currentUrl.startsWith(parentUrl)) {
                return true
            }
        }

        return false
    }

    /**
     * 检查URL是否匹配任何一个模式
     */
    @JvmStatic
    fun matchesAny(url: String?, patterns: Array<String>): Boolean {
        if (url.isNullOrBlank() || patterns.isEmpty()) return false

        return patterns.any { pattern ->
            when {
                pattern.contains("*") -> {
                    // 简单的通配符匹配
                    val regex = pattern.replace("*", ".*").toRegex()
                    regex.matches(url)
                }

                else -> url.startsWith(pattern)
            }
        }
    }

    // ================================ URL参数处理 ================================

    /**
     * 向URL添加参数字符串
     */
    @JvmStatic
    fun appendParams(url: String?, params: String?): String {
        if (url.isNullOrBlank()) return ""
        if (params.isNullOrBlank()) return url

        val separator = if (url.contains(URL_QUERY_SPLIT)) URL_QUERY_CONNECTOR else URL_QUERY_SPLIT
        return url + separator + params
    }

    /**
     * 向URL添加参数Map
     */
    @JvmStatic
    fun appendParams(url: String?, params: Map<String, String?>?): String {
        if (params.isNullOrEmpty()) return url ?: ""

        val paramString = params.entries
            .filter { it.key.isNotBlank() && it.value != null }
            .joinToString(URL_QUERY_CONNECTOR) {
                "${urlEncode(it.key)}=${urlEncode(it.value ?: "")}"
            }

        return appendParams(url, paramString)
    }

    /**
     * 向URL添加单个参数
     */
    @JvmStatic
    fun appendParam(url: String?, key: String, value: String?): String {
        if (key.isBlank()) return url ?: ""
        if (value == null) return url ?: ""

        val paramString = "${urlEncode(key)}=${urlEncode(value)}"
        return appendParams(url, paramString)
    }

    // ================================ URL编码解码 ================================

    /**
     * URL编码
     */
    @JvmStatic
    fun urlEncode(text: String): String {
        return URLEncoder.encode(text, StandardCharsets.UTF_8)
    }

    /**
     * URL解码
     */
    @JvmStatic
    fun urlDecode(text: String): String {
        return URLDecoder.decode(text, StandardCharsets.UTF_8)
    }

    // ================================ URL解析 ================================

    /**
     * 解析URL参数为Map
     */
    @JvmStatic
    fun parseParams(url: String?): Map<String, String> {
        if (url.isNullOrBlank()) return emptyMap()

        val queryStart = url.indexOf(URL_QUERY_SPLIT)
        if (queryStart == -1) return emptyMap()

        val query = url.substring(queryStart + 1)
        return parseQueryString(query)
    }

    /**
     * 解析查询字符串为Map
     */
    @JvmStatic
    fun parseQueryString(query: String?): Map<String, String> {
        if (query.isNullOrBlank()) return emptyMap()

        return query.split(URL_QUERY_CONNECTOR)
            .mapNotNull { param ->
                val parts = param.split(URL_PARAM_SEPARATOR, limit = 2)
                if (parts.size == 2) {
                    urlDecode(parts[0]) to urlDecode(parts[1])
                } else null
            }
            .toMap()
    }

    /**
     * 获取URL的基础部分（不包含查询参数）
     */
    @JvmStatic
    fun getBasePath(url: String?): String? {
        if (url.isNullOrBlank()) return null

        val queryStart = url.indexOf(URL_QUERY_SPLIT)
        return if (queryStart == -1) url else url.substring(0, queryStart)
    }

    /**
     * 获取URL的查询字符串部分
     */
    @JvmStatic
    fun getQueryString(url: String?): String? {
        if (url.isNullOrBlank()) return null

        val queryStart = url.indexOf(URL_QUERY_SPLIT)
        return if (queryStart == -1) null else url.substring(queryStart + 1)
    }

    // ================================ URL构建 ================================

    /**
     * 构建URL
     */
    @JvmStatic
    fun buildUrl(basePath: String, params: Map<String, String?> = emptyMap()): String {
        return appendParams(basePath, params)
    }

    /**
     * 构建URL（带路径参数）
     */
    @JvmStatic
    fun buildUrl(basePath: String, pathParams: Array<String>, queryParams: Map<String, String?> = emptyMap()): String {
        val fullPath = if (pathParams.isEmpty()) {
            basePath
        } else {
            val separator = if (basePath.endsWith("/")) "" else "/"
            basePath + separator + pathParams.joinToString("/") { urlEncode(it) }
        }

        return appendParams(fullPath, queryParams)
    }

    // ================================ URL验证 ================================

    /**
     * 验证URL格式是否正确
     */
    @JvmStatic
    fun isValidUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false

        return try {
            java.net.URI(url).toURL()
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 验证是否为HTTP/HTTPS URL
     */
    @JvmStatic
    fun isHttpUrl(url: String?): Boolean {
        if (!isValidUrl(url)) return false
        return url!!.startsWith("http://", ignoreCase = true) ||
                url.startsWith("https://", ignoreCase = true)
    }

    /**
     * 验证是否为HTTPS URL
     */
    @JvmStatic
    fun isHttpsUrl(url: String?): Boolean {
        if (!isValidUrl(url)) return false
        return url!!.startsWith("https://", ignoreCase = true)
    }

    // ================================ 向下兼容方法 ================================

    /**
     * 兼容原版方法名
     */
    @JvmStatic
    @Deprecated("使用appendParams替代", ReplaceWith("appendParams(url, params)"))
    fun compat(url: String?, params: String?): String {
        return appendParams(url, params)
    }

    /**
     * 兼容原版方法名
     */
    @JvmStatic
    @Deprecated("使用appendParams替代", ReplaceWith("appendParams(url, params)"))
    fun compat(url: String?, params: Map<String, String?>?): String {
        return appendParams(url, params)
    }
}

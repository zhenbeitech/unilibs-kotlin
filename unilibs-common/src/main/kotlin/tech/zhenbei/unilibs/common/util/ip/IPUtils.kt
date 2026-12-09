package tech.zhenbei.unilibs.common.util.ip

import jakarta.servlet.http.HttpServletRequest
import tech.zhenbei.unilibs.common.util.string.StringUtils
import java.net.InetAddress
import java.net.UnknownHostException

/**
 * IPUtils - IP地址工具类
 * 
 * 提供获取客户端真实IP地址的方法，支持多种代理环境
 * 
 * 迁移标识的问题：
 * 1. 原代码中有重复的IP获取逻辑，可以优化
 * 2. 异常处理可以更加完善
 * 3. 可以添加IP地址验证功能
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object IPUtils {

    private const val IP_UTILS_FLAG = ","
    private const val UNKNOWN = "unknown"
    private const val LOCALHOST_IP = "0:0:0:0:0:0:0:1"
    private const val LOCALHOST_IP1 = "127.0.0.1"

    /**
     * 获取客户端真实IP地址
     * 
     * 支持多种代理环境：Squid、Apache、WebLogic、Nginx等
     */
    @JvmStatic
    fun getIPAddr(request: HttpServletRequest): String {
        var ip: String? = null

        // 按优先级依次获取各种代理头
        val headers = arrayOf(
            "X-Forwarded-For",      // Squid 服务代理
            "Proxy-Client-IP",      // Apache 服务代理
            "WL-Proxy-Client-IP",   // WebLogic 服务代理
            "HTTP_CLIENT_IP",       // 有些代理服务器
            "X-Real-IP"             // Nginx 服务代理
        )

        for (header in headers) {
            val ipAddresses = request.getHeader(header)
            if (isValidIP(ipAddresses)) {
                // 有些网络通过多层代理，那么获取到的IP就会有多个，一般都是通过逗号分割开来
                // 第一个IP为客户端的真实IP
                ip = ipAddresses!!.split(",")[0].trim()
                break
            }
        }

        // 如果还获取不到，最后通过 request.getRemoteAddr() 获取
        if (!isValidIP(ip)) {
            ip = request.remoteAddr
        }

        // 处理本地地址
        if (isLocalHost(ip)) {
            try {
                val iNet = InetAddress.getLocalHost()
                ip = iNet.hostAddress
            } catch (e: UnknownHostException) {
                println("getClientIp error: ${e.message}")
            }
        }

        // 如果IP中包含逗号，取第一个
        if (!ip.isNullOrEmpty() && ip.contains(",")) {
            ip = ip.substring(0, ip.indexOf(","))
        }

        return ip ?: ""
    }

    /**
     * 通过Host头获取IP地址
     */
    @JvmStatic
    fun getIPByHost(request: HttpServletRequest): String? {
        var ipHost = request.getHeader("host") ?: return null

        // host 有可能获取到 ip + 端口/域名/域名 + 端口
        if (ipHost.contains(":")) {
            ipHost = ipHost.split(":")[0]
        }

        return try {
            val addresses = InetAddress.getByName(ipHost)
            addresses.hostAddress
        } catch (e: UnknownHostException) {
            println("getIPByHost error: ${e.message}")
            null
        }
    }

    /**
     * 验证IP地址是否有效
     */
    private fun isValidIP(ip: String?): Boolean {
        return !ip.isNullOrEmpty() &&
                !UNKNOWN.equals(ip, ignoreCase = true) &&
                !StringUtils.isEmpty(ip)
    }

    /**
     * 检查是否为本地地址
     */
    private fun isLocalHost(ip: String?): Boolean {
        return LOCALHOST_IP1.equals(ip, ignoreCase = true) ||
                LOCALHOST_IP.equals(ip, ignoreCase = true)
    }

    /**
     * 验证IP地址格式是否正确
     */
    @JvmStatic
    fun isValidIPAddress(ip: String?): Boolean {
        if (ip.isNullOrBlank()) {
            return false
        }

        val ipv4Pattern = Regex(
            "^((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$"
        )

        return ipv4Pattern.matches(ip)
    }

    /**
     * 检查IP是否为内网地址
     */
    @JvmStatic
    fun isInternalIP(ip: String?): Boolean {
        if (!isValidIPAddress(ip)) {
            return false
        }

        val parts = ip!!.split(".")
        if (parts.size != 4) {
            return false
        }

        try {
            val first = parts[0].toInt()
            val second = parts[1].toInt()

            return when {
                first == 10 -> true                          // 10.0.0.0/8
                first == 172 && second in 16..31 -> true     // 172.16.0.0/12
                first == 192 && second == 168 -> true        // 192.168.0.0/16
                first == 127 -> true                         // 127.0.0.0/8 本地回环
                else -> false
            }
        } catch (e: NumberFormatException) {
            return false
        }
    }

    /**
     * 获取本机IP地址
     */
    @JvmStatic
    fun getLocalIP(): String? {
        return try {
            val iNet = InetAddress.getLocalHost()
            iNet.hostAddress
        } catch (e: UnknownHostException) {
            println("getLocalIP error: ${e.message}")
            null
        }
    }

    /**
     * 获取本机主机名
     */
    @JvmStatic
    fun getLocalHostName(): String? {
        return try {
            val iNet = InetAddress.getLocalHost()
            iNet.hostName
        } catch (e: UnknownHostException) {
            println("getLocalHostName error: ${e.message}")
            null
        }
    }
}

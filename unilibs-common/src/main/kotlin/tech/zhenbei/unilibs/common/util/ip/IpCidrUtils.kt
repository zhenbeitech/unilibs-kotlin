package tech.zhenbei.unilibs.common.util.ip

import java.net.InetAddress

/**
 * IP / CIDR 匹配工具（纯逻辑，无副作用）。
 *
 * 支持 IPv4 与 IPv6，CIDR 前缀长度按地址族自动判定上限。
 * 与 [IPUtils]（取真实 IP）互补：本类只做格式校验与范围匹配。
 *
 * @author UIAM Team
 */
object IpCidrUtils {

    /** 校验 IP 或 CIDR 格式是否合法；合法返回 true。 */
    @JvmStatic
    fun isValid(ipOrCidr: String): Boolean = try {
        if (ipOrCidr.contains("/")) {
            val parts = ipOrCidr.split("/")
            if (parts.size != 2) return false
            val prefix = parts[1].toIntOrNull() ?: return false
            val addr = InetAddress.getByName(parts[0])
            val maxPrefix = if (addr.address.size == 16) 128 else 32
            prefix in 0..maxPrefix
        } else {
            InetAddress.getByName(ipOrCidr)
            true
        }
    } catch (e: Exception) {
        false
    }

    /**
     * 判断 [targetIp] 是否落在 [ipOrCidr] 范围内。
     *
     * - 单 IP：精确匹配
     * - CIDR：前缀匹配
     * - 异常或地址族不一致：返回 false
     */
    @JvmStatic
    fun matches(ipOrCidr: String?, targetIp: String): Boolean {
        if (ipOrCidr.isNullOrBlank()) return false
        return try {
            val target = InetAddress.getByName(targetIp)
            if (ipOrCidr.contains("/")) {
                val parts = ipOrCidr.split("/")
                val base = InetAddress.getByName(parts[0])
                val prefixLen = parts[1].toInt()
                inSameCidr(base, target, prefixLen)
            } else {
                val base = InetAddress.getByName(ipOrCidr)
                base == target
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun inSameCidr(base: InetAddress, target: InetAddress, prefixLen: Int): Boolean {
        val baseBytes = base.address
        val targetBytes = target.address
        if (baseBytes.size != targetBytes.size) return false
        val fullBytes = prefixLen / 8
        val remainBits = prefixLen % 8

        for (i in 0 until fullBytes) {
            if (baseBytes[i] != targetBytes[i]) return false
        }

        if (remainBits > 0 && fullBytes < baseBytes.size) {
            val mask = (0xFF shl (8 - remainBits)) and 0xFF

            if ((baseBytes[fullBytes].toInt() and mask) != (targetBytes[fullBytes].toInt() and mask)) {
                return false
            }
        }

        return true
    }
}

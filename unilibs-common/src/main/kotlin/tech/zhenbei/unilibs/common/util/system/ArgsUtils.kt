package tech.zhenbei.unilibs.common.util.system

import tech.zhenbei.unilibs.common.exception.UniRuntimeException

/**
 * 命令行参数工具类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object ArgsUtils {

    /**
     * 将命令行参数转换为Map
     * 支持格式：--key=value 或 -key=value
     * 
     * @param args 命令行参数数组
     * @return 参数映射，键值对形式
     * @throws UniRuntimeException 参数格式错误时抛出
     */
    @JvmStatic
    fun argsToMap(args: Array<String>?): Map<String, String> {
        if (args.isNullOrEmpty()) {
            return emptyMap()
        }

        return args.associate { arg ->
            val cleanArg = arg.replaceFirst(Regex("^-+"), "")
            val parts = cleanArg.split("=", limit = 2)

            require(parts.size == 2) {
                "命令行格式错误：'$arg'，期望格式为 --key=value 或 -key=value"
            }

            parts[0] to parts[1]
        }
    }

    /**
     * 获取指定键的命令行参数值
     * 
     * @param args 命令行参数数组
     * @param key 参数键
     * @return 参数值，如果不存在则返回null
     */
    @JvmStatic
    fun getArg(args: Array<String>?, key: String): String? {
        return argsToMap(args)[key]
    }

    /**
     * 获取指定键的命令行参数值，如果不存在则返回默认值
     * 
     * @param args 命令行参数数组
     * @param key 参数键
     * @param defaultValue 默认值
     * @return 参数值或默认值
     */
    @JvmStatic
    fun getArg(args: Array<String>?, key: String, defaultValue: String): String {
        return getArg(args, key) ?: defaultValue
    }

    /**
     * 检查是否包含指定的参数键
     * 
     * @param args 命令行参数数组
     * @param key 参数键
     * @return 是否包含该参数
     */
    @JvmStatic
    fun hasArg(args: Array<String>?, key: String): Boolean {
        return argsToMap(args).containsKey(key)
    }
}

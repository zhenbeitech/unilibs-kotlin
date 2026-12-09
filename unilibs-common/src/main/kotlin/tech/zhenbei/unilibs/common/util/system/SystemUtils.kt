package tech.zhenbei.unilibs.common.util.system

/**
 * 系统属性工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码依赖StringUtils内部工具类
 * 2. ❌ getProperty方法逻辑冗余，多次获取相同属性
 * 3. ❌ 字符串比较逻辑复杂
 * 4. ✅ 改进：去除内部依赖，使用Kotlin内置功能
 * 5. ✅ 改进：简化属性获取逻辑
 * 6. ✅ 改进：提供更多系统信息获取方法
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object SystemUtils {

    /**
     * 获取系统属性值
     * 
     * @param key 属性键
     * @return 属性值，如果不存在则返回null
     */
    @JvmStatic
    fun getProperty(key: String): String? {
        return System.getProperty(key)
    }

    /**
     * 获取系统属性值，如果不存在则返回默认值
     * 
     * @param key 属性键
     * @param defaultValue 默认值
     * @return 属性值或默认值
     */
    @JvmStatic
    fun getProperty(key: String, defaultValue: String): String {
        val value = System.getProperty(key)
        return if (value.isNullOrBlank() || value.equals("null", ignoreCase = true)) {
            defaultValue
        } else {
            value
        }
    }

    /**
     * 获取环境变量值
     * 
     * @param key 环境变量名
     * @return 环境变量值，如果不存在则返回null
     */
    @JvmStatic
    fun getEnv(key: String): String? {
        return System.getenv(key)
    }

    /**
     * 获取环境变量值，如果不存在则返回默认值
     * 
     * @param key 环境变量名
     * @param defaultValue 默认值
     * @return 环境变量值或默认值
     */
    @JvmStatic
    fun getEnv(key: String, defaultValue: String): String {
        return System.getenv(key) ?: defaultValue
    }

    // 常用系统属性快捷访问方法

    /**
     * 获取Java版本
     */
    @JvmStatic
    fun getJavaVersion(): String {
        return getProperty("java.version", "unknown")
    }

    /**
     * 获取Java供应商
     */
    @JvmStatic
    fun getJavaVendor(): String {
        return getProperty("java.vendor", "unknown")
    }

    /**
     * 获取Java安装目录
     */
    @JvmStatic
    fun getJavaHome(): String {
        return getProperty("java.home", "")
    }

    /**
     * 获取操作系统名称
     */
    @JvmStatic
    fun getOsName(): String {
        return getProperty("os.name", "unknown")
    }

    /**
     * 获取操作系统版本
     */
    @JvmStatic
    fun getOsVersion(): String {
        return getProperty("os.version", "unknown")
    }

    /**
     * 获取操作系统架构
     */
    @JvmStatic
    fun getOsArch(): String {
        return getProperty("os.arch", "unknown")
    }

    /**
     * 获取用户名
     */
    @JvmStatic
    fun getUserName(): String {
        return getProperty("user.name", "unknown")
    }

    /**
     * 获取用户主目录
     */
    @JvmStatic
    fun getUserHome(): String {
        return getProperty("user.home", "")
    }

    /**
     * 获取用户当前工作目录
     */
    @JvmStatic
    fun getUserDir(): String {
        return getProperty("user.dir", "")
    }

    /**
     * 获取临时目录
     */
    @JvmStatic
    fun getTempDir(): String {
        return getProperty("java.io.tmpdir", "")
    }

    /**
     * 获取文件分隔符
     */
    @JvmStatic
    fun getFileSeparator(): String {
        return getProperty("file.separator", "/")
    }

    /**
     * 获取路径分隔符
     */
    @JvmStatic
    fun getPathSeparator(): String {
        return getProperty("path.separator", ":")
    }

    /**
     * 获取行分隔符
     */
    @JvmStatic
    fun getLineSeparator(): String {
        return getProperty("line.separator", "\n")
    }

    /**
     * 获取类路径
     */
    @JvmStatic
    fun getClassPath(): String {
        return getProperty("java.class.path", "")
    }

    /**
     * 检查是否为Windows操作系统
     */
    @JvmStatic
    fun isWindows(): Boolean {
        return getOsName().lowercase().contains("windows")
    }

    /**
     * 检查是否为Linux操作系统
     */
    @JvmStatic
    fun isLinux(): Boolean {
        return getOsName().lowercase().contains("linux")
    }

    /**
     * 检查是否为macOS操作系统
     */
    @JvmStatic
    fun isMacOS(): Boolean {
        val osName = getOsName().lowercase()
        return osName.contains("mac") || osName.contains("darwin")
    }

    /**
     * 检查是否为Unix类系统
     */
    @JvmStatic
    fun isUnix(): Boolean {
        val osName = getOsName().lowercase()
        return osName.contains("nix") || osName.contains("nux") || osName.contains("aix")
    }

    /**
     * 获取可用处理器数量
     */
    @JvmStatic
    fun getAvailableProcessors(): Int {
        return Runtime.getRuntime().availableProcessors()
    }

    /**
     * 获取最大内存（字节）
     */
    @JvmStatic
    fun getMaxMemory(): Long {
        return Runtime.getRuntime().maxMemory()
    }

    /**
     * 获取总内存（字节）
     */
    @JvmStatic
    fun getTotalMemory(): Long {
        return Runtime.getRuntime().totalMemory()
    }

    /**
     * 获取空闲内存（字节）
     */
    @JvmStatic
    fun getFreeMemory(): Long {
        return Runtime.getRuntime().freeMemory()
    }

    /**
     * 获取已使用内存（字节）
     */
    @JvmStatic
    fun getUsedMemory(): Long {
        return getTotalMemory() - getFreeMemory()
    }

    /**
     * 执行垃圾回收
     */
    @JvmStatic
    fun gc() {
        System.gc()
    }

    /**
     * 获取系统当前时间戳（毫秒）
     */
    @JvmStatic
    fun getCurrentTimeMillis(): Long {
        return System.currentTimeMillis()
    }

    /**
     * 获取系统纳秒时间
     */
    @JvmStatic
    fun getNanoTime(): Long {
        return System.nanoTime()
    }
}
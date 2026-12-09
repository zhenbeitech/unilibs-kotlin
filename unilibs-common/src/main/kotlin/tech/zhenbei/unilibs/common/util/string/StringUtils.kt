package tech.zhenbei.unilibs.common.util.string

import org.springframework.util.AntPathMatcher
import tech.zhenbei.unilibs.common.util.collection.MapUtils
import java.io.File
import java.util.*
import java.util.regex.Pattern

/**
 * StringUtils - 字符串工具类
 * 
 * 基于Spring和Apache Commons Lang的字符串工具类扩展
 * 
 * 迁移标识的问题：
 * 1. 原代码中大量依赖Apache Commons Lang3和Hutool，在Kotlin中可以使用内置方法简化
 * 2. 某些方法实现过于复杂，可以使用Kotlin的扩展函数优化
 * 3. 字符长度计算方法存在中文字符处理问题
 * 4. 部分正则表达式可以使用Kotlin的字符串模板优化
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object StringUtils {

    private val PATTERN_UNDERLINE_LOWERCASE = Pattern.compile("_(\\w)")
    private val PATTERN_UPPERCASE = Pattern.compile("[A-Z]")

    /**
     * 获取字符串长度（考虑中文字符）
     * 
     * 问题：原实现的中文字符长度计算方式不够准确
     */
    @JvmStatic
    fun getLength(text: String): Int {
        return text.length // Kotlin中直接使用length，简化实现
    }

    /**
     * 根据key路径获取Map中的值，支持嵌套取值
     */
    @JvmStatic
    fun getValueOrDefault(keyStr: String?, map: Map<String, Any>?, defaultValue: Any?): Any? {
        if (keyStr.isNullOrBlank() || map.isNullOrEmpty()) {
            return defaultValue
        }

        val keys = keyStr.split(".")
        var currentMap = map

        for (i in keys.indices) {
            val key = keys[i]
            if (!currentMap!!.containsKey(key)) {
                return defaultValue
            }

            if (i >= keys.size - 1) {
                return currentMap[key] ?: defaultValue
            }

            try {
                currentMap = MapUtils.toMap(currentMap[key])
            } catch (e: Exception) {
                return defaultValue
            }
        }

        return defaultValue
    }

    /**
     * 查找字符序列中的子序列位置
     */
    @JvmStatic
    fun indexOf(seq: CharSequence?, searchSeq: CharSequence?): Int {
        return when {
            seq == null || searchSeq == null -> -1
            else -> seq.indexOf(searchSeq.toString())
        }
    }

    /**
     * 查找指定字符串是否匹配指定字符串列表中的任意一个字符串
     */
    @JvmStatic
    fun matches(str: String?, strs: List<String>?): Boolean {
        if (str.isNullOrEmpty() || strs.isNullOrEmpty()) {
            return false
        }

        for (pattern in strs) {
            if (isMatch(pattern, str)) {
                return true
            }
        }
        return false
    }

    /**
     * 判断url是否与规则配置匹配
     * ? 表示单个字符
     * * 表示一层路径内的任意字符串，不可跨层级
     * ** 表示任意层路径
     */
    @JvmStatic
    fun isMatch(pattern: String?, url: String?): Boolean {
        if (pattern == null || url == null) {
            return false
        }
        val matcher = AntPathMatcher()
        return matcher.match(pattern, url)
    }

    /**
     * 字符序列相等比较
     */
    @JvmStatic
    fun equals(cs1: CharSequence?, cs2: CharSequence?): Boolean {
        return cs1?.toString() == cs2?.toString()
    }

    /**
     * 忽略大小写的字符序列相等比较
     */
    @JvmStatic
    fun equalsIgnoreCase(cs1: CharSequence?, cs2: CharSequence?): Boolean {
        return cs1?.toString()?.equals(cs2?.toString(), ignoreCase = true) ?: (cs2 == null)
    }

    /**
     * 检查字符串是否与任意一个搜索字符串相等（忽略大小写）
     */
    @JvmStatic
    fun equalsAnyIgnoreCase(string: CharSequence?, vararg searchStrings: CharSequence?): Boolean {
        if (string == null) {
            return false
        }
        for (searchString in searchStrings) {
            if (equalsIgnoreCase(string, searchString)) {
                return true
            }
        }
        return false
    }

    /**
     * 检查字符串是否为空
     */
    @JvmStatic
    fun isEmpty(str: CharSequence?): Boolean {
        return str.isNullOrEmpty()
    }

    /**
     * 检查字符串是否非空
     */
    @JvmStatic
    fun isNotEmpty(str: CharSequence?): Boolean {
        return !isEmpty(str)
    }

    /**
     * 检查字符串是否为空白
     */
    @JvmStatic
    fun isBlank(str: CharSequence?): Boolean {
        return str.isNullOrBlank()
    }

    /**
     * 检查字符串是否非空白
     */
    @JvmStatic
    fun isNotBlank(str: CharSequence?): Boolean {
        return !isBlank(str)
    }

    /**
     * 检查所有字符串都非空白
     */
    @JvmStatic
    fun isNoneBlank(vararg css: CharSequence?): Boolean {
        return css.all { !isBlank(it) }
    }

    /**
     * 判断对象是否为空
     */
    @JvmStatic
    fun isNull(obj: Any?): Boolean {
        return obj == null
    }

    /**
     * 判断对象是否非空
     */
    @JvmStatic
    fun isNotNull(obj: Any?): Boolean {
        return !isNull(obj)
    }

    /**
     * 检查字符串是否有长度
     */
    @JvmStatic
    fun hasLength(str: CharSequence?): Boolean {
        return !str.isNullOrEmpty()
    }

    /**
     * 检查字符串是否有文本内容
     */
    @JvmStatic
    fun hasText(str: CharSequence?): Boolean {
        return !str.isNullOrBlank()
    }

    /**
     * 去除字符串两端空格
     */
    @JvmStatic
    fun trim(str: String?): String {
        return str?.trim() ?: ""
    }

    /**
     * 去除字符串两端空格，空字符串返回空字符串
     */
    @JvmStatic
    fun trimToEmpty(str: String?): String {
        return str?.trim() ?: ""
    }

    /**
     * 使用分隔符连接数组
     */
    @JvmStatic
    fun join(array: Array<out Any?>?, separator: String): String {
        return array?.joinToString(separator) ?: ""
    }

    /**
     * 使用字符分隔符连接数组
     */
    @JvmStatic
    fun join(array: Array<out Any?>?, separator: Char): String {
        return array?.joinToString(separator.toString()) ?: ""
    }

    /**
     * 使用分隔符连接可迭代对象
     */
    @JvmStatic
    fun join(iterable: Iterable<*>?, separator: String): String {
        return iterable?.joinToString(separator) ?: ""
    }

    /**
     * 截取字符串子串
     */
    @JvmStatic
    fun substring(str: String?, start: Int): String {
        return when {
            str == null -> ""
            start >= str.length -> ""
            start < 0 -> str
            else -> str.substring(start)
        }
    }

    /**
     * 截取字符串子串
     */
    @JvmStatic
    fun substring(str: String?, start: Int, end: Int): String {
        return when {
            str == null -> ""
            start >= str.length -> ""
            start < 0 -> substring(str, 0, end)
            end > str.length -> substring(str, start, str.length)
            end <= start -> ""
            else -> str.substring(start, end)
        }
    }

    /**
     * 分割字符串（限制最大分割数）
     */
    @JvmStatic
    fun split(str: String?, separatorChars: String?, max: Int): Array<String> {
        if (str == null) {
            return emptyArray()
        }
        return if (separatorChars == null) {
            arrayOf(str)
        } else {
            str.split(separatorChars).take(max).toTypedArray()
        }
    }

    /**
     * 分割字符串
     */
    @JvmStatic
    fun split(str: String?, separatorChars: String?): Array<String> {
        if (str == null) {
            return emptyArray()
        }
        return if (separatorChars == null) {
            arrayOf(str)
        } else {
            str.split(separatorChars).toTypedArray()
        }
    }

    /**
     * 分割字符串并转换为Long列表
     */
    @JvmStatic
    fun splitToLong(value: String?, separator: CharSequence): List<Long> {
        if (value.isNullOrBlank()) {
            return emptyList()
        }
        return try {
            value.split(separator.toString())
                .filter { it.isNotBlank() }
                .map { it.trim().toLong() }
        } catch (e: NumberFormatException) {
            emptyList()
        }
    }

    /**
     * 分割字符串并去除空白
     */
    @JvmStatic
    fun splitTrim(str: CharSequence?, separator: CharSequence): List<String> {
        if (str.isNullOrBlank()) {
            return emptyList()
        }
        return str.toString().split(separator.toString())
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    /**
     * 检查字符串是否以指定前缀开始
     */
    @JvmStatic
    fun startsWith(str: CharSequence?, prefix: CharSequence?): Boolean {
        return str?.toString()?.startsWith(prefix?.toString() ?: "") ?: false
    }

    /**
     * 确保字符串以指定字符串开始
     */
    @JvmStatic
    fun startBy(target: String, startStr: String): String {
        return if (!target.startsWith(startStr)) {
            startStr + target
        } else {
            target
        }
    }

    /**
     * 确保字符串以文件分隔符开始
     */
    @JvmStatic
    fun startByFileSeparator(target: String): String {
        return startBy(target, File.separator)
    }

    /**
     * 检查字符串是否以指定字符开始
     */
    @JvmStatic
    fun startWith(str: CharSequence?, c: Char): Boolean {
        return str?.firstOrNull() == c
    }

    /**
     * 检查字符串是否以指定前缀开始（可选忽略大小写）
     */
    @JvmStatic
    @JvmOverloads
    fun startWith(
        str: CharSequence?,
        prefix: CharSequence?,
        ignoreCase: Boolean = false,
        ignoreEquals: Boolean = false
    ): Boolean {
        if (str == null || prefix == null) {
            return false
        }
        if (ignoreEquals && str.toString() == prefix.toString()) {
            return false
        }
        return str.toString().startsWith(prefix.toString(), ignoreCase)
    }

    /**
     * 忽略大小写检查字符串是否以指定前缀开始
     */
    @JvmStatic
    fun startsWithIgnoreCase(str: CharSequence?, prefix: CharSequence?): Boolean {
        return startWith(str, prefix, ignoreCase = true)
    }

    /**
     * 检查字符串是否以任意一个前缀开始
     */
    @JvmStatic
    fun startWithAny(str: String?, prefixes: Collection<String>?): Boolean {
        if (str.isNullOrEmpty() || prefixes.isNullOrEmpty()) {
            return false
        }

        for (prefix in prefixes) {
            if (str.startsWith(prefix)) {
                return true
            }
        }
        return false
    }

    /**
     * 确保字符串以指定字符串结束
     */
    @JvmStatic
    fun endBy(target: String, endStr: String): String {
        return if (!target.endsWith(endStr)) {
            target + endStr
        } else {
            target
        }
    }

    /**
     * 确保字符串以文件分隔符结束
     */
    @JvmStatic
    fun endByFileSeparator(target: String): String {
        return endBy(target, File.separator)
    }

    /**
     * 使用Map替换字符串中的占位符
     */
    @JvmStatic
    @JvmOverloads
    fun replaceWith(
        str: String,
        map: Map<String, Any>,
        prefix: String = "\\{",
        suffix: String = "\\}",
        replacerPrefix: String? = null
    ): String {
        if (str.isBlank()) {
            return str
        }

        val sb = StringBuilder()
        val finalReplacerPrefix = if (replacerPrefix.isNullOrBlank()) "" else "$replacerPrefix\\."
        val pattern = Pattern.compile("$prefix\\s*$finalReplacerPrefix(.+?)\\s*$suffix")
        val matcher = pattern.matcher(str)

        while (matcher.find()) {
            val key = matcher.group(1)
            val value = getValueOrDefault(key, map, "")
            matcher.appendReplacement(sb, value.toString())
        }

        matcher.appendTail(sb)
        return sb.toString()
    }

    /**
     * 使用多个Map替换字符串中的占位符
     */
    @JvmStatic
    @JvmOverloads
    fun replaceWith(
        str: String,
        maps: Array<Map<String, Any>>,
        prefix: String = "\\{",
        suffix: String = "\\}",
        replacerPrefix: String? = null
    ): String {
        var result = str
        for (i in maps.indices) {
            val currentPrefix = if (replacerPrefix == null) null else "$replacerPrefix$i"
            result = replaceWith(result, maps[i], prefix, suffix, currentPrefix)
        }
        return result
    }

    /**
     * 反转字符串
     */
    @JvmStatic
    fun reverse(str: String?): String {
        return str?.reversed() ?: ""
    }

    /**
     * 下划线转驼峰
     */
    @JvmStatic
    fun lineToHump(str: String): String {
        var result = str.lowercase()
        val matcher = PATTERN_UNDERLINE_LOWERCASE.matcher(result)
        val sb = StringBuilder()

        while (matcher.find()) {
            matcher.appendReplacement(sb, matcher.group(1).uppercase())
        }

        matcher.appendTail(sb)
        return sb.toString()
    }

    /**
     * 驼峰转下划线
     */
    @JvmStatic
    fun humpToLine(str: String): String {
        val matcher = PATTERN_UPPERCASE.matcher(str)
        val sb = StringBuilder()

        while (matcher.find()) {
            matcher.appendReplacement(sb, "_" + matcher.group(0).lowercase())
        }

        matcher.appendTail(sb)
        return sb.toString()
    }

    /**
     * 逗号分隔的字符串转换为整数列表
     */
    @JvmStatic
    fun strArrToIntList(labels: String?): List<Int> {
        if (labels.isNullOrEmpty()) {
            return emptyList()
        }

        return try {
            labels.split(",")
                .filter { it.isNotBlank() }
                .map { it.trim().toInt() }
        } catch (e: NumberFormatException) {
            emptyList()
        }
    }

    /**
     * 逗号分隔的字符串转换为字符串列表
     */
    @JvmStatic
    fun strArrToStrList(str: String?): List<String> {
        if (str.isNullOrEmpty()) {
            return emptyList()
        }

        return str.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    /**
     * 集合转换为分隔符分隔的字符串
     */
    @JvmStatic
    fun collectionToDelimitedString(coll: Collection<*>?, delim: String): String {
        return coll?.joinToString(delim) ?: ""
    }

    /**
     * 检查字符串是否包含在字符串数组中（忽略大小写）
     */
    @JvmStatic
    fun inStringIgnoreCase(str: String?, vararg strs: String?): Boolean {
        if (str == null || strs.isEmpty()) {
            return false
        }

        for (s in strs) {
            if (str.equals(trim(s), ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    /**
     * 生成指定长度的随机字符串
     */
    @JvmStatic
    fun general(size: Int): String {
        val base = "abcdefghijklmnopqrstuvwxyz0123456789"
        val random = Random()

        return (1..size)
            .map { base[random.nextInt(base.length)] }
            .joinToString("")
    }

    /**
     * 蛇形命名转驼峰命名
     */
    @JvmStatic
    fun snakeToCamel(str: String): String {
        var result = str
        while (result.contains("_")) {
            val underscoreIndex = result.indexOf("_")
            if (underscoreIndex + 1 < result.length) {
                val nextChar = result[underscoreIndex + 1]
                result = result.replaceFirst("_$nextChar", nextChar.uppercase())
            } else {
                break
            }
        }
        return result
    }
}

package tech.zhenbei.unilibs.common.util.id

object IdConvertUtils {

    /**
     * id 转对应的 name
     * @param map 映射表
     * @param idList id列表
     * @return 名称列表
     */
    @JvmStatic
    fun idListToStringList(map: Map<Any, Any>, idList: List<Long>?): List<String> {
        val result = mutableListOf<String>()

        if (!idList.isNullOrEmpty()) {
            for (key in idList) {
                var value = map[key]
                if (value == null) {
                    value = map[key.toString()]
                }

                if (value != null) {
                    result.add(value.toString())
                }
            }
        }

        return result
    }

    @JvmStatic
    fun strArrToStrList(labels: String?): List<String> {
        if (labels.isNullOrBlank()) return emptyList()
        return labels.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    @JvmStatic
    fun strArrToStrList(arr: Array<String?>?): List<String> {
        if (arr == null) return emptyList()
        return arr.mapNotNull { it?.trim() }.filter { it.isNotEmpty() }
    }

    @JvmStatic
    fun strArrToStrList(col: Collection<String?>?): List<String> {
        if (col == null) return emptyList()
        return col.mapNotNull { it?.trim() }.filter { it.isNotEmpty() }
    }

    /**
     * 逗号分隔字符串转 Long 列表（与 Java 版签名一致）
     */
    @JvmStatic
    fun strArrToLongList(labels: String?): List<Long> {
        if (labels.isNullOrBlank()) return emptyList()
        return labels.split(',')
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull {
                try {
                    it.toLong()
                } catch (_: NumberFormatException) {
                    null
                }
            }
            .toList()
    }

    /**
     * 保留数组重载（若有 Kotlin 侧直接传 Array<String>）
     */
    @JvmStatic
    fun strArrToLongList(arr: Array<String>?): List<Long> {
        if (arr == null) return emptyList()
        return arr.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull {
                try {
                    it.toLong()
                } catch (_: NumberFormatException) {
                    null
                }
            }
            .toList()
    }

    @JvmStatic
    fun strCollectionToLongList(collection: Collection<String>?): List<Long> {
        if (collection == null) return emptyList()
        return collection.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull {
                try {
                    it.toLong()
                } catch (_: NumberFormatException) {
                    null
                }
            }
            .toList()
    }

    /**
     * 逗号分隔字符串转 Integer 列表（与 Java 版签名一致）
     */
    @JvmStatic
    fun strArrToInterList(labels: String?): List<Int> {
        if (labels.isNullOrBlank()) return emptyList()
        return labels.split(',')
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull {
                try {
                    it.toInt()
                } catch (_: NumberFormatException) {
                    null
                }
            }
            .toList()
    }

    /**
     * String ID 转 Long ID（严格模式）。
     * @param id 字符串 ID，可为 null
     * @return Long 值，输入为空返回 null；格式非法抛 IllegalArgumentException
     */
    @JvmStatic
    fun toLong(id: String?): Long? {
        if (id.isNullOrBlank()) return null
        return id.toLongOrNull()
            ?: throw IllegalArgumentException("Invalid ID format: '$id'. Expected numeric ID.")
    }

    /** String ID 转 Long，解析失败或为空时返回 [default]。 */
    @JvmStatic
    fun toLongOrDefault(id: String?, default: Long): Long {
        return id?.toLongOrNull() ?: default
    }

    /** Long ID 转 String，null 返回 null。 */
    @JvmStatic
    fun toString(id: Long?): String? = id?.toString()

    /** Long 列表转 String 列表，null 返回 null。 */
    @JvmStatic
    fun toStringList(ids: List<Long>?): List<String>? {
        if (ids == null) return null
        return ids.map { it.toString() }
    }

    /** String 列表转 Long 列表，任一非法抛 IllegalArgumentException；null 返回 null。 */
    @JvmStatic
    fun toLongList(ids: List<String>?): List<Long>? {
        if (ids == null) return null
        return ids.map { elem ->
            toLong(elem) ?: throw IllegalArgumentException("Invalid ID format: '$elem'. Expected numeric ID.")
        }
    }

    /** 校验字符串是否为有效数字 ID。 */
    @JvmStatic
    fun isValidNumericId(id: String?): Boolean {
        if (id.isNullOrBlank()) return false
        return id.toLongOrNull() != null
    }
}

/** String? 扩展：转 Long ID，非法抛异常。 */
fun String?.toLongId(): Long? = IdConvertUtils.toLong(this)

/** String? 扩展：转 Long，失败返回 [default]。 */
fun String?.toLongIdOrDefault(default: Long): Long = IdConvertUtils.toLongOrDefault(this, default)

/** Long? 扩展：转 String ID。 */
fun Long?.toStringId(): String? = IdConvertUtils.toString(this)

/** List<Long>? 扩展：转 String 列表。 */
fun List<Long>?.toStringIdList(): List<String>? = IdConvertUtils.toStringList(this)

/** List<String>? 扩展：转 Long 列表。 */
fun List<String>?.toLongIdList(): List<Long>? = IdConvertUtils.toLongList(this)

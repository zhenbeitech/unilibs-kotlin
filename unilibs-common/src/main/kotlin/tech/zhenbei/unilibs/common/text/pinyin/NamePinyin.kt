package tech.zhenbei.unilibs.common.text.pinyin

import net.sourceforge.pinyin4j.PinyinHelper
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType
import net.sourceforge.pinyin4j.format.exception.BadHanyuPinyinOutputFormatCombination
import java.util.*

/**
 * 姓名拼音检索辅助（等保 P2 密存扩展批：姓名明文 + 拼音派生索引）。
 *
 * 物化/匹配形态（写入侧派生列与内存匹配共用同一实现，两侧必然一致）：
 * - [full]：全拼小写无分隔（张三 → `zhangsan`；欧阳娜娜 → `ouyangnana`）
 * - [initials]：简拼首字母（张三 → `zs`；欧阳娜娜 → `oynn`；`Tom张` → `tz`）
 * - [fuzzyFull]：模糊音全拼（张志成 → `zangzicen`——zh→z、ch→c、eng→en 折叠）
 * - [fullVariants]：多音字全拼变体（曾三 → `[zengsan, cengsan]`，姓氏优先）
 * - [foldKeyword]：查询侧关键词折叠（与 [fuzzyFull] 同规则的朴素形态）
 *
 * 非中文字符的口径：字母按词保留全小写（全拼）/取词首字母（简拼）；数字保留；
 * 其他符号（空格/标点/emoji）丢弃。无任何可转音字符时返回 null（列可空、不阻断写入）。
 */
object NamePinyin {

    /** fullVariants 变体数上限（多音字笛卡尔组合防爆炸）。 */
    const val MAX_VARIANTS = 8

    /**
     * 常见姓氏多音字优先读音（多音字兜底）：姓名首字命中本表时，优先取姓氏读音
     * （曾 zeng 非 ceng、单 shan 非 dan、仇 qiu 非 chou、解 xie 非 jie、
     * 查 zha 非 cha、区 ou 非 qu、朴 piao 非 pu、翟 zhai 非 di）。
     */
    private val SURNAME_READING_PRIORITY: Map<Char, String> = mapOf(
        '曾' to "zeng", '单' to "shan", '仇' to "qiu", '解' to "xie",
        '查' to "zha", '区' to "ou", '朴' to "piao", '翟' to "zhai",
    )

    /**
     * 模糊音折叠（单向折叠为规范形，写/查两侧同规则）：音节首 zh→z、ch→c、sh→s；
     * 音节尾 ing→in、eng→en。n/l 折叠会破坏大量正常音节，不纳入。
     */
    private val FUZZY_INITIAL_FOLDS = listOf("zh" to "z", "ch" to "c", "sh" to "s")
    private val FUZZY_FINAL_FOLDS = listOf("ing" to "in", "eng" to "en")

    private val format = HanyuPinyinOutputFormat().apply {
        caseType = HanyuPinyinCaseType.LOWERCASE
        toneType = HanyuPinyinToneType.WITHOUT_TONE
    }

    /** 全拼小写无分隔；无可转音字符返回 null。 */
    @JvmStatic
    fun full(name: String?): String? = build(name) { sb, token, hanyu ->
        if (hanyu) sb.append(token) else sb.append(token.lowercase())
    }

    /** 简拼首字母；无可转音字符返回 null。 */
    @JvmStatic
    fun initials(name: String?): String? = build(name) { sb, token, _ ->
        sb.append(token.first())
    }

    /**
     * 模糊音全拼（模糊音档物化列/内存匹配用）：逐音节折叠
     * （zh→z、ch→c、sh→s、ing→in、eng→en），拉丁词小写直通。
     */
    @JvmStatic
    fun fuzzyFull(name: String?): String? = build(name) { sb, token, hanyu ->
        sb.append(if (hanyu) foldSyllable(token) else token.lowercase())
    }

    /**
     * 多音字全拼变体（多音字兜底）：主变体在前（姓氏优先），多音字其余读音做
     * 笛卡尔组合（上限 [MAX_VARIANTS] 防组合爆炸），去重保序。供 trgm 物化列拼接。
     * 单变体时返回 `[full(name)]`。
     */
    @JvmStatic
    @JvmOverloads
    fun fullVariants(name: String?, maxVariants: Int = MAX_VARIANTS): List<String> {
        val primary = full(name) ?: return emptyList()
        val source = name ?: return emptyList() // full 非 null 蕴含 name 非 null（类型收窄辅助）
        val perCharReadings = ArrayList<List<String>>() // 每汉字候选读音（primary 在前）
        var hanyuIndex = 0
        for (ch in source) {
            if (!isHanyu(ch)) {
                continue
            }
            val readings = readings(ch).toMutableList()
            if (hanyuIndex == 0) {
                SURNAME_READING_PRIORITY[ch]?.let { priority ->
                    if (readings.remove(priority)) {
                        readings.add(0, priority)
                    }
                }
            }
            if (readings.isEmpty()) {
                return listOf(primary) // 读不出的字：变体不完整，只回主读
            }
            perCharReadings.add(readings)
            hanyuIndex++
        }
        var variants = mutableListOf("")
        for (positions in perCharReadings) {
            val next = ArrayList<String>()
            for (prefix in variants) {
                for (reading in positions) {
                    if (next.size >= maxVariants) {
                        break
                    }
                    val candidate = prefix + reading
                    if (candidate !in next) {
                        next.add(candidate)
                    }
                }
            }
            variants = next
        }
        // primary 恒在首位（姓氏优先已把主读排前；full(name) 即主变体）
        return if (primary in variants) {
            listOf(primary) + (variants - primary)
        } else {
            listOf(primary) + variants
        }
    }

    /** 单字全部读音（多音字 >1；非中文/读不出 = 空数组）。 */
    @JvmStatic
    fun readings(ch: Char): List<String> {
        if (!isHanyu(ch)) {
            return emptyList()
        }
        return try {
            PinyinHelper.toHanyuPinyinStringArray(ch, format)?.toList() ?: emptyList()
        } catch (_: BadHanyuPinyinOutputFormatCombination) {
            emptyList() // format 固定合法，不可达；兜底不阻断
        }
    }

    /**
     * 查询侧关键词折叠（与 [fuzzyFull] 同规则的朴素子串形态——关键词短，
     * 子串折叠与音节折叠在关键词长度下等价）。小写化输出；null/空白 → null。
     */
    @JvmStatic
    fun foldKeyword(keyword: String?): String? {
        if (keyword.isNullOrBlank()) {
            return null
        }
        var folded = keyword.lowercase(Locale.ROOT)
        for ((from, to) in FUZZY_INITIAL_FOLDS) {
            folded = folded.replace(from, to)
        }
        for ((from, to) in FUZZY_FINAL_FOLDS) {
            folded = folded.replace(from, to)
        }

        return folded
    }

    private fun foldSyllable(syllable: String): String {
        var folded = syllable
        for ((from, to) in FUZZY_INITIAL_FOLDS) {
            if (folded.startsWith(from)) {
                folded = to + folded.substring(from.length)
                break
            }
        }
        for ((from, to) in FUZZY_FINAL_FOLDS) {
            if (folded.endsWith(from)) {
                folded = folded.substring(0, folded.length - from.length) + to
                break
            }
        }
        return folded
    }

    /** 分词序列：汉字=读音（hanyu=true，首汉字姓氏优先），连续拉丁字母=小写词，数字=单字符。 */
    private fun tokenize(name: String): List<Pair<String, Boolean>> {
        val tokens = ArrayList<Pair<String, Boolean>>()
        val latinWord = StringBuilder()
        fun flushWord() {
            if (latinWord.isNotEmpty()) {
                tokens.add(latinWord.toString().lowercase() to false)
                latinWord.setLength(0)
            }
        }

        var hanyuIndex = 0
        for (ch in name) {
            when {
                isHanyu(ch) -> {
                    flushWord()
                    primaryReading(ch, hanyuIndex == 0)?.let { reading ->
                        tokens.add(reading to true)
                    }
                    hanyuIndex++
                }

                ch.isLetter() -> latinWord.append(ch)
                ch.isDigit() -> {
                    flushWord()
                    tokens.add(ch.toString() to false)
                }

                else -> flushWord()
            }
        }
        flushWord()
        return tokens
    }

    private inline fun build(
        name: String?,
        emit: (StringBuilder, String, Boolean) -> Unit,
    ): String? {
        if (name.isNullOrBlank()) {
            return null
        }
        val sb = StringBuilder()
        for ((token, hanyu) in tokenize(name)) {
            emit(sb, token, hanyu)
        }
        return sb.toString().ifEmpty { null }
    }

    private fun isHanyu(ch: Char): Boolean = ch.code in 0x4E00..0x9FFF

    /** 主读音：姓名首字命中姓氏多音字优先表时优先姓氏读音（读数里存在才生效）。 */
    private fun primaryReading(ch: Char, isNameStart: Boolean = false): String? {
        val readings = readings(ch)
        if (isNameStart) {
            SURNAME_READING_PRIORITY[ch]?.let { priority ->
                if (readings.contains(priority)) {
                    return priority
                }
            }
        }
        return readings.firstOrNull()
    }
}

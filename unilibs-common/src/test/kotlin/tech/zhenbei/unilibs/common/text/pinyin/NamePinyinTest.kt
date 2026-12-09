package tech.zhenbei.unilibs.common.text.pinyin

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class NamePinyinTest {

    @Test
    fun chineseNameProducesFullAndInitials() {
        assertEquals("zhangsan", NamePinyin.full("张三"))
        assertEquals("zs", NamePinyin.initials("张三"))
        assertEquals("ouyangnana", NamePinyin.full("欧阳娜娜"))
        assertEquals("oynn", NamePinyin.initials("欧阳娜娜"))
    }

    @Test
    fun latinPassesLowercasedInFullAndWordInitialInShort() {
        assertEquals("tom", NamePinyin.full("Tom"))
        assertEquals("t", NamePinyin.initials("Tom"))
        assertEquals("tomzhang", NamePinyin.full("Tom张"))
        assertEquals("tz", NamePinyin.initials("Tom张"))
    }

    @Test
    fun spacesAndPunctuationAreDropped() {
        assertEquals("zhangsan", NamePinyin.full("张 三"))
        assertEquals("zs", NamePinyin.initials("张·三"))
        assertEquals("zhangsankehu", NamePinyin.full(" 张三（客户） ")) // 字母口径：所有文本词保留
    }

    @Test
    fun digitsAreKept() {
        assertEquals("zhang3", NamePinyin.full("张3"))
        assertEquals("z3", NamePinyin.initials("张3"))
    }

    @Test
    fun blankOrNoConvertibleCharsReturnNull() {
        assertNull(NamePinyin.full(null))
        assertNull(NamePinyin.full(""))
        assertNull(NamePinyin.full("  "))
        assertNull(NamePinyin.full("😀🎉"))
        assertNull(NamePinyin.initials(null))
    }


    @Test
    fun surnamePolyphonePrefersSurnameReading() {
        // 曾 as surname → zeng（非 ceng）；仇在名字位保持主读音 chou（非姓氏优先）
        assertEquals("zengsan", NamePinyin.full("曾三"))
        assertEquals("zs", NamePinyin.initials("曾三"))
        assertEquals("zhangchou", NamePinyin.full("张仇"))
    }

    @Test
    fun fullVariantsCoverPolyphoneCombinations() {
        val variants = NamePinyin.fullVariants("曾三")
        assertThat(variants).contains("zengsan")
        assertThat(variants.any { it.startsWith("ceng") }).isTrue() // assertThat 来自 assertj
        // 主变体在最前（姓氏优先）
        assertEquals("zengsan", variants.first())
        // 无多音字：单变体
        assertThat(NamePinyin.fullVariants("张三")).containsExactly("zhangsan")
        // 上限保护
        assertThat(NamePinyin.fullVariants("曾曾曾曾曾", 4).size).isLessThanOrEqualTo(4)
    }

    @Test
    fun fuzzyFullFoldsZhChShAndIngEng() {
        // 张志成 → zhangzhicheng → 折叠 zangziceng
        assertEquals("zangzicen", NamePinyin.fuzzyFull("张志成")) // cheng→折叠 ch→c 后尾 eng→en
        // 英 ying → yin（尾 ing 折叠）；金 jin 无折叠
        assertEquals("jinyin", NamePinyin.fuzzyFull("金英"))
        // 查询侧折叠：zh→z、ing→in
        assertEquals("zangs", NamePinyin.foldKeyword("ZhangS"))
        assertEquals("jinyin", NamePinyin.foldKeyword("JinYing"))
    }
}

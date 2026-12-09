package tech.zhenbei.unilibs.web.converter

import cn.hutool.v7.core.util.ObjUtil
import org.springframework.core.convert.converter.Converter
import tech.zhenbei.unilibs.common.enums.UniBaseIntEnum

/**
 * IntegerToEnumConverter
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class IntegerToEnumConverter<T : UniBaseIntEnum>(enumType: Class<T>) : Converter<Int, T> {

    private val enumMap = mutableMapOf<Int, T>()

    init {
        val enums = enumType.enumConstants
        for (e in enums) {
            val code = e.code
            if (code != null) {
                enumMap[code] = e
            }
        }
    }

    override fun convert(source: Int): T {
        val t = enumMap[source]
        if (ObjUtil.isNull(t)) {
            throw IllegalArgumentException("无法匹配对应的枚举类型")
        }
        return t!!
    }
}

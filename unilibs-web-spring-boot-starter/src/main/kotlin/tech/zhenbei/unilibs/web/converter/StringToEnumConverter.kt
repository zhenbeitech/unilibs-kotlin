package tech.zhenbei.unilibs.web.converter

import cn.hutool.v7.core.util.ObjUtil
import org.springframework.core.convert.converter.Converter
import tech.zhenbei.unilibs.common.enums.UniBaseStrEnum

/**
 * StringToEnumConverter
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class StringToEnumConverter<T : UniBaseStrEnum>(enumType: Class<T>) : Converter<String, T> {

    private val enumMap = mutableMapOf<String, T>()

    init {
        val enums = enumType.enumConstants
        for (e in enums) {
            enumMap[e.code] = e
        }
    }

    override fun convert(source: String): T {
        val t = enumMap[source]
        if (ObjUtil.isNull(t)) {
            throw IllegalArgumentException("无法匹配对应的枚举类型")
        }
        return t!!
    }
}

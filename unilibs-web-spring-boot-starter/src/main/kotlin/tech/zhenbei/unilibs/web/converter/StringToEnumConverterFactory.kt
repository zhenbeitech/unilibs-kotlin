package tech.zhenbei.unilibs.web.converter

import org.springframework.core.convert.converter.Converter
import org.springframework.core.convert.converter.ConverterFactory
import tech.zhenbei.unilibs.common.enums.UniBaseStrEnum

/**
 * StringCodeToEnumConverterFactory
 * 编码 -> 枚举 转化器工厂类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class StringToEnumConverterFactory : ConverterFactory<String, UniBaseStrEnum> {

    companion object {
        private val CONVERTERS = mutableMapOf<Class<*>, Converter<String, *>>()
    }

    /**
     * 获取一个从 String 转化为 T 的转换器，T 是一个泛型，有多个实现
     *
     * @param targetType 转换后的类型
     * @return 返回一个转化器
     */
    @Suppress("UNCHECKED_CAST")
    override fun <T : UniBaseStrEnum> getConverter(targetType: Class<T>): Converter<String, T> {
        var converter = CONVERTERS[targetType] as? Converter<String, T>

        if (converter == null) {
            converter = StringToEnumConverter(targetType)
            CONVERTERS[targetType] = converter
        }

        return converter
    }
}

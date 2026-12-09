package tech.zhenbei.unilibs.elasticsearch.domain

data class EsInfo(
    private var existFlag: Boolean? = null,
    var indexName: String? = null
) {
    /**
     * 为Java兼容性提供getter方法
     */
    @JvmName("getIsExist")
    fun getIsExist(): Boolean? = existFlag

    /**
     * 为Java兼容性提供setter方法
     */
    @JvmName("setIsExist")
    fun setIsExist(exist: Boolean?) {
        existFlag = exist
    }

    /**
     * Kotlin风格的属性访问
     */
    var isExist: Boolean?
        get() = existFlag
        set(value) {
            existFlag = value
        }
}

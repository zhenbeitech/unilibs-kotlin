package tech.zhenbei.unilibs.elasticsearch.domain

data class EsEntity<T>(
    var id: String? = null,
    var data: T? = null
)
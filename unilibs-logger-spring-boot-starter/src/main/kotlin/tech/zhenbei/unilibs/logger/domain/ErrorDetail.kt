package tech.zhenbei.unilibs.logger.domain

/**
 * ErrorDetail
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
data class ErrorDetail(
    var content: String? = null,
    var errClass: String? = null,
    var errDetails: List<String>? = null
)
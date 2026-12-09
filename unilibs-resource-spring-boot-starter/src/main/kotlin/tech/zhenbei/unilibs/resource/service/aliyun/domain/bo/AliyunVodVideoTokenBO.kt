package tech.zhenbei.unilibs.resource.service.aliyun.domain.bo

import jakarta.validation.constraints.NotBlank

/**
 * AliyunVodVideoTokenBO
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
open class AliyunVodVideoTokenBO : AliyunVodToken2BO() {

    @NotBlank(message = "不能为空")
    var fileName: String? = null

    var fileSize: String? = null

    var coverURL: String? = null

    var templategroupId: String? = null

    var workflowId: String? = null
}
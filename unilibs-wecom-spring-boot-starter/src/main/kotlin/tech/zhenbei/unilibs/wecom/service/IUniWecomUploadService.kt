package tech.zhenbei.unilibs.wecom.service

import me.chanjar.weixin.cp.api.WxCpMediaService
import java.io.File

/**
 * 企业微信 通用微信接口
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
interface IUniWecomUploadService {

    /**
     * 上传临时素材
     *
     * @param url 图片Url地址
     * @return mediaId
     */
    fun uploadTemporaryMaterial(
        wecomMediaService: WxCpMediaService,
        url: String,
        tmpPath: String,
        enterpriseId: Long
    ): String?

    /**
     * 上传临时素材
     *
     * @param type 类型 图片（image）、语音（voice）、视频（video），普通文件（file）
     * @param url  文件Url地址
     * @return mediaId
     */
    fun uploadTemporaryMaterial(
        wecomMediaService: WxCpMediaService,
        type: String,
        url: String,
        tmpPath: String,
        enterpriseId: Long
    ): String?

    /**
     * 上传临时素材
     *
     * @param type 类型 图片（image）、语音（voice）、视频（video），普通文件（file）
     * @param file 文件
     * @return mediaId
     */
    fun uploadTemporaryMaterial(
        wecomMediaService: WxCpMediaService,
        type: String,
        file: File,
        enterpriseId: Long
    ): String?
}
package tech.zhenbei.unilibs.wecom.service.impl

import cn.hutool.v7.core.text.StrUtil
import cn.hutool.v7.http.client.HttpDownloader
import me.chanjar.weixin.common.bean.result.WxMediaUploadResult
import me.chanjar.weixin.common.error.WxErrorException
import me.chanjar.weixin.cp.api.WxCpMediaService
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Service
import tech.zhenbei.unilibs.common.util.file.FileUtils
import tech.zhenbei.unilibs.common.util.id.UuidUtils
import tech.zhenbei.unilibs.wecom.constant.WecomCacheKeyConstant
import tech.zhenbei.unilibs.wecom.enums.WecomMaterialTypeEnum
import tech.zhenbei.unilibs.wecom.service.IUniWecomUploadService
import java.io.File

/**
 * 企业微信通用接口服务
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Service
class UniWecomUploadServiceImpl : IUniWecomUploadService {

    @Cacheable(value = [WecomCacheKeyConstant.MEDIA_KEY + "#259000"], key = "#url")
    override fun uploadTemporaryMaterial(
        wecomMediaService: WxCpMediaService,
        url: String,
        tmpPath: String,
        enterpriseId: Long
    ): String? {
        return uploadTemporaryMaterial(
            wecomMediaService,
            WecomMaterialTypeEnum.IMAGE.value,
            url,
            tmpPath,
            enterpriseId
        )
    }

    @Cacheable(value = [WecomCacheKeyConstant.MEDIA_KEY + "#259000"], key = "#url")
    override fun uploadTemporaryMaterial(
        wecomMediaService: WxCpMediaService,
        type: String,
        url: String,
        tmpPath: String,
        enterpriseId: Long
    ): String? {
        val path = tmpPath + UuidUtils.simpleUUID()
        FileUtils.mkParentDirs(path)
        val file = File(path)

        // 下载文件
        HttpDownloader.of(url).downloadFile(file)

        if (!file.exists()) {
            return null
        }

        return uploadTemporaryMaterial(wecomMediaService, type, file, enterpriseId)
    }

    override fun uploadTemporaryMaterial(
        wecomMediaService: WxCpMediaService,
        type: String,
        file: File,
        enterpriseId: Long
    ): String? {
        var wxMediaUploadResult: WxMediaUploadResult? = null
        try {
            wxMediaUploadResult = wecomMediaService.upload(type, file)
            if (wxMediaUploadResult != null && StrUtil.isNotBlank(wxMediaUploadResult.mediaId)) {
                return wxMediaUploadResult.mediaId
            }
        } catch (e: WxErrorException) {
            e.printStackTrace()
            // 可选：使用日志框架记录错误（Kotlin 版可通过注入 Logger 或使用 slf4j）
        } finally {
            FileUtils.deleteFile(file.absolutePath)
        }
        return null
    }
}

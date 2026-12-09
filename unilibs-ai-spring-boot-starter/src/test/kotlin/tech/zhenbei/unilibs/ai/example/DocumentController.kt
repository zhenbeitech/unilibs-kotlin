package tech.zhenbei.unilibs.ai.example

import org.springframework.context.annotation.Profile
import org.springframework.web.bind.annotation.*
import tech.zhenbei.unilibs.ai.service.DocumentService

/**
 * 文档管道使用示例（example profile；未配置向量库时检索返回空列表）。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
@RestController
@Profile("example")
@RequestMapping("/api/ai/document")
class DocumentController(
    private val documentService: DocumentService
) {

    @PostMapping("/texts")
    fun storeTexts(@RequestBody body: StoreTextsBody): Int {
        documentService.storeDocuments(body.texts.map { DocumentService.textToDocument(it) })
        return body.texts.size
    }

    @GetMapping("/search")
    fun search(@RequestParam q: String, @RequestParam(defaultValue = "4") topK: Int): List<String> =
        documentService.searchSimilarDocuments(q, topK = topK).mapNotNull { it.text }

    data class StoreTextsBody(val texts: List<String>)
}

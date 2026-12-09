package tech.zhenbei.unilibs.ai.service

import org.springframework.ai.document.Document
import org.springframework.ai.document.DocumentReader
import org.springframework.ai.vectorstore.SearchRequest
import org.springframework.ai.vectorstore.VectorStore

/**
 * 文档/知识管道（v2 做实检索——v1 骨架的 searchSimilarDocuments 是返回空列表的桩）。
 *
 * <p>向量库默认 SimpleVectorStore（`unilibs.ai.vectorstore.type=memory`）；
 * pgvector 适配 P2。文档读取器（PDF/Tika）由消费方按需引入对应 artifact。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
class DocumentService(
    private val vectorStore: VectorStore?
) {

    /** 向量库是否在场（ragChat 等调用方判断 CONFIG_ERROR 的依据） */
    val hasVectorStore: Boolean
        get() = vectorStore != null

    /** 读取并写入向量库 */
    fun loadAndStoreDocuments(documentReader: DocumentReader) {
        vectorStore?.add(documentReader.read())
    }

    /** 直接写入向量库 */
    fun storeDocuments(documents: List<Document>) {
        vectorStore?.add(documents)
    }

    /** 相似度检索（无向量库配置时返回空列表而非报错——RAG 是可选能力） */
    fun searchSimilarDocuments(
        query: String,
        topK: Int = 4,
        similarityThreshold: Double = 0.0
    ): List<Document> {
        val store = vectorStore ?: return emptyList()
        val request = SearchRequest.builder()
            .query(query)
            .topK(topK)
            .similarityThreshold(similarityThreshold)
            .build()
        return store.similaritySearch(request)
    }

    companion object {

        /** 文本快捷转 Document（并入自 v1 的 AiUtils，元数据可空） */
        @JvmStatic
        @JvmOverloads
        fun textToDocument(text: String, metadata: Map<String, Any> = emptyMap()): Document =
            Document(text, metadata)
    }
}

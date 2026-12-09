package tech.zhenbei.unilibs.common.util.json

import tools.jackson.databind.json.JsonMapper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * RFC 7386 merge-patch 助手语义用例（REST 标准：PATCH = merge-patch）。
 */
class MergePatchesTest {

    private val mapper = JsonMapper.builder().findAndAddModules().build()

    private fun tree(json: String) = mapper.readTree(json)

    @Test
    fun `absent fields are unchanged`() {
        val base = tree("""{"name":"a","age":1,"nested":{"x":1,"y":2}}""")
        val merged = MergePatches.apply(base, tree("""{"age":2}"""))
        assertEquals("""{"name":"a","age":2,"nested":{"x":1,"y":2}}""", merged.toString())
    }

    @Test
    fun `explicit null removes field`() {
        val base = tree("""{"name":"a","remark":"r"}""")
        val merged = MergePatches.apply(base, tree("""{"remark":null}"""))
        assertEquals("""{"name":"a"}""", merged.toString())
    }

    @Test
    fun `non object patch replaces whole document`() {
        val base = tree("""{"a":1}""")
        assertEquals("5", MergePatches.apply(base, tree("5")).toString())
        assertEquals("\"s\"", MergePatches.apply(base, tree("\"s\"")).toString())
    }

    @Test
    fun `object field merges recursively`() {
        val base = tree("""{"nested":{"x":1,"y":2},"top":"keep"}""")
        val merged = MergePatches.apply(base, tree("""{"nested":{"y":3}}"""))
        assertEquals("""{"nested":{"x":1,"y":3},"top":"keep"}""", merged.toString())
    }

    @Test
    fun `array replaces instead of merging`() {
        val base = tree("""{"tags":["a","b"]}""")
        val merged = MergePatches.apply(base, tree("""{"tags":["c"]}"""))
        assertEquals("""{"tags":["c"]}""", merged.toString())
    }

    @Test
    fun `input documents are not mutated`() {
        val base = tree("""{"a":1}""")
        val patch = tree("""{"a":2}""")
        MergePatches.apply(base, patch)
        assertEquals("""{"a":1}""", base.toString())
        assertEquals("""{"a":2}""", patch.toString())
    }

    @Test
    fun `explicit field sets are reported`() {
        val patch = tree("""{"name":"x","remark":null}""")
        assertEquals(setOf("name", "remark"), MergePatches.explicitFields(patch))
        assertEquals(setOf("remark"), MergePatches.explicitNullFields(patch))
    }

    @Test
    fun `applyTo round trip through dto`() {
        data class Req(val name: String?, val age: Int?)

        val existing = mapOf("name" to "old", "age" to 1)
        val req = MergePatches.applyTo(existing, tree("""{"name":null}"""), mapper, Req::class.java)
        assertEquals(null, req.name)
        assertEquals(1, req.age)
        assertTrue(MergePatches.explicitNullFields(tree("""{"name":null}""")).contains("name"))
    }
}

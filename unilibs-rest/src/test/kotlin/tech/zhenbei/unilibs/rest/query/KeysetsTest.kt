package tech.zhenbei.unilibs.rest.query

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/**
 * keyset 谓词编译锁（§四.5 cursor 的 SQL 下半截）：元组比较 OR 展开、降序翻
 * 方向、参数化占位对齐；键序不匹配 → 400 语义、配置错 → 500 语义。
 */
class KeysetsTest {

    private val sortable = mapOf("created_at" to "created_at", "name" to "staff_name", "id" to "id")

    @Test
    fun `single ascending key compiles strict comparison`() {
        val kw = Keysets.keysetWhere(
            listOf(SortSpec("created_at", false)),
            sortable,
            listOf("2026-08-01T00:00:00"),
        )
        assertThat(kw.where).isEqualTo("(created_at > ?)")
        assertThat(kw.args).containsExactly("2026-08-01T00:00:00")
    }

    @Test
    fun `descending unique tiebreaker flips direction`() {
        // sort=created_at,-id → (created_at > ?) OR (created_at = ? AND id < ?)
        val kw = Keysets.keysetWhere(
            listOf(SortSpec("created_at", false), SortSpec("id", true)),
            sortable,
            listOf("2026-08-01T00:00:00", 42),
        )
        assertThat(kw.where).isEqualTo("(created_at > ?) OR (created_at = ? AND id < ?)")
        assertThat(kw.args).containsExactly("2026-08-01T00:00:00", "2026-08-01T00:00:00", 42)
    }

    @Test
    fun `three keys expand prefix equality chain`() {
        val kw = Keysets.keysetWhere(
            listOf(SortSpec("created_at", false), SortSpec("name", false), SortSpec("id", false)),
            sortable,
            listOf("t", "n", 7),
        )
        assertThat(kw.where).isEqualTo(
            "(created_at > ?) OR (created_at = ? AND staff_name > ?) OR (created_at = ? AND staff_name = ? AND id > ?)"
        )
        assertThat(kw.args).containsExactly("t", "t", "n", "t", "n", 7)
    }

    @Test
    fun `column mapping translates selector to physical column`() {
        val kw = Keysets.keysetWhere(listOf(SortSpec("name", true)), sortable, listOf("x"))
        assertThat(kw.where).isEqualTo("(staff_name < ?)")
    }

    @Test
    fun `key count mismatch or null key is 400 semantics`() {
        assertThatThrownBy {
            Keysets.keysetWhere(listOf(SortSpec("id", false)), sortable, listOf(1, 2))
        }.isInstanceOf(KeysetMismatchException::class.java)
        assertThatThrownBy {
            Keysets.keysetWhere(listOf(SortSpec("id", false)), sortable, listOf(null))
        }.isInstanceOf(KeysetMismatchException::class.java)
            .hasMessageContaining("sort key 1 is null")
    }

    @Test
    fun `empty order or unknown selector is 500 semantics`() {
        assertThatThrownBy { Keysets.keysetWhere(emptyList(), sortable, listOf(1)) }
            .isInstanceOf(KeysetSpecException::class.java)
            .hasMessageContaining("requires a sort order")
        assertThatThrownBy {
            Keysets.keysetWhere(listOf(SortSpec("nope", false)), sortable, listOf(1))
        }.isInstanceOf(KeysetSpecException::class.java)
            .hasMessageContaining("no column mapping")
    }
}

package tech.zhenbei.unilibs.rest.pagination

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/**
 * Link 头（RFC 8288，§四.4 可选叠加件）wire 形态锁：rel 全套导航序、边界页
 * 收敛、参数替换保其余、cursor 仅 next、空串 = 不注入。
 */
class LinksTest {

    @Test
    fun `offset links emit full nav set in order`() {
        val links = Links.of("https://api.example.com/api/v1/staffs?q=a&status=active", 2, 20, 137)
        assertThat(links).isEqualTo(
            "<https://api.example.com/api/v1/staffs?page=1&q=a&size=20&status=active>; rel=\"first\", " +
                "<https://api.example.com/api/v1/staffs?page=1&q=a&size=20&status=active>; rel=\"prev\", " +
                "<https://api.example.com/api/v1/staffs?page=3&q=a&size=20&status=active>; rel=\"next\", " +
                "<https://api.example.com/api/v1/staffs?page=7&q=a&size=20&status=active>; rel=\"last\""
        )
    }

    @Test
    fun `first page omits first-prev and last page omits next-last`() {
        val first = Links.of("https://api.example.com/list", 1, 20, 137)
        assertThat(first).doesNotContain("rel=\"first\"")
        assertThat(first).doesNotContain("rel=\"prev\"")
        assertThat(first).contains("rel=\"next\"")

        val last = Links.of("https://api.example.com/list", 7, 20, 137)
        assertThat(last).contains("rel=\"prev\"")
        assertThat(last).doesNotContain("rel=\"next\"")
        assertThat(last).doesNotContain("rel=\"last\"")
    }

    @Test
    fun `single page or out-of-range returns empty`() {
        assertThat(Links.of("https://api.example.com/list", 1, 20, 5)).isEmpty()
        assertThat(Links.of("https://api.example.com/list", 1, 20, 0)).isEmpty()
        assertThat(Links.of("https://api.example.com/list", 9, 20, 137)).isEmpty()
        assertThat(Links.of("https://api.example.com/list", 0, 20, 137)).isEmpty()
        assertThat(Links.of("not a url", 2, 20, 137)).isEmpty()
    }

    @Test
    fun `cursor link emits only next and empty on bottom`() {
        // 参数键序按编码规范重排（与 Go url.Values.Encode 同为字典序）
        assertThat(Links.cursor("https://api.example.com/feed?limit=20", "b64next"))
            .isEqualTo("<https://api.example.com/feed?cursor=b64next&limit=20>; rel=\"next\"")
        assertThat(Links.cursor("https://api.example.com/feed", "")).isEmpty()
        assertThat(Links.cursor("https://api.example.com/feed", "  ")).isEmpty()
    }

    @Test
    fun `existing page-size params are replaced not duplicated`() {
        val links = Links.of("https://api.example.com/list?page=9&size=999&q=x", 2, 20, 137)
        assertThat(links).doesNotContain("page=9")
        assertThat(links).contains("size=20")
        assertThat(links).contains("q=x")
    }
}

/**
 * cursor 版本化编解码锁：URL-safe 无填充、往返保形、一切失败归一
 * InvalidCursorException（400 invalid cursor）。
 */
class CursorCodecTest {

    @Test
    fun `roundtrip preserves string and numeric keys`() {
        val cursor = CursorCodec.encode(listOf("2026-08-01T00:00:00", 42, "staff-001"))
        assertThat(cursor).doesNotContain("+").doesNotContain("/").doesNotContain("=")

        val keys = CursorCodec.decode(cursor)
        assertThat(keys).containsExactly("2026-08-01T00:00:00", 42, "staff-001")
    }

    @Test
    fun `all failure forms normalize to invalid cursor`() {
        assertThatThrownBy { CursorCodec.decode("") }.isInstanceOf(InvalidCursorException::class.java)
        assertThatThrownBy { CursorCodec.decode("   ") }.isInstanceOf(InvalidCursorException::class.java)
        assertThatThrownBy { CursorCodec.decode("not-base64!!!") }.isInstanceOf(InvalidCursorException::class.java)
        // 合法 base64 但内容损坏 / 版本不识 / 键序列缺失
        val badPayload = java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"v":1,"oops":[]}""".toByteArray())
        assertThatThrownBy { CursorCodec.decode(badPayload) }.isInstanceOf(InvalidCursorException::class.java)
        val futureVersion = java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"v":2,"k":["x"]}""".toByteArray())
        assertThatThrownBy { CursorCodec.decode(futureVersion) }.isInstanceOf(InvalidCursorException::class.java)
    }
}

/**
 * §四.5 MUST 唯一列兜底守卫锁：排序键含唯一列即通过，纯并列键 / 空排序 /
 * 未声明唯一列在接线期即拦。
 */
class UniqueSortKeyGuardTest {

    @Test
    fun `sort containing a unique column passes`() {
        ensureUniqueSortKey(listOf("created_at", "id"), "id")
        ensureUniqueSortKey(listOf("-updated_at", "uuid"), "id", "uuid")
    }

    @Test
    fun `missing tiebreaker is rejected with guidance`() {
        assertThatThrownBy { ensureUniqueSortKey(listOf("created_at", "name"), "id") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("unique tiebreaker")
        assertThatThrownBy { ensureUniqueSortKey(emptyList(), "id") }
            .hasMessageContaining("sort is required")
        assertThatThrownBy { ensureUniqueSortKey(listOf("created_at")) }
            .hasMessageContaining("unique tiebreaker")
    }
}

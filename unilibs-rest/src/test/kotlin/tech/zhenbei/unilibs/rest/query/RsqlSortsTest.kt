package tech.zhenbei.unilibs.rest.query

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue

class RsqlSortsTest {

    @Test
    fun parsesMultiFieldWithDirection() {
        val specs = RsqlSorts.parse("created_at,-name", setOf("created_at", "name"))
        assertEquals(listOf(SortSpec("created_at", false), SortSpec("name", true)), specs)
    }

    @Test
    fun blankYieldsEmptyForDefaultOrder() {
        assertTrue(RsqlSorts.parse(null, setOf("name")).isEmpty())
        assertTrue(RsqlSorts.parse("   ", setOf("name")).isEmpty())
    }

    @Test
    fun unknownSelectorRejected() {
        val e = assertThrows(IllegalArgumentException::class.java) {
            RsqlSorts.parse("foo", setOf("name"))
        }
        assertEquals("Unknown sort field: foo", e.message)
    }

    @Test
    fun blankSegmentRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            RsqlSorts.parse("name,,", setOf("name"))
        }
    }
}

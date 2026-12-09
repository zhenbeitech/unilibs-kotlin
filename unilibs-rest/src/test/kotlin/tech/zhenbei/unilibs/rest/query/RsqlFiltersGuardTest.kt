package tech.zhenbei.unilibs.rest.query

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RsqlFiltersGuardTest {

    private fun collect(filter: String?): List<String> {
        val seen = ArrayList<String>()
        RsqlFilters.parse(filter) { selector, operator, args ->
            seen.add(selector + operator + args.joinToString("|"))
        }
        return seen
    }

    @Test
    fun blankFilterYieldsNoVisits() {
        assertTrue(collect(null).isEmpty())
        assertTrue(collect("   ").isEmpty())
    }

    @Test
    fun parsesAndChainWithArguments() {
        val seen = collect("status==ACTIVE;owner_staff_id=in=(11,12)")
        assertEquals(listOf("status==ACTIVE", "owner_staff_id=in=11|12"), seen)
    }

    @Test
    fun rejectsSyntaxError() {
        assertThrows(IllegalArgumentException::class.java) { collect("type==") }
        assertThrows(IllegalArgumentException::class.java) { collect("foo") }
    }

    @Test
    fun rejectsCrossFieldOr() {
        assertThrows(IllegalArgumentException::class.java) { collect("a==1,b==2") }
    }

    @Test
    fun reducesSameFieldOrToSingleInVisit() {
        val seen = collect("stage==LATENT,stage==FOLLOWING")
        assertEquals(listOf("stage=in=LATENT|FOLLOWING"), seen)
    }

    @Test
    fun reducesOrOfEqualityAndIn() {
        val seen = collect("s=in=(a,b),s==c")
        assertEquals(listOf("s=in=a|b|c"), seen)
    }

    @Test
    fun rejectsMixedPolarityOr() {
        assertThrows(IllegalArgumentException::class.java) { collect("s==a,s!=b") }
        assertThrows(IllegalArgumentException::class.java) { collect("s!=a,s!=b") }
        assertThrows(IllegalArgumentException::class.java) { collect("s=out=(a),s==b") }
    }

    @Test
    fun rejectsWildcardInsideOr() {
        assertThrows(IllegalArgumentException::class.java) { collect("name==*张*,name==b") }
    }

    @Test
    fun rejectsOrWithNestedGroup() {
        assertThrows(IllegalArgumentException::class.java) { collect("s==a,(b==1;c==2)") }
    }

    @Test
    fun depthGuardFiresOnDeepGroupNesting() {
        // 实测边界（单约束括号叶级折叠）：8 层嵌套通过（9 次回调），9 层起拒
        assertTrue(collect(nestedAnds(8)).size == 9)
        assertThrows(IllegalArgumentException::class.java) { collect(nestedAnds(9)) }
        assertThrows(IllegalArgumentException::class.java) { collect(nestedAnds(12)) }
    }

    /**
     * f0==0;(f1==1;(f2==2;…)) —— 逐层括号的嵌套 AND 组（levels 层）。
     */
    private fun nestedAnds(levels: Int): String {
        val sb = StringBuilder("f0==0")
        for (i in 1..levels) {
            sb.append(";(f").append(i).append("==").append(i)
        }
        sb.append(")".repeat(levels))
        return sb.toString()
    }

    @Test
    fun rejectsTooComplex() {
        val many = StringBuilder()
        for (i in 0 until 120) {
            if (i > 0) {
                many.append(';')
            }
            many.append("f").append(i).append("==v")
        }
        assertThrows(IllegalArgumentException::class.java) { collect(many.toString()) }
        assertThrows(IllegalArgumentException::class.java) { collect("a".repeat(5000) + "==v") }
    }

    @Test
    fun helpersValidate() {
        assertEquals("张", RsqlFilters.containsValue("*张*", "name"))
        assertEquals("literal", RsqlFilters.containsValue("literal", "name"))
        assertThrows(IllegalArgumentException::class.java) { RsqlFilters.containsValue("a*b", "name") }
        assertThrows(IllegalArgumentException::class.java) { RsqlFilters.requireEquals("!=", "name") }
        assertEquals(11L, RsqlFilters.requireLong("11", "owner_staff_id"))
        assertThrows(IllegalArgumentException::class.java) { RsqlFilters.requireLong("x", "owner_staff_id") }
    }
}

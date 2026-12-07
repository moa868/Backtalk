package off.kys.backtalk.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyScramblerTest {

    @Test
    fun `empty string returns empty`() {
        assertEquals("", PrivacyScrambler.scramble("", 123L))
    }

    @Test
    fun `scramble is deterministic for same seed and text`() {
        val original = "今天开会讨论了秘密项目方案"
        val first = PrivacyScrambler.scramble(original, 42L)
        val second = PrivacyScrambler.scramble(original, 42L)
        assertEquals(first, second)
        assertNotEquals(original, first)
    }

    @Test
    fun `scramble preserves newlines and spaces`() {
        val original = "第一行 内容\n第二行"
        val scrambled = PrivacyScrambler.scramble(original, 99L)
        val lines = scrambled.split('\n')
        assertEquals(2, lines.size)
        assertTrue(lines[0].contains(' '))
    }

    @Test
    fun `different seeds produce different outputs`() {
        val original = "Hello Backtalk 你好世界"
        val a = PrivacyScrambler.scramble(original, 1L)
        val b = PrivacyScrambler.scramble(original, 2L)
        assertNotEquals(a, b)
    }
}

import com.example.eyebreak.ReminderCopy
import kotlin.random.Random
import org.junit.Test
import org.junit.Assert.*

class ReminderCopyTest {
    @Test fun cyclesWithoutRepeats() {
        val copy = ReminderCopy(Random(42))
        val lines = List(1200) { copy.next() }
        assertTrue(lines.zipWithNext().none { it.first == it.second })
        val expected = lines.take(12).toSet()
        assertEquals(12, expected.size)
        lines.chunked(12).forEach { assertEquals(expected, it.toSet()) }
    }
}

import com.example.eyebreak.SessionTimer
import org.junit.Test
import org.junit.Assert.*

class TimerTest {
    private var time = 0L
    private val timer = SessionTimer({ time })
    private fun at(t: Long, active: Boolean = true): SessionTimer.Action {
        time = t
        return timer.update(active)
    }
    @Test fun exactDeadline() {
        at(0)
        assertEquals(1L, at(1199999).delay)
        assertTrue(at(1200000).remind)
        assertFalse(at(1200000).remind)
    }
    @Test fun shortLock() {
        at(0)
        assertNull(at(1199000,false).delay)
        assertEquals(1000L, at(1218999).delay)
    }
    @Test fun fullRestWithDuplicateEvents() {
        at(0)
        at(40000,false)
        at(50000,false)
        assertEquals(1200000L, at(60000).delay)
        assertEquals(1199999L, at(60001).delay)
    }
    @Test fun lateCallbackDoesNotBurst() {
        at(0)
        assertTrue(at(5000000).remind)
        assertEquals(1199999L, at(5000001).delay)
    }
    @Test fun lockedAtDeadline() {
        at(0)
        assertFalse(at(1200000,false).remind)
        assertFalse(at(1230000).remind)
    }
    @Test fun startLocked() {
        at(0,false)
        assertEquals(1200000L, at(5000000).delay)
    }
    @Test fun uninterruptedHour() {
        val reminders = (0L..3600000L step 1000L).filter { at(it).remind }
        assertEquals(listOf(1200000L,2400000L,3600000L), reminders)
    }
    @Test fun lockAtNineteenMinutes() {
        at(0)
        at(1140000,false)
        assertTrue(at(1160000).reset)
        assertFalse(at(1200000).remind)
        assertTrue(at(2360000).remind)
    }
    @Test fun keyguardRetryPreservesPartialTime() {
        at(0)
        at(1190000,false)
        at(1192000,false)
        at(1194000,false)
        assertEquals(10000L, at(1196000).delay)
        assertTrue(at(1206000).remind)
    }
}

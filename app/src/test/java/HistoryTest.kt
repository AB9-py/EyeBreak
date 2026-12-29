import com.example.eyebreak.*
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class HistoryTest {
    private val h = History()
    private val z = ZoneOffset.UTC
    private fun event(t: Long, active: Boolean, reset: Boolean = false, request: Boolean = false, stop: Boolean = false) =
        h.update(t, Instant.ofEpochMilli(t), z, active, reset, request, stop)

    @Test fun shortLockAndRepeatedReminder() {
        event(0,true)
        event(1200000,true,request=true)
        event(1210000,false)
        event(1220000,true)
        event(2410000,true,request=true)
        event(2420000,false)
        event(2450000,true,reset=true)
        assertEquals(Day(2410000,2,1,1,2410000,2410000),h.days[0L])
    }
    @Test fun midnightAndStop() {
        event(86390000,true)
        event(86415000,false,stop=true)
        assertEquals(10000L,h.days[0L]!!.active)
        assertEquals(Day(15000,0,0,1,25000,25000),h.days[1L])
    }
    @Test fun snapshotDoesNotDoubleCount() {
        event(0,true)
        repeat(3) { assertEquals(500L,h.snapshot(500,Instant.ofEpochMilli(500),z)[0L]!!.active) }
        event(1000,false,stop=true)
        assertEquals(1000L,h.days[0L]!!.active)
    }
    @Test fun expiredDataAndPersistence() {
        event(0,false)
        event(14*86400000L,true,reset=true)
        assertEquals(setOf(14L),h.days.keys)
        val d = Day(12,3,4,5,6,7)
        assertEquals(d, Day.decode(d.encode()))
    }
}

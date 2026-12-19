package killua.dev.privateclipboard.data.local

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class UsageDatabaseTest {
    @Test fun trimKeepsNewestAcrossPackagesAndBreaksTiesById() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, UsageDatabase::class.java).build()
        try {
            val events = db.events()
            events.insertAll((1L..2002L).map { id ->
                EventEntity(id, if (id == 2L) "b" else "a", "read", "ok", "", if (id == 2002L) 0L else 1L)
            })
            events.trim(2000)
            assertEquals((2001L downTo 3L).toList(), events.observe("a", "read", 3000).first().map { it.id })
            assertEquals(listOf(2L), events.observe("b", "read", 3000).first().map { it.id })
        } finally {
            db.close()
        }
    }
}

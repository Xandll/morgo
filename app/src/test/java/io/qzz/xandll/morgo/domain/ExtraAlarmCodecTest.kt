package io.qzz.xandll.morgo.domain

import io.qzz.xandll.morgo.domain.model.ExtraAlarm
import io.qzz.xandll.morgo.domain.model.ExtraAlarmCodec
import org.junit.Assert.assertEquals
import org.junit.Test

class ExtraAlarmCodecTest {

    @Test
    fun `backslash in a label survives repeated save and load`() {
        val original = listOf(ExtraAlarm("a1", "Sport\\Tasche", "Sport", 15, true))
        var current = original
        repeat(3) { current = ExtraAlarmCodec.decode(ExtraAlarmCodec.encode(current)) }
        assertEquals(original, current)
    }
}

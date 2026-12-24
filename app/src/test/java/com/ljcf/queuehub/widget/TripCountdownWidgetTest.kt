package com.ljcf.queuehub.widget

import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.data.TripCountdownEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TripCountdownWidgetTest {

    @Test
    fun `memory cap follows Android 17 6xWxH formula`() {
        val cap = TripCountdownWidgetBudget.calculateWidgetMemoryCapBytes(1080, 2400)
        assertEquals(6L * 1080L * 2400L, cap)
    }

    @Test
    fun `square bitmap size clamps within preferred bounds on normal devices`() {
        val side = TripCountdownWidgetBudget.resolveSquareBitmapSizePx(
            targetWidthPx = 460,
            targetHeightPx = 500,
            screenWidthPx = 1080,
            screenHeightPx = 2400
        )
        assertEquals(460, side)

        val cappedHigh = TripCountdownWidgetBudget.resolveSquareBitmapSizePx(
            targetWidthPx = 900,
            targetHeightPx = 900,
            screenWidthPx = 1440,
            screenHeightPx = 3120
        )
        assertEquals(TripCountdownWidgetBudget.MAX_CARD_PX, cappedHigh)
    }

    @Test
    fun `square bitmap size strictly obeys memory cap on very small screens`() {
        // Pantalla diminuta: 320x480 -> cap = 921_600 bytes -> 50% = 460_800 bytes -> ~339px ARGB_8888
        val side = TripCountdownWidgetBudget.resolveSquareBitmapSizePx(
            targetWidthPx = 520,
            targetHeightPx = 520,
            screenWidthPx = 320,
            screenHeightPx = 480
        )
        val capBytes = TripCountdownWidgetBudget.calculateWidgetMemoryCapBytes(320, 480)
        val bitmapBytes = side.toLong() * side.toLong() * TripCountdownWidgetBudget.BYTES_PER_ARGB_8888_PIXEL
        assertTrue("Bitmap ($bitmapBytes B) debe quedar muy por debajo del tope ($capBytes B)", bitmapBytes <= capBytes / 2)
        assertTrue("Lado debe ser menor que el deseado cuando el presupuesto manda", side < 520)
    }

    @Test
    fun `inSampleSize downsamples large source bitmaps in powers of two`() {
        assertEquals(1, TripCountdownWidgetBudget.calculateInSampleSize(400, 400, 400, 400))
        assertEquals(2, TripCountdownWidgetBudget.calculateInSampleSize(800, 800, 400, 400))
        assertEquals(4, TripCountdownWidgetBudget.calculateInSampleSize(1600, 1600, 400, 400))
        assertEquals(8, TripCountdownWidgetBudget.calculateInSampleSize(3200, 3200, 400, 400))
        assertEquals(1, TripCountdownWidgetBudget.calculateInSampleSize(0, 0, 400, 400))
    }

    @Test
    fun `resolveWidgetEvent handles active, deleted, and unconfigured states`() {
        val event = TripCountdownEvent(
            id = "evt-1",
            parkId = ThemePark.WARNER.id,
            targetDateIso = "2027-06-15"
        )

        assertEquals(ResolvedWidgetEvent.Unconfigured, resolveWidgetEvent(null, listOf(event)))
        assertEquals(ResolvedWidgetEvent.Unconfigured, resolveWidgetEvent("   ", listOf(event)))
        assertEquals(ResolvedWidgetEvent.Active(event), resolveWidgetEvent("evt-1", listOf(event)))
        assertEquals(ResolvedWidgetEvent.Deleted("evt-missing"), resolveWidgetEvent("evt-missing", listOf(event)))
    }

    @Test
    fun `millisUntilNextMidnight returns accurate duration until 00_00_30 next day`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 16, 23, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val millis = TripCountdownWidgetWorker.millisUntilNextMidnight(cal)
        // 1 hora + 30 segundos = 3_630_000 ms
        assertEquals(3_630_000L, millis)
    }
}

package com.soft.koyar

import com.soft.koyar.widget.BikeAppWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Test

class BikeAppWidgetTest {

    @Test
    fun widgetActionConstants_areCorrect() {
        assertEquals("com.soft.koyar.ACTION_WIDGET_RECONNECT", BikeAppWidgetProvider.ACTION_WIDGET_RECONNECT)
        assertEquals("com.soft.koyar.ACTION_WIDGET_TOGGLE_LOCK", BikeAppWidgetProvider.ACTION_WIDGET_TOGGLE_LOCK)
    }
}

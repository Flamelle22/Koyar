package com.soft.koyar

import com.soft.koyar.ui.dashboard.LightingGestureResult
import com.soft.koyar.ui.dashboard.calculateLightingGesture
import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardGestureTest {

    private val minDragPx = 70f

    @Test
    fun calculateLightingGesture_tapNoDrag_returnsTap() {
        val result = calculateLightingGesture(
            deltaX = 5f,
            deltaY = -5f,
            durationMs = 100L,
            minDragPx = minDragPx
        )
        assertEquals(LightingGestureResult.TAP, result)
    }

    @Test
    fun calculateLightingGesture_shortSwipeUp_returnsLightLow() {
        val result = calculateLightingGesture(
            deltaX = 0f,
            deltaY = -100f,
            durationMs = 200L,
            minDragPx = minDragPx
        )
        assertEquals(LightingGestureResult.LIGHT_LOW, result)
    }

    @Test
    fun calculateLightingGesture_longSwipeUp_returnsLightHigh() {
        val result = calculateLightingGesture(
            deltaX = 10f,
            deltaY = -120f,
            durationMs = 400L,
            minDragPx = minDragPx
        )
        assertEquals(LightingGestureResult.LIGHT_HIGH, result)
    }

    @Test
    fun calculateLightingGesture_shortSwipeDown_returnsLightOff() {
        val result = calculateLightingGesture(
            deltaX = 0f,
            deltaY = 100f,
            durationMs = 150L,
            minDragPx = minDragPx
        )
        assertEquals(LightingGestureResult.LIGHT_OFF, result)
    }

    @Test
    fun calculateLightingGesture_longSwipeDown_returnsLightInhibit() {
        val result = calculateLightingGesture(
            deltaX = -15f,
            deltaY = 150f,
            durationMs = 500L,
            minDragPx = minDragPx
        )
        assertEquals(LightingGestureResult.LIGHT_INHIBIT, result)
    }

    @Test
    fun calculateLightingGesture_horizontalSwipe_returnsTap() {
        // Drag > 70px but horizontal angle (deltaX > deltaY)
        val result = calculateLightingGesture(
            deltaX = 100f,
            deltaY = -30f,
            durationMs = 200L,
            minDragPx = minDragPx
        )
        assertEquals(LightingGestureResult.TAP, result)
    }

    @Test
    fun calculateLightingGesture_angleBoundary45Degrees_validVertical() {
        // deltaY = -70, deltaX = 70 => angle is exactly 45 degrees vertical angle tolerance
        val result = calculateLightingGesture(
            deltaX = 70f,
            deltaY = -70f,
            durationMs = 200L,
            minDragPx = minDragPx
        )
        assertEquals(LightingGestureResult.LIGHT_LOW, result)
    }

    @Test
    fun calculateLightingGesture_angleBoundaryExceeded_invalidVertical() {
        // deltaY = -70, deltaX = 70.1 => angle > 45 degrees
        val result = calculateLightingGesture(
            deltaX = 70.1f,
            deltaY = -70f,
            durationMs = 200L,
            minDragPx = minDragPx
        )
        assertEquals(LightingGestureResult.TAP, result)
    }

    @Test
    fun calculateLightingGesture_durationBoundary350ms_longSwipe() {
        val resultShort = calculateLightingGesture(
            deltaX = 0f,
            deltaY = -100f,
            durationMs = 349L,
            minDragPx = minDragPx
        )
        assertEquals(LightingGestureResult.LIGHT_LOW, resultShort)

        val resultLong = calculateLightingGesture(
            deltaX = 0f,
            deltaY = -100f,
            durationMs = 350L,
            minDragPx = minDragPx
        )
        assertEquals(LightingGestureResult.LIGHT_HIGH, resultLong)
    }
}

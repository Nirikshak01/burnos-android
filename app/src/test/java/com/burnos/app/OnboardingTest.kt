package com.burnos.app

import com.burnos.app.data.storage.AvatarStorage
import org.junit.Assert.assertEquals
import org.junit.Test

class OnboardingTest {
    @Test
    fun avatarDimensionScalingPreservesAspectRatioUnderCap() {
        val (w1, h1) = AvatarStorage.computeScaledDimensions(1024, 512, 512)
        assertEquals(512, w1)
        assertEquals(256, h1)

        val (w2, h2) = AvatarStorage.computeScaledDimensions(300, 400, 512)
        assertEquals(300, w2)
        assertEquals(400, h2)
    }
}

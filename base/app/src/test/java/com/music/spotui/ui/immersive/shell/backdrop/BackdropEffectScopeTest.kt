package com.music.spotui.ui.immersive.shell.backdrop

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RectangleShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackdropEffectScopeTest {
    private val scope = object : BackdropEffectScopeImpl() {
        override val shape = RectangleShape
    }

    @Test fun waitsForFirstDrawBeforeCalculatingBlurRadius() {
        val effect: BackdropEffectScope.() -> Unit = {
            padding = size.minDimension / 4f
        }

        assertFalse(scope.apply(effect))
        assertEquals(0f, scope.padding, 0f)

        scope.size = Size(80f, 40f)
        assertTrue(scope.apply(effect))
        assertEquals(10f, scope.padding, 0f)
    }

    @Test fun resetsGeometryWhenReusedAfterDetach() {
        scope.size = Size(80f, 40f)
        scope.reset()

        assertFalse(scope.apply { error("Effects ran before the next draw") })
    }
}

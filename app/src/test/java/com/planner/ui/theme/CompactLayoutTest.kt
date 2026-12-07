package com.planner.ui.theme

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompactLayoutTest {
    @Test fun squareDisplaysAreCompact() {
        assertTrue(CompactLayout.isCompact(360f, 360f)) // 720×720 at 320 dpi
        assertTrue(CompactLayout.isCompact(480f, 480f)) // 1440×1440 at 480 dpi
        assertTrue(CompactLayout.isCompact(360f, 336f)) // square minus a status bar
    }

    @Test fun landscapePhonesAreCompact() = assertTrue(CompactLayout.isCompact(780f, 360f))

    @Test fun portraitPhonesAndTabletsAreNot() {
        assertFalse(CompactLayout.isCompact(360f, 760f))
        assertFalse(CompactLayout.isCompact(412f, 915f))
        assertFalse(CompactLayout.isCompact(800f, 1280f))
        assertFalse(CompactLayout.isCompact(1280f, 800f)) // tall enough for the normal layout
    }

    @Test fun shortButNarrowSplitScreenIsNot() = assertFalse(CompactLayout.isCompact(240f, 400f))
}
